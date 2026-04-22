package tn.stadna.project.services.storeServices;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.stadna.project.entities.store.Order;
import tn.stadna.project.entities.store.OrderItem;
import tn.stadna.project.entities.store.Product;
import tn.stadna.project.repository.store.OrderRepo;
import tn.stadna.project.repository.store.ProductRepo;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

@Service
public class CartExpirationService {

    public static final Duration CART_TTL = Duration.ofMinutes(30);

    private final OrderRepo orderRepo;
    private final ProductRepo productRepo;

    public CartExpirationService(OrderRepo orderRepo, ProductRepo productRepo) {
        this.orderRepo = orderRepo;
        this.productRepo = productRepo;
    }

    /**
     * Periodic cleanup for abandoned carts. Note: we also enforce expiry on read/write paths
     * in {@link CartService} so users don't have to wait for the scheduler.
     */
    @Scheduled(fixedDelayString = "PT1M")
    @Transactional
    public void expireAbandonedCarts() {
        Instant cutoff = Instant.now().minus(CART_TTL);
        List<Order> expired = orderRepo.findExpiredCarts(cutoff);
        for (Order cart : expired) {
            expireCart(cart);
        }
    }

    @Transactional
    public void expireCart(Order cart) {
        if (cart == null || cart.getStatus() != Order.Status.CART) return;

        List<OrderItem> items = cart.getOrderItems();
        if (items != null) {
            for (OrderItem line : items) {
                if (line.getProduct() == null || line.getProduct().getId() == null) continue;
                Product p = productRepo.findById(line.getProduct().getId()).orElse(null);
                if (p == null) continue;

                int stock = p.getNbInStore() == null ? 0 : p.getNbInStore();
                int q = line.getQuantity() == null ? 0 : line.getQuantity();
                p.setNbInStore(stock + Math.max(0, q));
                p.setAvailable(true);
                productRepo.save(p);
            }
        }

        orderRepo.deleteById(cart.getId());
    }
}

