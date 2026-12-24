package com.vintact.vintact.controller;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.http.ResponseEntity;

@Controller
public class SalesAnalysisController {
    private static final ZoneId JAPAN = ZoneId.of("Asia/Tokyo");
    private final JdbcTemplate jdbc;

    public SalesAnalysisController(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    @GetMapping("/sales-analysis")
    public String index(@RequestParam(required = false) LocalDate start,
                        @RequestParam(required = false) LocalDate end, Model model) {
        boolean hasRequestedRange = start != null || end != null;
        LocalDate today = LocalDate.now(JAPAN);
        LocalDate to = end == null ? today : end;
        LocalDate from = start == null ? to.minusDays(6) : start;
        boolean invalidRange = from.isAfter(to);
        LocalDate displayStart = from;
        LocalDate displayEnd = to;
        if (invalidRange) { model.addAttribute("error", "開始日は終了日以前の日付にしてください。"); from = LocalDate.now(); to = from; }

        long tableCount = number("SELECT COUNT(*) FROM service_tables st JOIN business_days bd ON bd.id=st.business_day_id WHERE bd.business_date BETWEEN ? AND ? AND st.status<>'DELETED'", from, to);
        BigDecimal sales = money("SELECT COALESCE(SUM(o.final_amount),0) FROM orders o JOIN service_tables st ON st.id=o.service_table_id JOIN business_days bd ON bd.id=st.business_day_id WHERE bd.business_date BETWEEN ? AND ? AND st.status<>'DELETED'", from, to);
        long orderCount = number("SELECT COUNT(*) FROM orders o JOIN service_tables st ON st.id=o.service_table_id JOIN business_days bd ON bd.id=st.business_day_id WHERE bd.business_date BETWEEN ? AND ? AND st.status<>'DELETED' AND o.status='CONFIRMED'", from, to);
        long proposalTables = number("SELECT COUNT(DISTINCT p.service_table_id) FROM wine_proposals p JOIN service_tables st ON st.id=p.service_table_id JOIN business_days bd ON bd.id=st.business_day_id WHERE bd.business_date BETWEEN ? AND ? AND st.status<>'DELETED'", from, to);
        long purchasedProposalTables = number("SELECT COUNT(DISTINCT p.service_table_id) FROM wine_proposals p JOIN service_tables st ON st.id=p.service_table_id JOIN business_days bd ON bd.id=st.business_day_id WHERE bd.business_date BETWEEN ? AND ? AND st.status<>'DELETED' AND (p.result_type='PURCHASED' OR EXISTS (SELECT 1 FROM orders o WHERE o.proposal_id=p.id))", from, to);
        long orderTables = number("SELECT COUNT(DISTINCT o.service_table_id) FROM orders o JOIN service_tables st ON st.id=o.service_table_id JOIN business_days bd ON bd.id=st.business_day_id WHERE bd.business_date BETWEEN ? AND ? AND st.status<>'DELETED'", from, to);
        long additionalTables = number("SELECT COUNT(DISTINCT o.service_table_id) FROM orders o JOIN service_tables st ON st.id=o.service_table_id JOIN business_days bd ON bd.id=st.business_day_id WHERE bd.business_date BETWEEN ? AND ? AND st.status<>'DELETED' AND o.order_timing='ADDITIONAL'", from, to);

        Map<String, Object> metrics = new LinkedHashMap<>();
        metrics.put("sales", sales); metrics.put("tableCount", tableCount);
        metrics.put("average", tableCount == 0 ? BigDecimal.ZERO : sales.divide(BigDecimal.valueOf(tableCount), 0, RoundingMode.HALF_UP));
        metrics.put("conversion", rate(purchasedProposalTables, proposalTables));
        metrics.put("additional", rate(additionalTables, orderTables));
        model.addAttribute("metrics", metrics);
        model.addAttribute("bands", bands(from, to));
        model.addAttribute("rows", rows(from, to));
        model.addAttribute("daily", daily(from, to));
        model.addAttribute("monthly", monthly(from, to));
        model.addAttribute("wineSummary", wineSummary(from, to));
        model.addAttribute("declineReasons", declineReasons(from, to));
        model.addAttribute("noSalesMessage", hasRequestedRange && orderCount == 0);
        model.addAttribute("previousMonthSummary", previousMonthSummary(today));
        LocalDate previousTo = from.minusDays(1);
        long periodDays = ChronoUnit.DAYS.between(from, to) + 1;
        LocalDate previousFrom = previousTo.minusDays(periodDays - 1);
        model.addAttribute("previous", previousStats(previousFrom, previousTo));
        model.addAttribute("start", invalidRange ? displayStart : from); model.addAttribute("end", invalidRange ? displayEnd : to);
        return "analysis/sales-new";
    }

    private List<Map<String, Object>> bands(LocalDate from, LocalDate to) {
        List<Map<String, Object>> result = new ArrayList<>();
        result.add(band("1万5千円未満", null, new BigDecimal("15000"), from, to));
        result.add(band("1万5千円以上〜2万円未満", new BigDecimal("15000"), new BigDecimal("20000"), from, to));
        result.add(band("2万円以上〜3万円未満", new BigDecimal("20000"), new BigDecimal("30000"), from, to));
        result.add(band("3万円以上", new BigDecimal("30000"), null, from, to));
        return result;
    }

    private Map<String, Object> band(String label, BigDecimal min, BigDecimal max, LocalDate from, LocalDate to) {
        String condition = min == null ? "p.proposed_price < ?" : max == null ? "p.proposed_price >= ?" : "p.proposed_price >= ? AND p.proposed_price < ?";
        String purchased = " AND (p.result_type='PURCHASED' OR EXISTS (SELECT 1 FROM orders o2 WHERE o2.proposal_id=p.id))";
        List<Object> args = new ArrayList<>(); args.add(from); args.add(to); if (min != null) args.add(min); if (max != null) args.add(max);
        long denominator = jdbc.queryForObject("SELECT COUNT(DISTINCT p.service_table_id) FROM wine_proposals p JOIN service_tables st ON st.id=p.service_table_id JOIN business_days bd ON bd.id=st.business_day_id WHERE bd.business_date BETWEEN ? AND ? AND st.status<>'DELETED' AND " + condition, Long.class, args.toArray());
        List<Object> purchasedArgs = new ArrayList<>(args);
        long numerator = jdbc.queryForObject("SELECT COUNT(DISTINCT p.service_table_id) FROM wine_proposals p JOIN service_tables st ON st.id=p.service_table_id JOIN business_days bd ON bd.id=st.business_day_id WHERE bd.business_date BETWEEN ? AND ? AND st.status<>'DELETED' AND " + condition + purchased, Long.class, purchasedArgs.toArray());
        Map<String, Object> row = new LinkedHashMap<>(); row.put("label", label); row.put("rate", rate(numerator, denominator)); return row;
    }

    private List<Map<String, Object>> rows(LocalDate from, LocalDate to) {
        return jdbc.queryForList("SELECT st.id,bd.business_date,st.table_label,st.budget,COALESCE((SELECT SUM(o.final_amount) FROM orders o WHERE o.service_table_id=st.id),0) AS sales FROM service_tables st JOIN business_days bd ON bd.id=st.business_day_id WHERE bd.business_date BETWEEN ? AND ? AND st.status<>'DELETED' ORDER BY bd.business_date DESC,st.id DESC", from, to);
    }

    private List<Map<String, Object>> daily(LocalDate from, LocalDate to) {
        return addBars(jdbc.queryForList("SELECT bd.business_date AS label,COUNT(DISTINCT st.id) AS tables,COALESCE(SUM(o.final_amount),0) AS sales FROM business_days bd LEFT JOIN service_tables st ON st.business_day_id=bd.id AND st.status<>'DELETED' LEFT JOIN orders o ON o.service_table_id=st.id WHERE bd.business_date BETWEEN ? AND ? GROUP BY bd.business_date ORDER BY bd.business_date", from, to));
    }

    private List<Map<String, Object>> monthly(LocalDate from, LocalDate to) {
        Map<YearMonth, Map<String, Object>> grouped = new LinkedHashMap<>();
        for (Map<String, Object> row : daily(from, to)) {
            Object raw = row.get("label");
            LocalDate date = raw instanceof java.sql.Date sqlDate ? sqlDate.toLocalDate() : LocalDate.parse(raw.toString());
            YearMonth month = YearMonth.from(date);
            Map<String, Object> target = grouped.computeIfAbsent(month, ignored -> {
                Map<String, Object> value = new LinkedHashMap<>();
                value.put("label", month.toString());
                value.put("tables", 0L);
                value.put("sales", BigDecimal.ZERO);
                return value;
            });
            target.put("tables", ((Number) target.get("tables")).longValue() + ((Number) row.get("tables")).longValue());
            target.put("sales", ((BigDecimal) target.get("sales")).add(new BigDecimal(row.get("sales").toString())));
        }
        return addBars(new ArrayList<>(grouped.values()));
    }

    private List<Map<String, Object>> addBars(List<Map<String, Object>> rows) {
        BigDecimal max = rows.stream().map(row -> new BigDecimal(row.get("sales").toString())).max(BigDecimal::compareTo).orElse(BigDecimal.ZERO);
        for (Map<String, Object> row : rows) {
            BigDecimal sales = new BigDecimal(row.get("sales").toString());
            row.put("barWidth", max.signum() == 0 ? 0 : sales.multiply(BigDecimal.valueOf(100)).divide(max, 1, RoundingMode.HALF_UP));
        }
        return rows;
    }

    private List<Map<String, Object>> wineSummary(LocalDate from, LocalDate to) {
        return jdbc.queryForList("SELECT w.name AS label,SUM(o.quantity) AS bottles,SUM(o.final_amount) AS sales FROM orders o JOIN wines w ON w.id=o.wine_id JOIN service_tables st ON st.id=o.service_table_id JOIN business_days bd ON bd.id=st.business_day_id WHERE bd.business_date BETWEEN ? AND ? AND st.status<>'DELETED' GROUP BY w.id,w.name ORDER BY sales DESC", from, to);
    }

    private List<Map<String, Object>> declineReasons(LocalDate from, LocalDate to) {
        return jdbc.queryForList("SELECT COALESCE(NULLIF(TRIM(p.appeal_points),''),'未入力') AS label,COUNT(*) AS count FROM wine_proposals p JOIN service_tables st ON st.id=p.service_table_id JOIN business_days bd ON bd.id=st.business_day_id WHERE bd.business_date BETWEEN ? AND ? AND st.status<>'DELETED' AND p.result_type<>'PURCHASED' GROUP BY COALESCE(NULLIF(TRIM(p.appeal_points),''),'未入力') ORDER BY count DESC", from, to);
    }

    private Map<String, Object> previousStats(LocalDate from, LocalDate to) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("sales", money("SELECT COALESCE(SUM(o.final_amount),0) FROM orders o JOIN service_tables st ON st.id=o.service_table_id JOIN business_days bd ON bd.id=st.business_day_id WHERE bd.business_date BETWEEN ? AND ? AND st.status<>'DELETED'", from, to));
        result.put("tables", number("SELECT COUNT(*) FROM service_tables st JOIN business_days bd ON bd.id=st.business_day_id WHERE bd.business_date BETWEEN ? AND ? AND st.status<>'DELETED'", from, to));
        result.put("from", from); result.put("to", to);
        return result;
    }

    private Map<String, Object> previousMonthSummary(LocalDate today) {
        LocalDate monthStart = today.minusMonths(1).withDayOfMonth(1);
        LocalDate monthEnd = monthStart.withDayOfMonth(monthStart.lengthOfMonth());
        long businessDays = number("SELECT COUNT(DISTINCT bd.business_date) FROM business_days bd JOIN service_tables st ON st.business_day_id=bd.id WHERE bd.business_date BETWEEN ? AND ? AND st.status<>'DELETED'", monthStart, monthEnd);
        BigDecimal sales = money("SELECT COALESCE(SUM(o.final_amount),0) FROM orders o JOIN service_tables st ON st.id=o.service_table_id JOIN business_days bd ON bd.id=st.business_day_id WHERE bd.business_date BETWEEN ? AND ? AND st.status<>'DELETED'", monthStart, monthEnd);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("label", monthStart.getYear() + "年" + monthStart.getMonthValue() + "月");
        result.put("businessDays", businessDays);
        result.put("sales", sales);
        result.put("average", businessDays == 0 ? BigDecimal.ZERO : sales.divide(BigDecimal.valueOf(businessDays), 0, RoundingMode.HALF_UP));
        result.put("available", businessDays > 0);
        return result;
    }

    @GetMapping("/sales-analysis.csv")
    public ResponseEntity<byte[]> csv(@RequestParam(required = false) LocalDate start, @RequestParam(required = false) LocalDate end) {
        LocalDate to = end == null ? LocalDate.now(JAPAN) : end;
        LocalDate from = start == null ? to.minusDays(6) : start;
        if (from.isAfter(to)) { LocalDate swap = from; from = to; to = swap; }
        StringBuilder csv = new StringBuilder("営業日,卓番号,予算,売上,差額\n");
        for (Map<String, Object> row : rows(from, to)) {
            BigDecimal rowSales = new BigDecimal(row.get("sales").toString());
            Object rowBudget = row.get("budget");
            BigDecimal difference = rowBudget == null ? null : rowSales.subtract(new BigDecimal(rowBudget.toString()));
            csv.append(csvValue(row.get("business_date"))).append(',').append(csvValue(row.get("table_label"))).append(',').append(csvValue(rowBudget)).append(',').append(rowSales.toPlainString()).append(',').append(difference == null ? "" : difference.toPlainString()).append('\n');
        }
        return ResponseEntity.ok().header("Content-Disposition", "attachment; filename=VINTACT-sales.csv").body(("\uFEFF" + csv).getBytes(StandardCharsets.UTF_8));
    }

    private String csvValue(Object value) { return value == null ? "" : "\"" + value.toString().replace("\"", "\"\"") + "\""; }

    private String rate(long numerator, long denominator) { return denominator == 0 ? "—" : (BigDecimal.valueOf(numerator * 100.0 / denominator).setScale(0, RoundingMode.HALF_UP) + "%（" + numerator + "/" + denominator + "卓）"); }
    private long number(String sql, Object... args) { Long value = jdbc.queryForObject(sql, Long.class, args); return value == null ? 0 : value; }
    private BigDecimal money(String sql, Object... args) { BigDecimal value = jdbc.queryForObject(sql, BigDecimal.class, args); return value == null ? BigDecimal.ZERO : value; }
}
