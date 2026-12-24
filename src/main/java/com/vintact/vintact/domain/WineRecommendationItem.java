package com.vintact.vintact.domain;

import java.math.BigDecimal;

public record WineRecommendationItem(Long id, String name, String originalName, String producer,
                                     String wineType, String country, String region, String appellation,
                                     String characteristics, String sweetnessCategory, BigDecimal referencePrice,
                                     boolean deleted, String recommendationReason) {
    public static WineRecommendationItem from(Wine wine, String reason) {
        return new WineRecommendationItem(wine.getId(), wine.getName(), wine.getOriginalName(), wine.getProducer(),
                wine.getWineType(), wine.getCountry(), wine.getRegion(), wine.getAppellation(), wine.getCharacteristics(),
                wine.getSweetnessCategory(), wine.getReferencePrice(), wine.isDeleted(), reason);
    }
}
