package com.vintact.vintact.controller;

import com.vintact.vintact.domain.Wine;
import com.vintact.vintact.domain.WineRecommendationItem;
import com.vintact.vintact.domain.WineSearchCriteria;
import com.vintact.vintact.domain.CustomerInsight;
import com.vintact.vintact.domain.CustomerSearchResult;
import com.vintact.vintact.domain.CustomerWineHistory;
import com.vintact.vintact.service.CustomerInsightService;
import com.vintact.vintact.service.WineRecommendationService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.security.access.prepost.PreAuthorize;

import java.util.List;

@RestController
@RequestMapping("/api/recommendations")
public class RecommendationApiController {
    private final WineRecommendationService recommendations;
    private final CustomerInsightService customerInsights;

    public RecommendationApiController(WineRecommendationService recommendations, CustomerInsightService customerInsights) {
        this.recommendations = recommendations;
        this.customerInsights = customerInsights;
    }

    @GetMapping("/customers")
    public List<CustomerSearchResult> customers(@RequestParam(required = false) String keyword) {
        return customerInsights.search(keyword);
    }

    @GetMapping("/customers/{id}")
    public CustomerInsight customer(@org.springframework.web.bind.annotation.PathVariable Long id) {
        return customerInsights.insight(id);
    }

    @GetMapping("/customers/{id}/history")
    public List<CustomerWineHistory> history(@org.springframework.web.bind.annotation.PathVariable Long id) {
        return customerInsights.history(id);
    }

    @org.springframework.web.bind.annotation.PostMapping("/customers/{id}/preferences")
    @PreAuthorize("hasAnyRole('OWNER','MANAGER')")
    public CustomerInsight updatePreferences(@org.springframework.web.bind.annotation.PathVariable Long id,
                                             @RequestParam(required = false) String preferences) {
        customerInsights.updatePreferences(id, preferences);
        return customerInsights.insight(id);
    }

    @GetMapping
    public List<WineRecommendationItem> recommend(@RequestParam(required = false) String keyword,
                                @RequestParam(required = false) String type,
                                @RequestParam(required = false) String country,
                                @RequestParam(required = false) String taste,
                                @RequestParam(required = false) String characteristic,
                                @RequestParam(required = false) Integer budget,
                                @RequestParam(required = false) Long customerId) {
        List<Wine> result = recommendations.recommend(WineSearchCriteria.of(keyword, type, country, taste, characteristic, budget));
        return customerInsights.rank(customerId, result);
    }
}
