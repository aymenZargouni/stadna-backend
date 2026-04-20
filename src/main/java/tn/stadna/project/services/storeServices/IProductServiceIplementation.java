package tn.stadna.project.services.storeServices;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import tn.stadna.project.entities.store.Order;
import tn.stadna.project.entities.store.OrderItem;
import tn.stadna.project.entities.store.Product;
import tn.stadna.project.notification.StockAlertService;
import tn.stadna.project.repository.store.OrderItemRepository;
import tn.stadna.project.repository.store.OrderRepo;
import tn.stadna.project.repository.store.ProductRepo;
import tn.stadna.project.repository.store.WishlistRepo;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

@Service
public class IProductServiceIplementation implements IProductService {
    @Autowired
    private ProductRepo productRepository;
    @Autowired
    private WishlistRepo wishlistRepo;
    @Autowired
    private OrderItemRepository orderItemRepository;
    @Autowired
    private OrderRepo orderRepo;

    @Autowired
    private StockAlertService stockAlertService;

    @Override
    public Product addProduct(Product p) {
        Product saved = productRepository.save(p);
        if (saved.getId() != null) {
            int nb = saved.getNbInStore() == null ? 0 : saved.getNbInStore();
            stockAlertService.onStockNumberChanged(saved.getId(), null, nb);
        }
        return saved;
    }

    @Override
    @Transactional
    public Product updateProduct(Product p) {
        Long id = p.getId();
        Integer oldStock = null;
        if (id != null) {
            oldStock = productRepository.findById(id).map(Product::getNbInStore).orElse(null);
            productRepository.findById(id).ifPresent(old -> {
                cleanupRemovedImageFiles(old, p);
            });
        }
        Product saved = productRepository.save(p);
        if (saved.getId() != null) {
            int nb = saved.getNbInStore() == null ? 0 : saved.getNbInStore();
            stockAlertService.onStockNumberChanged(saved.getId(), oldStock, nb);
        }
        return saved;
    }

    @Override
    @Transactional
    public void deleteProduct(Long id) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found"));

        List<OrderItem> lines = orderItemRepository.findByProduct_Id(id);
        Set<Long> affectedOrderIds = new LinkedHashSet<>();
        for (OrderItem line : lines) {
            if (line.getOrder() != null && line.getOrder().getId() != null) {
                affectedOrderIds.add(line.getOrder().getId());
            }
        }

        int restoreQty = lines.stream()
                .filter(oi -> oi.getOrder() != null && oi.getOrder().getStatus() == Order.Status.CART)
                .mapToInt(oi -> oi.getQuantity() != null ? oi.getQuantity() : 0)
                .sum();
        if (restoreQty > 0) {
            int stock = product.getNbInStore() == null ? 0 : product.getNbInStore();
            product.setNbInStore(stock + restoreQty);
            product.setAvailable(true);
            productRepository.save(product);
        }

        wishlistRepo.deleteByProduct_Id(id);
        orderItemRepository.deleteByProduct_Id(id);

        for (Long orderId : affectedOrderIds) {
            orderRepo.findByIdWithItems(orderId).ifPresent(this::recalcAndSaveOrderTotal);
        }

        productRepository.delete(product);
        deleteProductUploadDirectory(id);
    }

    private void recalcAndSaveOrderTotal(Order order) {
        List<OrderItem> items = order.getOrderItems();
        if (items == null || items.isEmpty()) {
            order.setTotalPrice(0.0);
        } else {
            double sum = items.stream()
                    .mapToDouble(oi -> {
                        double pr = oi.getPriceAtOrder() != null ? oi.getPriceAtOrder() : 0.0;
                        int q = oi.getQuantity() != null ? oi.getQuantity() : 0;
                        return pr * q;
                    })
                    .sum();
            order.setTotalPrice(sum);
        }
        orderRepo.save(order);
    }

    private void cleanupRemovedImageFiles(Product oldProduct, Product updated) {
        Set<String> keep = new HashSet<>();
        if (updated.getImageUrls() != null) {
            keep.addAll(updated.getImageUrls());
        }
        if (updated.getImageUrl() != null && !updated.getImageUrl().isBlank()) {
            keep.add(updated.getImageUrl());
        }

        List<String> previous = new ArrayList<>();
        if (oldProduct.getImageUrls() != null) {
            previous.addAll(oldProduct.getImageUrls());
        }
        if (oldProduct.getImageUrl() != null && !oldProduct.getImageUrl().isBlank()) {
            previous.add(oldProduct.getImageUrl());
        }

        Path productDir = uploadProductDir(oldProduct.getId());
        for (String url : previous) {
            if (url == null || url.isBlank() || keep.contains(url)) {
                continue;
            }
            deleteFileIfUnderProductDir(url, oldProduct.getId(), productDir);
        }
    }

    private static Path uploadProductDir(Long productId) {
        return Paths.get(System.getProperty("user.dir"), "uploads", "products", String.valueOf(productId))
                .toAbsolutePath()
                .normalize();
    }

    private void deleteFileIfUnderProductDir(String url, Long productId, Path productDir) {
        if (!url.contains("/uploads/products/" + productId + "/")) {
            return;
        }
        int idx = url.lastIndexOf("/uploads/products/" + productId + "/");
        String name = url.substring(idx + ("/uploads/products/" + productId + "/").length());
        if (name.isEmpty() || name.contains("..") || name.contains("/") || name.contains("\\")) {
            return;
        }
        Path file = productDir.resolve(name).normalize();
        if (!file.startsWith(productDir)) {
            return;
        }
        try {
            Files.deleteIfExists(file);
        } catch (IOException ignored) {
            // best-effort cleanup
        }
    }

    private void deleteProductUploadDirectory(Long productId) {
        Path dir = uploadProductDir(productId);
        if (!Files.isDirectory(dir)) {
            return;
        }
        try (Stream<Path> walk = Files.walk(dir)) {
            walk.sorted(Comparator.reverseOrder()).forEach(p -> {
                try {
                    Files.deleteIfExists(p);
                } catch (IOException ignored) {
                }
            });
        } catch (IOException ignored) {
        }
    }

    @Override
    public List<Product> getAllProducts() {
        return productRepository.findAll();
    }

    @Override
    public List<Product> getCatalogProducts() {
        return productRepository.findCatalogVisible();
    }

    @Override
    public Product getProductById(Long id) {
        return productRepository.findById(id).orElse(null);
    }
}
