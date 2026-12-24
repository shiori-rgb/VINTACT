package com.vintact.vintact.controller;

import com.vintact.vintact.domain.Wine;
import com.vintact.vintact.service.WineService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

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
                            @RequestParam(required = false) Long customerId,
                            Model model) {
        List<Wine> all = service.search(null);
        String mergedKeyword = keyword != null && !keyword.isBlank() ? keyword
                : (name != null && !name.isBlank() ? name : producer);
        model.addAttribute("allWines", all);
        model.addAttribute("keyword", mergedKeyword == null ? "" : mergedKeyword);
        model.addAttribute("type", type);
        model.addAttribute("country", country);
        model.addAttribute("taste", taste);
        model.addAttribute("characteristic", characteristic);
        model.addAttribute("budget", budget);
        model.addAttribute("customerId", customerId);
        model.addAttribute("hasCriteria", !normalize(mergedKeyword).isBlank());
        return "recommendations/unified";
    }

    private String normalize(String value) { return value == null ? "" : value.trim().toLowerCase(java.util.Locale.ROOT); }
    private boolean contains(String value, String keyword) { return value != null && normalize(value).contains(keyword); }
}
