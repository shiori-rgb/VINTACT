package com.vintact.vintact.service;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

@Service
public class AuditLogService {
    private final JdbcTemplate jdbc;

    public AuditLogService(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    public void record(String action, String entityType, Object entityId, String detail) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String actor = auth == null || !auth.isAuthenticated() ? "anonymous" : auth.getName();
        jdbc.update("INSERT INTO audit_logs(actor_username,action_name,entity_type,entity_id,detail_text) VALUES(?,?,?,?,?)",
                actor, action, entityType, entityId == null ? null : entityId.toString(), detail);
    }
}
