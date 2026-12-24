package com.vintact.vintact.controller;

import com.vintact.vintact.domain.Wine;
import com.vintact.vintact.service.WineService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/recommendations")
public class UnifiedRecommendationController {
    private final WineService service;

    public UnifiedRecommendationController(WineService service) { this.service = service; }

    @GetMapping
    public String recommend(@RequestParam(required = false) String keyword,
                            @RequestParam(required = false) String name,
                            @RequestParam(required = false) String producer,
                            @RequestParam(required = false) String type,
                            @RequestParam(required = false) String country,
                            @RequestParam(required = false) String taste,
                            @RequestParam(required = false) String characteristic,
                            @RequestParam(required = false) Integer budget,
                            Model model) {
        List<Wine> all = service.search(null);
        String mergedKeyword = keyword != null && !keyword.isBlank() ? keyword
                : (name != null && !name.isBlank() ? name : producer);
        String normalizedType = normalize(type);
        String normalizedCountry = normalize(country);
        String normalizedTaste = normalize(taste);
        String normalizedCharacteristic = normalize(characteristic);
        boolean hasRecommendationCriteria = !normalizedType.isBlank() || !normalizedCountry.isBlank()
                || !normalizedTaste.isBlank() || !normalizedCharacteristic.isBlank() || budget != null;

        List<Wine> base = all.stream()
                .filter(w -> normalizedType.isBlank() || normalizedType.equals(normalize(w.getWineType())))
                .filter(w -> normalizedCountry.isBlank() || contains(w.getCountry(), normalizedCountry))
                .filter(w -> normalizedTaste.isBlank() || contains(w.getSweetnessCategory(), normalizedTaste)
                        || contains(w.getCharacteristics(), normalizedTaste))
                .filter(w -> normalizedCharacteristic.isBlank() || contains(w.getCharacteristics(), normalizedCharacteristic))
                .filter(w -> budget == null || (w.getReferencePrice() != null && w.getReferencePrice().intValue() <= budget))
                .toList();

        Set<Long> recommendationIds = base.stream().map(Wine::getId).collect(Collectors.toSet());
        model.addAttribute("allWines", all);
        model.addAttribute("recommendationIds", recommendationIds);
        model.addAttribute("keyword", mergedKeyword == null ? "" : mergedKeyword);
        model.addAttribute("type", type);
        model.addAttribute("country", country);
        model.addAttribute("taste", taste);
        model.addAttribute("characteristic", characteristic);
        model.addAttribute("budget", budget);
        model.addAttribute("hasRecommendationCriteria", hasRecommendationCriteria);
        model.addAttribute("hasCriteria", hasRecommendationCriteria || !normalize(mergedKeyword).isBlank());
        return "recommendations/unified";
    }

    private String normalize(String value) { return value == null ? "" : value.trim().toLowerCase(java.util.Locale.ROOT); }
    private boolean contains(String value, String keyword) { return value != null && normalize(value).contains(keyword); }
}
