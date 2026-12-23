package com.vintact.vintact.controller;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class AnalysisController {
    private final JdbcTemplate jdbc;
    public AnalysisController(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    @GetMapping("/analysis")
    public String analysis(Model model) {
        model.addAttribute("wineCount", number("SELECT COUNT(*) FROM wines WHERE is_deleted=FALSE"));
        model.addAttribute("myWineCount", number("SELECT COUNT(*) FROM my_wines WHERE is_active=TRUE"));
        model.addAttribute("customerCount", number("SELECT COUNT(*) FROM customers WHERE is_deleted=FALSE"));
        model.addAttribute("serviceCount", number("SELECT COUNT(*) FROM service_tables WHERE status<>'DELETED'"));
        model.addAttribute("proposalCount", number("SELECT COUNT(*) FROM wine_proposals"));
        model.addAttribute("orderCount", number("SELECT COUNT(*) FROM orders WHERE status='CONFIRMED'"));
        model.addAttribute("salesTotal", number("SELECT COALESCE(SUM(final_amount),0) FROM orders WHERE status='CONFIRMED'"));
        return "analysis/index";
    }

    private long number(String sql) {
        Number value = jdbc.queryForObject(sql, Number.class);
        return value == null ? 0L : value.longValue();
    }
}
