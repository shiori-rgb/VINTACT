package com.vintact.vintact.service;

import com.vintact.vintact.domain.Customer;
import com.vintact.vintact.domain.CustomerInsight;
import com.vintact.vintact.domain.CustomerSearchResult;
import com.vintact.vintact.domain.CustomerWineHistory;
import com.vintact.vintact.domain.Wine;
import com.vintact.vintact.domain.WineRecommendationItem;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

@Service
public class CustomerInsightService {
    private final JdbcTemplate jdbc;
    private final CustomerService customers;

    public CustomerInsightService(JdbcTemplate jdbc, CustomerService customers) {
        this.jdbc = jdbc;
        this.customers = customers;
    }

    public List<CustomerSearchResult> search(String keyword) {
        String q = keyword == null ? "" : keyword.trim();
        String like = "%" + q + "%";
        return jdbc.query("SELECT id,management_name,management_code FROM customers "
                        + "WHERE is_deleted=FALSE AND (management_name LIKE ? OR management_code LIKE ?) "
                        + "ORDER BY management_name LIMIT 10", (rs, rowNum) ->
                new CustomerSearchResult(rs.getLong("id"), rs.getString("management_name"), rs.getString("management_code")), like, like);
    }

    public CustomerInsight insight(Long customerId) {
        Customer customer = customers.find(customerId);
        if (customer == null) return null;
        List<String> tags = new ArrayList<>();
        if (customer.getExplicitPreferences() != null && !customer.getExplicitPreferences().isBlank()) {
            tags.add(customer.getExplicitPreferences().trim());
        }
        String preferredTaste = jdbc.query("SELECT preferred_taste FROM service_tables WHERE customer_id=? "
                        + "AND preferred_taste IS NOT NULL AND TRIM(preferred_taste)<>'' ORDER BY visited_at DESC LIMIT 1",
                rs -> rs.next() ? rs.getString(1) : null, customerId);
        if (preferredTaste != null && !preferredTaste.isBlank() && !tags.contains(preferredTaste.trim())) {
            tags.add(preferredTaste.trim());
        }
        addTopTag(tags, "SELECT w.wine_type FROM orders o JOIN service_tables st ON st.id=o.service_table_id "
                + "JOIN wines w ON w.id=o.wine_id WHERE st.customer_id=? AND o.status='CONFIRMED' GROUP BY w.wine_type ORDER BY SUM(o.quantity) DESC LIMIT 1",
                customerId, "よく選ぶ種類：", true);
        addTopTag(tags, "SELECT w.country FROM orders o JOIN service_tables st ON st.id=o.service_table_id "
                + "JOIN wines w ON w.id=o.wine_id WHERE st.customer_id=? AND o.status='CONFIRMED' GROUP BY w.country ORDER BY SUM(o.quantity) DESC LIMIT 1",
                customerId, "よく選ぶ国：", false);
        addTopTag(tags, "SELECT w.sweetness_category FROM orders o JOIN service_tables st ON st.id=o.service_table_id "
                + "JOIN wines w ON w.id=o.wine_id WHERE st.customer_id=? AND o.status='CONFIRMED' AND w.sweetness_category IS NOT NULL "
                + "GROUP BY w.sweetness_category ORDER BY SUM(o.quantity) DESC LIMIT 1", customerId, "よく選ぶ味わい：", false);
        Long history = jdbc.queryForObject("SELECT COALESCE(SUM(o.quantity),0) FROM orders o JOIN service_tables st ON st.id=o.service_table_id WHERE st.customer_id=? AND o.status='CONFIRMED'", Long.class, customerId);
        return new CustomerInsight(customer.getId(), customer.getManagementName(), customer.getManagementCode(), customer.getExplicitPreferences(), tags, history != null && history > 0);
    }

    public List<CustomerWineHistory> history(Long customerId) {
        return jdbc.query("SELECT w.name,o.ordered_at,o.quantity FROM orders o "
                        + "JOIN service_tables st ON st.id=o.service_table_id JOIN wines w ON w.id=o.wine_id "
                        + "WHERE st.customer_id=? AND o.status='CONFIRMED' ORDER BY o.ordered_at DESC LIMIT 5",
                (rs, rowNum) -> new CustomerWineHistory(rs.getString("name"), rs.getTimestamp("ordered_at").toLocalDateTime().toLocalDate().toString(), rs.getInt("quantity")), customerId);
    }

    public boolean updatePreferences(Long customerId, String preferences) {
        return customers.find(customerId) != null && jdbc.update("UPDATE customers SET explicit_preferences=?,updated_at=CURRENT_TIMESTAMP WHERE id=? AND is_deleted=FALSE",
                preferences == null || preferences.isBlank() ? null : preferences.trim(), customerId) == 1;
    }

    public List<WineRecommendationItem> rank(Long customerId, List<Wine> wines) {
        if (customerId == null || wines.isEmpty()) return wines.stream().map(wine -> WineRecommendationItem.from(wine, null)).toList();
        Map<Long, Double> scores = new HashMap<>();
        Map<Long, Long> totalCounts = new HashMap<>();
        Map<Long, Long> recentCounts = new HashMap<>();
        jdbc.query("SELECT o.wine_id,SUM(o.quantity) AS quantity FROM orders o JOIN service_tables st ON st.id=o.service_table_id "
                        + "WHERE st.customer_id=? AND o.status='CONFIRMED' GROUP BY o.wine_id", rs -> {
                    while (rs.next()) {
                        long wineId = rs.getLong("wine_id");
                        long quantity = rs.getLong("quantity");
                        scores.put(wineId, (double) quantity);
                        totalCounts.put(wineId, quantity);
                    }
                }, customerId);
        jdbc.query("SELECT o.wine_id,o.quantity,o.ordered_at FROM orders o JOIN service_tables st ON st.id=o.service_table_id "
                        + "WHERE st.customer_id=? AND o.status='CONFIRMED'", rs -> {
                    while (rs.next()) {
                        long wineId = rs.getLong("wine_id");
                        long quantity = rs.getLong("quantity");
                        long days = Math.max(0, ChronoUnit.DAYS.between(rs.getTimestamp("ordered_at").toInstant(), Instant.now()));
                        double weight = days <= 90 ? 3.0 : days <= 365 ? 2.0 : 1.0;
                        scores.merge(wineId, quantity * weight, Double::sum);
                        totalCounts.merge(wineId, quantity, Long::sum);
                        if (days <= 90) recentCounts.merge(wineId, quantity, Long::sum);
                    }
                }, customerId);
        return wines.stream()
                .sorted(Comparator.comparing((Wine w) -> scores.getOrDefault(w.getId(), 0.0)).reversed()
                        .thenComparing(Wine::getName, Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER)))
                .map(wine -> {
                    long recent = recentCounts.getOrDefault(wine.getId(), 0L);
                    long total = totalCounts.getOrDefault(wine.getId(), 0L);
                    String reason = recent > 0 ? "過去90日以内に" + recent + "本注文"
                            : total > 0 ? "過去に" + total + "本注文" : null;
                    return WineRecommendationItem.from(wine, reason);
                }).toList();
    }

    private void addTopTag(List<String> tags, String sql, Long customerId, String prefix, boolean translateType) {
        String value = jdbc.query(sql, rs -> rs.next() ? rs.getString(1) : null, customerId);
        if (value == null || value.isBlank()) return;
        if (translateType) value = switch (value) {
            case "RED" -> "赤ワイン";
            case "WHITE" -> "白ワイン";
            case "ORANGE" -> "オレンジワイン";
            case "ROSE" -> "ロゼ";
            case "SPARKLING" -> "スパークリング";
            default -> value;
        };
        String tag = prefix + value;
        if (!tags.contains(tag)) tags.add(tag);
    }
}
