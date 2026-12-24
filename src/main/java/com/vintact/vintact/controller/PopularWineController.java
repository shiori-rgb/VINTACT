package com.vintact.vintact.controller;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.List;
import java.util.Map;

@Controller
public class PopularWineController {
    private final JdbcTemplate jdbc;

    public PopularWineController(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    @GetMapping("/popular-wines")
    public String popularWines(Model model) {
        List<Map<String, Object>> wines = jdbc.queryForList("SELECT w.id,w.name,w.producer,w.wine_type,w.country,w.characteristics,"
                + "SUM(o.quantity) AS total_quantity,SUM(o.final_amount) AS total_sales "
                + "FROM orders o JOIN wines w ON w.id=o.wine_id "
                + "WHERE o.status='CONFIRMED' AND w.is_deleted=FALSE "
                + "GROUP BY w.id,w.name,w.producer,w.wine_type,w.country,w.characteristics "
                + "ORDER BY total_quantity DESC,total_sales DESC,w.name LIMIT 5");
        model.addAttribute("wines", wines);
        return "wines/popular";
    }
}
