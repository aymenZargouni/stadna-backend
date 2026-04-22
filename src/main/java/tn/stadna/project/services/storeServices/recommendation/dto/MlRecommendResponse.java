package tn.stadna.project.services.storeServices.recommendation.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

public record MlRecommendResponse(
        @JsonProperty("recommended_products")
        @JsonAlias("recommendedProducts")
        List<MlRecommendationItem> recommended_products
) {
    public record MlRecommendationItem(
            @JsonProperty("product_id")
            @JsonAlias("productId")
            Long product_id,
            Double score,
            String source
    ) {
    }
}
