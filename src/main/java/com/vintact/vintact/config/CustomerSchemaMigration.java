package com.vintact.vintact.config;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
public class CustomerSchemaMigration {
    public CustomerSchemaMigration(JdbcTemplate jdbcTemplate) {
        try {
            jdbcTemplate.execute("ALTER TABLE customers ADD COLUMN registered_guest_count SMALLINT");
        } catch (Exception ignored) {
            // Existing installations already have the column.
        }
    }
}
