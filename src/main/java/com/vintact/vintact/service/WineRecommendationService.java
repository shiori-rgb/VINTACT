package com.vintact.vintact.service;

import com.vintact.vintact.domain.Wine;
import com.vintact.vintact.domain.WineSearchCriteria;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Locale;

@Service
public class WineRecommendationService {
    private final WineService wines;

    public WineRecommendationService(WineService wines) { this.wines = wines; }

    public List<Wine> recommend(WineSearchCriteria criteria) {
        String keyword = normalize(criteria.keyword());
        String type = normalize(criteria.type());
        String country = normalize(criteria.country());
        String taste = normalize(criteria.taste());
        String characteristic = normalize(criteria.characteristic());

        return wines.search(null).stream()
                .filter(w -> keyword.isBlank() || contains(w.getName(), keyword) || contains(w.getProducer(), keyword))
                .filter(w -> type.isBlank() || type.equals(normalize(w.getWineType())))
                .filter(w -> country.isBlank() || contains(w.getCountry(), country))
                .filter(w -> taste.isBlank() || contains(w.getSweetnessCategory(), taste) || contains(w.getCharacteristics(), taste))
                .filter(w -> characteristic.isBlank() || contains(w.getCharacteristics(), characteristic))
                .filter(w -> criteria.budget() == null || (w.getReferencePrice() != null
                        && w.getReferencePrice().compareTo(java.math.BigDecimal.valueOf(criteria.budget())) <= 0))
                .toList();
    }

    private String normalize(String value) { return value == null ? "" : value.trim().toLowerCase(Locale.ROOT); }
    private boolean contains(String value, String keyword) { return value != null && normalize(value).contains(keyword); }
}
