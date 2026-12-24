package com.vintact.vintact.domain;

public record WineSearchCriteria(String keyword, String type, String country,
                                 String taste, String characteristic, Integer budget) {
    public static WineSearchCriteria of(String keyword, String type, String country,
                                        String taste, String characteristic, Integer budget) {
        return new WineSearchCriteria(keyword, type, country, taste, characteristic, budget);
    }
}
