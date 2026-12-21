package com.vintact.vintact.config;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
public class ServiceTableSchemaMigration {
    public ServiceTableSchemaMigration(JdbcTemplate jdbcTemplate) {
        addColumnIfMissing(jdbcTemplate, "customer_name VARCHAR(100)");
        addColumnIfMissing(jdbcTemplate, "ordered_wine_text VARCHAR(500)");
        addColumnIfMissing(jdbcTemplate, "service_flow TEXT");
        addColumnIfMissing(jdbcTemplate, "memo TEXT");
    }

    private void addColumnIfMissing(JdbcTemplate jdbcTemplate, String definition) {
        try {
            jdbcTemplate.execute("ALTER TABLE service_tables ADD COLUMN " + definition);
        } catch (Exception ignored) {
            // Existing installations already have the column.
        }
    }
}
