CREATE TABLE IF NOT EXISTS audit_logs (
 id BIGINT AUTO_INCREMENT PRIMARY KEY,
 actor_username VARCHAR(100), action_name VARCHAR(100) NOT NULL, entity_type VARCHAR(100) NOT NULL,
 entity_id VARCHAR(100), detail_text TEXT, created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
 INDEX idx_audit_created (created_at), INDEX idx_audit_entity (entity_type, entity_id)
);

CREATE TABLE IF NOT EXISTS login_attempts (
 username VARCHAR(100) PRIMARY KEY, failures INT NOT NULL DEFAULT 0,
 locked_until TIMESTAMP NULL, updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);
