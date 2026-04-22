package tn.stadna.project.services.storeServices;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import tn.stadna.project.controller.StoreManagement.dto.CheckoutRequest;
import tn.stadna.project.controller.StoreManagement.dto.CheckoutResponse;
import tn.stadna.project.controller.StoreManagement.dto.PaymentInit;
import tn.stadna.project.entities.store.Order;
import tn.stadna.project.entities.store.OrderItem;
import tn.stadna.project.entities.store.Product;
import tn.stadna.project.notification.OrderNotificationService;
import tn.stadna.project.notification.StockAlertService;
import tn.stadna.project.repository.store.OrderRepo;
import tn.stadna.project.repository.store.ProductRepo;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

@Service
public class CartService {

    private final OrderRepo orderRepo;
    private final ProductRepo productRepo;
    private final CartExpirationService cartExpirationService;
    private final PaymentPreparationService paymentPreparationService;
    private final OrderNotificationService orderNotificationService;
    private final StockAlertService stockAlertService;

    public CartService(
            OrderRepo orderRepo,
            ProductRepo productRepo,
            CartExpirationService cartExpirationService,
            PaymentPreparationService paymentPreparationService,
            OrderNotificationService orderNotificationService,
            StockAlertService stockAlertService) {
        this.orderRepo = orderRepo;
        this.productRepo = productRepo;
        this.cartExpirationService = cartExpirationService;
        this.paymentPreparationService = paymentPreparationService;
        this.orderNotificationService = orderNotificationService;
        this.stockAlertService = stockAlertService;
    }

    @Transactional(readOnly = true)
    public Order getCart(String userIdStr) {
        Order cart = getOrCreateCartEntity(userIdStr);
        return orderRepo.findByIdWithItems(cart.getId()).orElse(cart);
    }

    @Transactional
    public Order addItem(String userIdStr, Long productId, int quantity) {
        if (quantity < 1) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Quantity must be at least 1");
        }
        Product product = productRepo.findById(productId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found"));
        if (!product.isAvailable()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Product unavailable");
        }
        Order cart = loadCartMutable(userIdStr);
        List<OrderItem> items = cart.getOrderItems();
        if (items == null) {
            items = new ArrayList<>();
            cart.setOrderItems(items);
        }

        OrderItem existing = findLineForProduct(items, productId);
        int oldQty = existing != null && existing.getQuantity() != null ? existing.getQuantity() : 0;
        int newQty = oldQty + quantity;
        reserveStock(product, quantity);

        if (existing != null) {
            existing.setQuantity(newQty);
        } else {
            OrderItem line = new OrderItem();
            line.setOrder(cart);
            line.setProduct(product);
            line.setProductName(product.getName());
            line.setPriceAtOrder(product.getPrice());
            line.setQuantity(quantity);
            items.add(line);
        }
        recalcTotal(cart);
        return orderRepo.save(cart);
    }

    @Transactional
    public Order updateItemQuantity(String userIdStr, Long productId, int quantity) {
        if (quantity < 1) {
            return removeItem(userIdStr, productId);
        }
        Order cart = loadCartMutable(userIdStr);
        List<OrderItem> items = cart.getOrderItems();
        if (items == null || items.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Cart is empty");
        }
        OrderItem line = findLineForProduct(items, productId);
        if (line == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Line not in cart");
        }
        Product product = productRepo.findById(productId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found"));
        int oldQty = line.getQuantity() == null ? 0 : line.getQuantity();
        int delta = quantity - oldQty;
        if (delta > 0) {
            reserveStock(product, delta);
        } else if (delta < 0) {
            releaseStock(product, -delta);
        }
        line.setQuantity(quantity);
        recalcTotal(cart);
        return orderRepo.save(cart);
    }

    @Transactional
    public Order removeItem(String userIdStr, Long productId) {
        Order cart = loadCartMutable(userIdStr);
        List<OrderItem> items = cart.getOrderItems();
        if (items != null) {
            OrderItem line = findLineForProduct(items, productId);
            if (line != null && line.getProduct() != null && line.getProduct().getId() != null) {
                Product p = productRepo.findById(line.getProduct().getId()).orElse(null);
                if (p != null) {
                    releaseStock(p, line.getQuantity() == null ? 0 : line.getQuantity());
                }
            }
            items.removeIf(oi -> oi.getProduct() != null && Objects.equals(oi.getProduct().getId(), productId));
        }
        recalcTotal(cart);
        return orderRepo.save(cart);
    }

    @Transactional
    public CheckoutResponse checkout(String userIdStr, CheckoutRequest req) {
        if (req.shippingAddress() == null || req.shippingAddress().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Shipping address required");
        }
        if (req.recipientName() == null || req.recipientName().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Recipient name required");
        }
        Order cart = loadCartMutable(userIdStr);
        List<OrderItem> items = cart.getOrderItems();
        if (items == null || items.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cart is empty");
        }

        cart.setStatus(Order.Status.PLACED);
        cart.setDate(LocalDate.now());
        cart.setShippingAddress(req.shippingAddress().trim());
        cart.setRecipientName(req.recipientName().trim());
        cart.setRecipientPhone(req.recipientPhone() != null ? req.recipientPhone().trim() : null);
        String method = req.paymentMethod() != null ? req.paymentMethod().trim().toUpperCase() : "CASH";
        if (!method.equals("CASH") && !method.equals("CARD") && !method.equals("EDINAR")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unsupported payment method");
        }
        cart.setPaymentMethod(method);

        Order saved = orderRepo.save(cart);
        orderNotificationService.onStatusChanged(saved, Order.Status.CART);
        PaymentInit init = paymentPreparationService != null ? paymentPreparationService.prepare(method, saved) : null;
        return new CheckoutResponse(saved, init);
    }

    public int cartItemCount(String userIdStr) {
        return orderRepo.findFirstByUserIdAndStatusOrderByIdDesc(userIdStr, Order.Status.CART)
                .flatMap(c -> orderRepo.findByIdWithItems(c.getId()))
                .map(o -> o.getOrderItems() == null ? 0
                        : o.getOrderItems().stream().mapToInt(OrderItem::getQuantity).sum())
                .orElse(0);
    }

    private Order getOrCreateCartEntity(String userIdStr) {
        Order existing = orderRepo.findFirstByUserIdAndStatusOrderByIdDesc(userIdStr, Order.Status.CART).orElse(null);
        if (existing != null) {
            // Enforce 30-min TTL even if scheduler hasn't run yet.
            if (existing.getUpdatedAt() == null
                    || existing.getUpdatedAt().isBefore(java.time.Instant.now().minus(CartExpirationService.CART_TTL))) {
                Order loaded = orderRepo.findByIdWithItems(existing.getId()).orElse(existing);
                cartExpirationService.expireCart(loaded);
                existing = null;
            }
        }
        if (existing != null) return existing;

        Order o = new Order();
        o.setUserId(userIdStr);
        o.setStatus(Order.Status.CART);
        o.setTotalPrice(0.0);
        o.setOrderItems(new ArrayList<>());
        return orderRepo.save(o);
    }

    private Order loadCartMutable(String userIdStr) {
        Order cart = getOrCreateCartEntity(userIdStr);
        return orderRepo.findByIdWithItems(cart.getId()).orElse(cart);
    }

    private static OrderItem findLineForProduct(List<OrderItem> items, Long productId) {
        for (OrderItem oi : items) {
            if (oi.getProduct() != null && Objects.equals(oi.getProduct().getId(), productId)) {
                return oi;
            }
        }
        return null;
    }

    private static void assertStock(Product product, int qty) {
        int stock = product.getNbInStore() == null ? 0 : product.getNbInStore();
        if (qty > stock) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Not enough stock for " + product.getName());
        }
    }

    private void reserveStock(Product product, int qty) {
        if (qty <= 0) return;
        int stockBefore = product.getNbInStore() == null ? 0 : product.getNbInStore();
        if (qty > stockBefore) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Not enough stock for " + product.getName());
        }
        int left = stockBefore - qty;
        product.setNbInStore(left);
        if (left <= 0) {
            product.setAvailable(false);
        }
        productRepo.save(product);
        stockAlertService.onStockNumberChanged(product.getId(), stockBefore, left);
    }

    private void releaseStock(Product product, int qty) {
        if (qty <= 0) return;
        int before = product.getNbInStore() == null ? 0 : product.getNbInStore();
        int after = before + qty;
        product.setNbInStore(after);
        product.setAvailable(true);
        productRepo.save(product);
        stockAlertService.onStockNumberChanged(product.getId(), before, after);
    }

    private static void recalcTotal(Order cart) {
        List<OrderItem> items = cart.getOrderItems();
        if (items == null || items.isEmpty()) {
            cart.setTotalPrice(0.0);
            return;
        }
        double sum = items.stream()
                .mapToDouble(oi -> oi.getPriceAtOrder() * oi.getQuantity())
                .sum();
        cart.setTotalPrice(sum);
    }
}
