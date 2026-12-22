package com.vintact.vintact.config;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
public class WineSchemaMigration {
    public WineSchemaMigration(JdbcTemplate jdbcTemplate) {
        try {
            jdbcTemplate.execute("ALTER TABLE wines ADD COLUMN characteristics VARCHAR(1000)");
        } catch (Exception ignored) {
            // Existing installations already have the column.
        }
        try {
            jdbcTemplate.execute("ALTER TABLE wines ADD COLUMN sweetness_category VARCHAR(20)");
        } catch (Exception ignored) {
            // Existing installations already have the column.
        }
    }
}
