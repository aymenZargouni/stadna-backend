package tn.stadna.project.services.storeServices.recommendation.dto;

import tn.stadna.project.entities.store.Product;

public record StoreRecommendationItemDto(
        Long productId,
        Double relevanceScore,
        String source,
        Product product
) {
}
