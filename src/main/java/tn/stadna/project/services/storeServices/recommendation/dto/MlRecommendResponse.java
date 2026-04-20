package tn.stadna.project.services.storeServices.recommendation.dto;

import java.util.List;

public record MlRecommendResponse(List<MlRecommendationItem> recommended_products) {
    public record MlRecommendationItem(
            Long product_id,
            Double score,
            String source
    ) {
    }
}
