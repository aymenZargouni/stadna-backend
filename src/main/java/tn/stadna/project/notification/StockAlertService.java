package tn.stadna.project.notification;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.stadna.project.entities.store.LowStockAlertState;
import tn.stadna.project.entities.store.Product;
import tn.stadna.project.repository.store.LowStockAlertStateRepository;
import tn.stadna.project.repository.store.ProductRepo;

import java.time.Instant;

/**
 * Monitors {@link Product#getNbInStore()} vs threshold. Notifies once per "low episode";
 * clears suppression when stock is back ≥ threshold (next dip alerts again).
 */
@Service
public class StockAlertService {

    private static final Logger log = LoggerFactory.getLogger(StockAlertService.class);

    private final ProductRepo productRepo;
    private final LowStockAlertStateRepository alertStateRepository;
    private final EmailNotificationService email;
    private final SmsNotificationService sms;
    private final NotificationProperties properties;

    public StockAlertService(
            ProductRepo productRepo,
            LowStockAlertStateRepository alertStateRepository,
            EmailNotificationService email,
            SmsNotificationService sms,
            NotificationProperties properties) {
        this.productRepo = productRepo;
        this.alertStateRepository = alertStateRepository;
        this.email = email;
        this.sms = sms;
        this.properties = properties;
    }

    @Transactional
    public void onStockNumberChanged(Long productId, Integer previousNb, int newNb) {
        if (productId == null) {
            return;
        }
        int threshold = Math.max(1, Math.min(properties.getLowStockThreshold(), 999));
        boolean nowLow = newNb >= 0 && newNb < threshold;

        if (!nowLow) {
            alertStateRepository.deleteById(productId);
            return;
        }

        if (alertStateRepository.existsById(productId)) {
            return;
        }

        LowStockAlertState row = new LowStockAlertState();
        row.setProductId(productId);
        row.setNotifiedAt(Instant.now());
        alertStateRepository.save(row);

        productRepo.findById(productId).ifPresent(p -> notifyAdmin(p, newNb, threshold));
    }

    private void notifyAdmin(Product p, int qty, int threshold) {
        String subject = "[STADNA] Low stock: " + p.getName();
        String body = "Product #" + p.getId() + " \"" + p.getName() + "\" has only " + qty
                + " unit(s) left (threshold < " + threshold + ").\n";
        String adminMail = properties.getAdminEmail();
        if (adminMail != null && !adminMail.isBlank()) {
            email.sendPlain(adminMail, subject, body);
        } else {
            log.warn("[stock alert] Set app.notifications.admin-email (or STOCK_ALERT_ADMIN_EMAIL). {}", body.replace('\n', ' '));
        }
        sms.sendIfConfigured(properties.getAdminPhone(),
                "STADNA stock: " + p.getName() + " only " + qty + " left (threshold " + threshold + ").");
    }
}
