package com.vintact.vintact.controller;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Controller
public class SalesAnalysisController {
    private final JdbcTemplate jdbc;

    public SalesAnalysisController(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    @GetMapping("/sales-analysis")
    public String index(@RequestParam(required = false) LocalDate start,
                        @RequestParam(required = false) LocalDate end, Model model) {
        LocalDate to = end == null ? LocalDate.now() : end;
        LocalDate from = start == null ? to.minusDays(6) : start;
        if (from.isAfter(to)) { LocalDate tmp = from; from = to; to = tmp; }

        long tableCount = number("SELECT COUNT(*) FROM service_tables st JOIN business_days bd ON bd.id=st.business_day_id WHERE bd.business_date BETWEEN ? AND ? AND st.status='ACTIVE'", from, to);
        BigDecimal sales = money("SELECT COALESCE(SUM(o.bottle_price * o.quantity),0) FROM orders o JOIN service_tables st ON st.id=o.service_table_id JOIN business_days bd ON bd.id=st.business_day_id WHERE bd.business_date BETWEEN ? AND ? AND st.status='ACTIVE'", from, to);
        long proposalTables = number("SELECT COUNT(DISTINCT p.service_table_id) FROM wine_proposals p JOIN service_tables st ON st.id=p.service_table_id JOIN business_days bd ON bd.id=st.business_day_id WHERE bd.business_date BETWEEN ? AND ? AND st.status='ACTIVE'", from, to);
        long purchasedProposalTables = number("SELECT COUNT(DISTINCT p.service_table_id) FROM wine_proposals p JOIN service_tables st ON st.id=p.service_table_id JOIN business_days bd ON bd.id=st.business_day_id WHERE bd.business_date BETWEEN ? AND ? AND st.status='ACTIVE' AND (p.result_type='PURCHASED' OR EXISTS (SELECT 1 FROM orders o WHERE o.proposal_id=p.id))", from, to);
        long orderTables = number("SELECT COUNT(DISTINCT o.service_table_id) FROM orders o JOIN service_tables st ON st.id=o.service_table_id JOIN business_days bd ON bd.id=st.business_day_id WHERE bd.business_date BETWEEN ? AND ? AND st.status='ACTIVE'", from, to);
        long additionalTables = number("SELECT COUNT(DISTINCT o.service_table_id) FROM orders o JOIN service_tables st ON st.id=o.service_table_id JOIN business_days bd ON bd.id=st.business_day_id WHERE bd.business_date BETWEEN ? AND ? AND st.status='ACTIVE' AND o.order_timing='ADDITIONAL'", from, to);

        Map<String, Object> metrics = new LinkedHashMap<>();
        metrics.put("sales", sales); metrics.put("tableCount", tableCount);
        metrics.put("average", tableCount == 0 ? BigDecimal.ZERO : sales.divide(BigDecimal.valueOf(tableCount), 0, RoundingMode.HALF_UP));
        metrics.put("conversion", rate(purchasedProposalTables, proposalTables));
        metrics.put("additional", rate(additionalTables, orderTables));
        model.addAttribute("metrics", metrics);
        model.addAttribute("bands", bands(from, to));
        model.addAttribute("rows", rows(from, to));
        model.addAttribute("start", from); model.addAttribute("end", to);
        return "analysis/sales";
    }

    private List<Map<String, Object>> bands(LocalDate from, LocalDate to) {
        List<Map<String, Object>> result = new ArrayList<>();
        result.add(band("1万円未満", null, new BigDecimal("10000"), from, to));
        result.add(band("1万円以上〜1万5千円未満", new BigDecimal("10000"), new BigDecimal("15000"), from, to));
        result.add(band("1万5千円以上", new BigDecimal("15000"), null, from, to));
        return result;
    }

    private Map<String, Object> band(String label, BigDecimal min, BigDecimal max, LocalDate from, LocalDate to) {
        String condition = min == null ? "p.proposed_price < ?" : max == null ? "p.proposed_price >= ?" : "p.proposed_price >= ? AND p.proposed_price < ?";
        String purchased = " AND (p.result_type='PURCHASED' OR EXISTS (SELECT 1 FROM orders o2 WHERE o2.proposal_id=p.id))";
        List<Object> args = new ArrayList<>(); args.add(from); args.add(to); if (min != null) args.add(min); if (max != null) args.add(max);
        long denominator = jdbc.queryForObject("SELECT COUNT(DISTINCT p.service_table_id) FROM wine_proposals p JOIN service_tables st ON st.id=p.service_table_id JOIN business_days bd ON bd.id=st.business_day_id WHERE bd.business_date BETWEEN ? AND ? AND st.status='ACTIVE' AND " + condition, Long.class, args.toArray());
        List<Object> purchasedArgs = new ArrayList<>(args);
        long numerator = jdbc.queryForObject("SELECT COUNT(DISTINCT p.service_table_id) FROM wine_proposals p JOIN service_tables st ON st.id=p.service_table_id JOIN business_days bd ON bd.id=st.business_day_id WHERE bd.business_date BETWEEN ? AND ? AND st.status='ACTIVE' AND " + condition + purchased, Long.class, purchasedArgs.toArray());
        Map<String, Object> row = new LinkedHashMap<>(); row.put("label", label); row.put("rate", rate(numerator, denominator)); return row;
    }

    private List<Map<String, Object>> rows(LocalDate from, LocalDate to) {
        return jdbc.queryForList("SELECT st.id,bd.business_date,st.table_label,st.budget,COALESCE((SELECT SUM(o.bottle_price*o.quantity) FROM orders o WHERE o.service_table_id=st.id),0) AS sales FROM service_tables st JOIN business_days bd ON bd.id=st.business_day_id WHERE bd.business_date BETWEEN ? AND ? AND st.status='ACTIVE' ORDER BY bd.business_date DESC,st.id DESC", from, to);
    }

    private String rate(long numerator, long denominator) { return denominator == 0 ? "—" : (BigDecimal.valueOf(numerator * 100.0 / denominator).setScale(0, RoundingMode.HALF_UP) + "%（" + numerator + "/" + denominator + "卓）"); }
    private long number(String sql, Object... args) { Long value = jdbc.queryForObject(sql, Long.class, args); return value == null ? 0 : value; }
    private BigDecimal money(String sql, Object... args) { BigDecimal value = jdbc.queryForObject(sql, BigDecimal.class, args); return value == null ? BigDecimal.ZERO : value; }
}
