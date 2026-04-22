package tn.stadna.project.notification;

import org.springframework.stereotype.Service;
import tn.stadna.project.entities.store.Order;

/**
 * Placeholder for future buyer notifications. Customer email/SMS are disabled; use {@link StockAlertService} for admin alerts.
 */
@Service
public class OrderNotificationService {

    public void onStatusChanged(Order order, Order.Status previous) {
        // Intentionally empty — store owner manages status in admin UI only.
    }
}
