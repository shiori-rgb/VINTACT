package com.vintact.vintact.config;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
public class WineTalkSchemaMigration {
    public WineTalkSchemaMigration(JdbcTemplate jdbcTemplate) {
        jdbcTemplate.execute("CREATE TABLE IF NOT EXISTS wine_talks (" +
                "id BIGINT AUTO_INCREMENT PRIMARY KEY, wine_id BIGINT NOT NULL, " +
                "talk_text VARCHAR(1000) NOT NULL, sort_order INT NOT NULL DEFAULT 0, " +
                "created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP, " +
                "updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP, " +
                "CONSTRAINT fk_talk_wine FOREIGN KEY (wine_id) REFERENCES wines(id) ON DELETE CASCADE, " +
                "INDEX idx_talks_wine (wine_id, sort_order, id))");
    }
}
