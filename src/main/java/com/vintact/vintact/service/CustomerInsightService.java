package com.vintact.vintact.service;

import com.vintact.vintact.domain.Customer;
import com.vintact.vintact.domain.CustomerInsight;
import com.vintact.vintact.domain.CustomerSearchResult;
import com.vintact.vintact.domain.Wine;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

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
        return new CustomerInsight(customer.getId(), customer.getManagementName(), customer.getManagementCode(), tags, history != null && history > 0);
    }

    public List<Wine> rank(Long customerId, List<Wine> wines) {
        if (customerId == null || wines.isEmpty()) return wines;
        Map<Long, Long> counts = new HashMap<>();
        jdbc.query("SELECT o.wine_id,SUM(o.quantity) AS quantity FROM orders o JOIN service_tables st ON st.id=o.service_table_id "
                        + "WHERE st.customer_id=? AND o.status='CONFIRMED' GROUP BY o.wine_id", rs -> {
                    while (rs.next()) counts.put(rs.getLong("wine_id"), rs.getLong("quantity"));
                }, customerId);
        return wines.stream().sorted(Comparator.comparing((Wine w) -> counts.getOrDefault(w.getId(), 0L)).reversed()
                .thenComparing(Wine::getName, Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER))).toList();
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
