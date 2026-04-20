package tn.stadna.project.services.storeServices.recommendation;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import tn.stadna.project.entities.store.Order;
import tn.stadna.project.entities.store.OrderItem;
import tn.stadna.project.entities.store.Product;
import tn.stadna.project.entities.store.Wishlist;
import tn.stadna.project.repository.store.OrderRepo;
import tn.stadna.project.repository.store.ProductRepo;
import tn.stadna.project.repository.store.WishlistRepo;
import tn.stadna.project.services.storeServices.recommendation.dto.MlRecommendRequest;
import tn.stadna.project.services.storeServices.recommendation.dto.MlRecommendResponse;
import tn.stadna.project.services.storeServices.recommendation.dto.StoreRecommendationItemDto;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class StoreRecommendationService {
    private final OrderRepo orderRepo;
    private final WishlistRepo wishlistRepo;
    private final ProductRepo productRepo;
    private final StoreMlClient storeMlClient;

    public Map<String, Object> triggerTraining() {
        Map<String, Object> result = storeMlClient.train();
        log.info("ML train triggered result={}", result);
        return result;
    }

    public List<StoreRecommendationItemDto> recommendForUser(Long userId, List<Long> viewedIds, int limit) {
        int safeLimit = Math.max(1, limit);

        List<Order> orders = orderRepo.findByUserIdNonCart(String.valueOf(userId));
        Set<Long> boughtIds = extractBoughtProductIds(orders);
        List<Long> historyIds = new ArrayList<>(boughtIds);

        List<Long> wishlistIds = wishlistRepo.findByUser_Id(userId).stream()
                .map(Wishlist::getProduct)
                .map(Product::getId)
                .filter(id -> id != null && id > 0)
                .distinct()
                .toList();

        List<Product> catalog = productRepo.findCatalogVisible();
        Map<Long, Product> productById = catalog.stream()
                .filter(p -> p.getId() != null)
                .collect(Collectors.toMap(Product::getId, p -> p, (a, b) -> a, LinkedHashMap::new));

        MlRecommendRequest request = new MlRecommendRequest(
                userId,
                historyIds,
                wishlistIds,
                viewedIds == null ? List.of() : viewedIds,
                safeLimit,
                toCatalogPayload(catalog)
        );

        try {
            MlRecommendResponse response = storeMlClient.recommend(request);
            List<StoreRecommendationItemDto> items = mapMlResponse(response, productById, boughtIds, safeLimit);
            if (!items.isEmpty()) {
                log.info("ML recommendations generated for user={} items={}", userId, items.size());
                return items;
            }
        } catch (Exception ex) {
            log.warn("ML recommendation service failed for user={} fallback=popular error={}", userId, ex.toString());
        }

        List<StoreRecommendationItemDto> fallback = buildPopularFallback(boughtIds, productById, safeLimit);
        log.info("Fallback recommendations generated for user={} items={}", userId, fallback.size());
        return fallback;
    }

    private static Set<Long> extractBoughtProductIds(List<Order> orders) {
        Set<Long> ids = new LinkedHashSet<>();
        for (Order order : orders) {
            for (OrderItem item : order.getOrderItems() == null ? List.<OrderItem>of() : order.getOrderItems()) {
                Product p = item.getProduct();
                if (p != null && p.getId() != null) {
                    ids.add(p.getId());
                }
            }
        }
        return ids;
    }

    private List<MlRecommendRequest.MlCatalogProduct> toCatalogPayload(List<Product> catalog) {
        return catalog.stream()
                .filter(p -> p.getId() != null)
                .map(p -> new MlRecommendRequest.MlCatalogProduct(
                        p.getId(),
                        p.getCategory() != null ? p.getCategory().getName() : "unknown",
                        p.getPrice(),
                        p.getDescription()
                ))
                .toList();
    }

    private List<StoreRecommendationItemDto> mapMlResponse(
            MlRecommendResponse response,
            Map<Long, Product> productById,
            Set<Long> boughtIds,
            int limit
    ) {
        if (response == null || response.recommended_products() == null) {
            return List.of();
        }
        List<StoreRecommendationItemDto> out = new ArrayList<>();
        Set<Long> seen = new LinkedHashSet<>();
        for (MlRecommendResponse.MlRecommendationItem rec : response.recommended_products()) {
            Long pid = rec.product_id();
            if (pid == null || seen.contains(pid) || boughtIds.contains(pid)) {
                continue;
            }
            Product product = productById.get(pid);
            if (product == null || !isInStock(product)) {
                continue;
            }
            seen.add(pid);
            out.add(new StoreRecommendationItemDto(
                    pid,
                    rec.score() == null ? 0.0 : rec.score(),
                    rec.source() == null ? "hybrid" : rec.source(),
                    product
            ));
            if (out.size() >= limit) {
                break;
            }
        }
        return out;
    }

    private List<StoreRecommendationItemDto> buildPopularFallback(
            Set<Long> boughtIds,
            Map<Long, Product> productById,
            int limit
    ) {
        Map<Long, Double> popularity = new LinkedHashMap<>();
        for (Order order : orderRepo.findAllWithItems()) {
            if (order.getStatus() == Order.Status.CART) {
                continue;
            }
            for (OrderItem item : order.getOrderItems() == null ? List.<OrderItem>of() : order.getOrderItems()) {
                Product p = item.getProduct();
                if (p == null || p.getId() == null) {
                    continue;
                }
                long qty = item.getQuantity() == null ? 1 : item.getQuantity();
                popularity.merge(p.getId(), (double) qty, Double::sum);
            }
        }

        double max = popularity.values().stream().max(Double::compareTo).orElse(1.0);
        return popularity.entrySet().stream()
                .filter(e -> !boughtIds.contains(e.getKey()))
                .filter(e -> productById.containsKey(e.getKey()))
                .filter(e -> isInStock(productById.get(e.getKey())))
                .sorted(Map.Entry.<Long, Double>comparingByValue(Comparator.reverseOrder()))
                .limit(limit)
                .map(e -> new StoreRecommendationItemDto(
                        e.getKey(),
                        e.getValue() / max,
                        "popular_fallback",
                        productById.get(e.getKey())
                ))
                .toList();
    }

    private boolean isInStock(Product p) {
        if (p == null || !p.isAvailable()) {
            return false;
        }
        Integer qty = p.getNbInStore();
        return qty != null && qty > 0;
    }
}
