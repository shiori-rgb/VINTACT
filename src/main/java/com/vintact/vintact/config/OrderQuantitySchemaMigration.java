package com.vintact.vintact.config;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
public class OrderQuantitySchemaMigration {
    public OrderQuantitySchemaMigration(JdbcTemplate jdbcTemplate) {
        try {
            jdbcTemplate.execute("ALTER TABLE orders ADD COLUMN quantity INT NOT NULL DEFAULT 1 AFTER bottle_price");
        } catch (Exception ignored) {
            // Existing installations already have the column.
        }
    }
}
