package tn.stadna.project.services.storeServices.recommendation.dto;

import java.util.List;

public record MlRecommendRequest(
        Long user_id,
        List<Long> history,
        List<Long> wishlist,
        List<Long> viewed,
        List<Long> cart,
        Integer top_n,
        String search_query,
        List<MlCatalogProduct> catalog
) {
    public record MlCatalogProduct(
            Long product_id,
            String name,
            String category,
            Double price,
            String description
    ) {
    }
}
