package tn.stadna.project.services.storeServices.recommendation.dto;

import java.util.List;

public record MlRecommendRequest(
        Long user_id,
        List<Long> history,
        List<Long> wishlist,
        List<Long> viewed,
        Integer top_n,
        List<MlCatalogProduct> catalog
) {
    public record MlCatalogProduct(
            Long product_id,
            String category,
            Double price,
            String description
    ) {
    }
}
