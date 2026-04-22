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
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;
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

    public List<StoreRecommendationItemDto> recommendForUser(Long userId, List<Long> viewedIds, int limit, String searchQuery) {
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

        List<Long> normalizedViewed = (viewedIds == null ? List.<Long>of() : viewedIds).stream()
                .filter(id -> id != null && id > 0)
                .distinct()
                .toList();

        List<Long> cartProductIds = loadOpenCartProductIds(userId);

        if (historyIds.isEmpty() && wishlistIds.isEmpty() && normalizedViewed.isEmpty() && cartProductIds.isEmpty()) {
            log.info("Store recommendations skipped (cold user): userId={}", userId);
            return List.of();
        }

        List<Product> catalog = productRepo.findCatalogVisible();
        Map<Long, Product> productById = catalog.stream()
                .filter(p -> p.getId() != null)
                .collect(Collectors.toMap(Product::getId, p -> p, (a, b) -> a, LinkedHashMap::new));

        // Ask ML for extra candidates: strict in-stock filtering used to drop most rows, leaving the same 1–2 SKUs.
        int mlTopN = Math.min(64, Math.max(safeLimit * 6, safeLimit));

        String search = searchQuery == null ? "" : searchQuery.trim();

        MlRecommendRequest request = new MlRecommendRequest(
                userId,
                historyIds,
                wishlistIds,
                normalizedViewed,
                cartProductIds,
                mlTopN,
                search.isEmpty() ? null : search,
                toCatalogPayload(catalog)
        );

        try {
            MlRecommendResponse response = storeMlClient.recommend(request);
            List<StoreRecommendationItemDto> items = mapMlResponse(response, productById, boughtIds, safeLimit);
            if (!items.isEmpty()) {
                log.info("ML recommendations generated for user={} items={}", userId, items.size());
                return spreadScoresIfTied(items);
            }
            log.warn("ML returned no mappable in-catalog items for user={} (check stock flags vs catalog)", userId);
        } catch (Exception ex) {
            log.warn("ML recommendation service failed for user={} fallback=popular error={}", userId, ex.toString());
        }

        List<StoreRecommendationItemDto> fallback = buildPopularFallback(boughtIds, productById, safeLimit, search);
        log.info("Fallback recommendations generated for user={} items={}", userId, fallback.size());
        return spreadScoresIfTied(fallback);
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

    private List<Long> loadOpenCartProductIds(Long userId) {
        Optional<Order> head = orderRepo.findFirstByUserIdAndStatusOrderByIdDesc(String.valueOf(userId), Order.Status.CART);
        if (head.isEmpty()) {
            return List.of();
        }
        return orderRepo.findByIdWithItems(head.get().getId())
                .map(StoreRecommendationService::distinctProductIdsFromOrder)
                .orElse(List.of());
    }

    private static List<Long> distinctProductIdsFromOrder(Order order) {
        if (order.getOrderItems() == null) {
            return List.of();
        }
        return order.getOrderItems().stream()
                .map(OrderItem::getProduct)
                .filter(Objects::nonNull)
                .map(Product::getId)
                .filter(id -> id != null && id > 0)
                .distinct()
                .toList();
    }

    private List<MlRecommendRequest.MlCatalogProduct> toCatalogPayload(List<Product> catalog) {
        return catalog.stream()
                .filter(p -> p.getId() != null)
                .map(p -> new MlRecommendRequest.MlCatalogProduct(
                        p.getId(),
                        p.getName() != null ? p.getName() : "",
                        p.getCategory() != null ? p.getCategory().getName() : "unknown",
                        p.getPrice(),
                        p.getDescription() != null ? p.getDescription() : ""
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
            if (product == null || !isEligibleForRecommendationStrip(product)) {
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

    private static boolean productMatchesActiveSearch(Product p, String searchQuery) {
        if (searchQuery == null || searchQuery.isBlank()) {
            return true;
        }
        String blob = ((p.getName() != null ? p.getName() : "") + " "
                        + (p.getCategory() != null && p.getCategory().getName() != null ? p.getCategory().getName() : "")
                        + " " + (p.getDescription() != null ? p.getDescription() : ""))
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", " ")
                .trim();
        if (blob.isEmpty()) {
            return false;
        }
        for (String raw : searchQuery.toLowerCase(Locale.ROOT).split("[^a-z0-9]+")) {
            if (raw.length() < 2) {
                continue;
            }
            Pattern pat = Pattern.compile("\\b" + Pattern.quote(raw) + "\\b", Pattern.CASE_INSENSITIVE);
            if (!pat.matcher(blob).find()) {
                return false;
            }
        }
        return true;
    }

    private List<StoreRecommendationItemDto> buildPopularFallback(
            Set<Long> boughtIds,
            Map<Long, Product> productById,
            int limit,
            String searchQuery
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
                .filter(e -> isEligibleForRecommendationStrip(productById.get(e.getKey())))
                .filter(e -> productMatchesActiveSearch(productById.get(e.getKey()), searchQuery))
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

    /**
     * Catalog already limits to {@code available=true}. For recommendations we still show
     * low / zero stock so personalization is not reduced to the same two in-stock SKUs after ML ranking.
     * Purchase eligibility stays enforced on product pages and add-to-cart.
     */
    private static boolean isEligibleForRecommendationStrip(Product p) {
        return p != null && p.isAvailable();
    }

    /**
     * When popularity or ML scores tie within a small epsilon, the UI rounds both to the same percent.
     * Spread scores by rank while preserving list order from the model / fallback.
     */
    private static List<StoreRecommendationItemDto> spreadScoresIfTied(List<StoreRecommendationItemDto> items) {
        if (items.size() < 2) {
            return items;
        }
        final double eps = 0.012;
        double first = items.get(0).relevanceScore() == null ? 0.0 : items.get(0).relevanceScore();
        boolean tied = items.stream()
                .allMatch(x -> Math.abs((x.relevanceScore() == null ? 0.0 : x.relevanceScore()) - first) < eps);
        if (!tied) {
            return items;
        }
        int n = items.size();
        List<StoreRecommendationItemDto> out = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            StoreRecommendationItemDto it = items.get(i);
            double spread = Math.max(0.06, 1.0 - (i * 0.88 / Math.max(n - 1, 1)));
            out.add(new StoreRecommendationItemDto(
                    it.productId(),
                    spread,
                    it.source(),
                    it.product()
            ));
        }
        return out;
    }
}
