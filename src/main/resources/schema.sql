CREATE TABLE IF NOT EXISTS wines (
 id BIGINT AUTO_INCREMENT PRIMARY KEY, name VARCHAR(200) NOT NULL, original_name VARCHAR(200), producer VARCHAR(200) NOT NULL,
 wine_type VARCHAR(30) NOT NULL, country VARCHAR(100) NOT NULL, region VARCHAR(150), appellation VARCHAR(150), characteristics VARCHAR(1000), sweetness_category VARCHAR(20),
 reference_price DECIMAL(12,0), image_path VARCHAR(500), source_text VARCHAR(1000), is_deleted BOOLEAN NOT NULL DEFAULT FALSE,
 created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP, updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
 INDEX idx_wines_search (name, producer, country)
);
CREATE TABLE IF NOT EXISTS wine_talks (
 id BIGINT AUTO_INCREMENT PRIMARY KEY, wine_id BIGINT NOT NULL, talk_text VARCHAR(1000) NOT NULL, sort_order INT NOT NULL DEFAULT 0,
 created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP, updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
 CONSTRAINT fk_talk_wine FOREIGN KEY (wine_id) REFERENCES wines(id) ON DELETE CASCADE, INDEX idx_talks_wine (wine_id, sort_order, id)
);
CREATE TABLE IF NOT EXISTS wine_vintages (
 id BIGINT AUTO_INCREMENT PRIMARY KEY, wine_id BIGINT NOT NULL, vintage_year SMALLINT, vintage_label VARCHAR(20) NOT NULL,
 alcohol_percent DECIMAL(4,1), sweetness TINYINT, acidity TINYINT, tannin TINYINT, fruitiness TINYINT, body TINYINT, finish TINYINT,
 story_text TEXT, manufacturing_text TEXT, pairing_text TEXT, rarity_text TEXT, award_text TEXT, source_text VARCHAR(1000),
 is_deleted BOOLEAN NOT NULL DEFAULT FALSE, created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP, updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
 CONSTRAINT fk_vintage_wine FOREIGN KEY (wine_id) REFERENCES wines(id)
);
CREATE TABLE IF NOT EXISTS my_wines (
 id BIGINT AUTO_INCREMENT PRIMARY KEY, wine_id BIGINT NOT NULL, wine_vintage_id BIGINT, bottle_price DECIMAL(12,0) NOT NULL,
 memo TEXT, is_active BOOLEAN NOT NULL DEFAULT TRUE, created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP, updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
 CONSTRAINT fk_my_wine FOREIGN KEY (wine_id) REFERENCES wines(id), CONSTRAINT fk_my_vintage FOREIGN KEY (wine_vintage_id) REFERENCES wine_vintages(id)
);
CREATE TABLE IF NOT EXISTS business_days (
 id BIGINT AUTO_INCREMENT PRIMARY KEY, business_date DATE NOT NULL UNIQUE, note VARCHAR(500), created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP, updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE TABLE IF NOT EXISTS customers (
 id BIGINT AUTO_INCREMENT PRIMARY KEY, management_name VARCHAR(100), management_code VARCHAR(50), knowledge_level VARCHAR(30), interest_level VARCHAR(30), registered_guest_count SMALLINT,
 usual_price_min DECIMAL(12,0), usual_price_max DECIMAL(12,0), explicit_preferences TEXT, memo TEXT, is_deleted BOOLEAN NOT NULL DEFAULT FALSE,
 created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP, updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE TABLE IF NOT EXISTS service_tables (
 id BIGINT AUTO_INCREMENT PRIMARY KEY, business_day_id BIGINT NOT NULL, customer_id BIGINT, customer_name VARCHAR(100), table_label VARCHAR(50), visited_at TIMESTAMP NOT NULL,
 guest_count SMALLINT, companion_relation VARCHAR(50), visit_purpose VARCHAR(50), visit_type VARCHAR(30), weather VARCHAR(30), temperature DECIMAL(4,1), budget DECIMAL(12,0),
 ordered_wine_text VARCHAR(500), preferred_taste VARCHAR(500), preferred_wine_text VARCHAR(500), service_flow TEXT, memo TEXT, interest_level VARCHAR(30), knowledge_level VARCHAR(30), has_food BOOLEAN, reflection TEXT,
 status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE', closed_at TIMESTAMP NULL, created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP, updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
 CONSTRAINT fk_table_day FOREIGN KEY (business_day_id) REFERENCES business_days(id), CONSTRAINT fk_table_customer FOREIGN KEY (customer_id) REFERENCES customers(id), CONSTRAINT uq_table_day_label UNIQUE (business_day_id, table_label), INDEX idx_tables_day (business_day_id, visited_at)
);
CREATE TABLE IF NOT EXISTS wine_proposals (
 id BIGINT AUTO_INCREMENT PRIMARY KEY, service_table_id BIGINT NOT NULL, wine_id BIGINT NOT NULL, wine_vintage_id BIGINT, proposed_price DECIMAL(12,0) NOT NULL,
 proposed_at TIMESTAMP NOT NULL, proposal_order SMALLINT, trigger_type VARCHAR(30), order_timing VARCHAR(20), appeal_points TEXT, actual_talk TEXT,
 recommendation_used BOOLEAN NOT NULL DEFAULT FALSE, result_type VARCHAR(30) NOT NULL DEFAULT 'RESULT_PENDING', result_basis VARCHAR(20),
 created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP, updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
 CONSTRAINT fk_proposal_table FOREIGN KEY (service_table_id) REFERENCES service_tables(id), CONSTRAINT fk_proposal_wine FOREIGN KEY (wine_id) REFERENCES wines(id), INDEX idx_proposals_table (service_table_id, proposed_at)
);
CREATE TABLE IF NOT EXISTS proposal_tactics (id BIGINT AUTO_INCREMENT PRIMARY KEY, proposal_id BIGINT NOT NULL, tactic_code VARCHAR(30) NOT NULL, recommended BOOLEAN NOT NULL, used BOOLEAN NOT NULL, reason_text VARCHAR(1000), created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP, CONSTRAINT fk_tactic_proposal FOREIGN KEY (proposal_id) REFERENCES wine_proposals(id));
CREATE TABLE IF NOT EXISTS orders (id BIGINT AUTO_INCREMENT PRIMARY KEY, service_table_id BIGINT NOT NULL, proposal_id BIGINT, wine_id BIGINT NOT NULL, wine_vintage_id BIGINT, ordered_at TIMESTAMP NOT NULL, order_timing VARCHAR(20) NOT NULL DEFAULT 'FIRST', bottle_price DECIMAL(12,0) NOT NULL, quantity INT NOT NULL DEFAULT 1, discount_amount DECIMAL(12,0) NOT NULL DEFAULT 0, final_amount DECIMAL(12,0) NOT NULL, status VARCHAR(20) NOT NULL DEFAULT 'CONFIRMED', created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP, updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP, CONSTRAINT fk_order_table FOREIGN KEY (service_table_id) REFERENCES service_tables(id), CONSTRAINT fk_order_wine FOREIGN KEY (wine_id) REFERENCES wines(id), CONSTRAINT fk_order_proposal FOREIGN KEY (proposal_id) REFERENCES wine_proposals(id), INDEX idx_orders_table (service_table_id, ordered_at));
CREATE TABLE IF NOT EXISTS customer_reactions (id BIGINT AUTO_INCREMENT PRIMARY KEY, proposal_id BIGINT NOT NULL UNIQUE, reaction_type VARCHAR(30) NOT NULL, customer_statement TEXT, staff_note TEXT, created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP, updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP, CONSTRAINT fk_reaction_proposal FOREIGN KEY (proposal_id) REFERENCES wine_proposals(id));
CREATE TABLE IF NOT EXISTS app_users (id BIGINT AUTO_INCREMENT PRIMARY KEY, username VARCHAR(100) NOT NULL UNIQUE, password_hash VARCHAR(255) NOT NULL, role VARCHAR(30) NOT NULL DEFAULT 'OWNER', enabled BOOLEAN NOT NULL DEFAULT TRUE, created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP, updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP);
CREATE TABLE IF NOT EXISTS audit_logs (id BIGINT AUTO_INCREMENT PRIMARY KEY, actor_username VARCHAR(100), action_name VARCHAR(100) NOT NULL, entity_type VARCHAR(100) NOT NULL, entity_id VARCHAR(100), detail_text TEXT, created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP);
CREATE TABLE IF NOT EXISTS login_attempts (username VARCHAR(100) PRIMARY KEY, failures INT NOT NULL DEFAULT 0, locked_until TIMESTAMP NULL, updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP);
