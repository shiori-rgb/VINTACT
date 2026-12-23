package com.vintact.vintact.controller;

import com.vintact.vintact.service.AuditLogService;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
@RequestMapping("/users")
@PreAuthorize("hasRole('OWNER')")
public class UserAdminController {
    private final JdbcTemplate jdbc;
    private final PasswordEncoder encoder;
    private final AuditLogService audit;

    public UserAdminController(JdbcTemplate jdbc, PasswordEncoder encoder, AuditLogService audit) {
        this.jdbc = jdbc; this.encoder = encoder; this.audit = audit;
    }

    @GetMapping
    public String list(Model model) {
        model.addAttribute("users", jdbc.queryForList("SELECT id,username,role,enabled,created_at,updated_at FROM app_users ORDER BY username"));
        return "users/list";
    }

    @GetMapping("/new")
    public String form() { return "users/form"; }

    @PostMapping
    public String save(@RequestParam String username, @RequestParam String password, @RequestParam(defaultValue = "STAFF") String role) {
        String normalizedRole = role.toUpperCase();
        if (!java.util.Set.of("OWNER", "MANAGER", "STAFF").contains(normalizedRole) || username.isBlank() || password.length() < 12) {
            return "redirect:/users/new?error=invalid";
        }
        Integer count = jdbc.queryForObject("SELECT COUNT(*) FROM app_users WHERE username=?", Integer.class, username.trim());
        if (count != null && count > 0) return "redirect:/users/new?error=exists";
        jdbc.update("INSERT INTO app_users(username,password_hash,role,enabled) VALUES(?,?,?,TRUE)", username.trim(), encoder.encode(password), normalizedRole);
        audit.record("CREATE", "APP_USER", username.trim(), "role=" + normalizedRole);
        return "redirect:/users?created=1";
    }

    @PostMapping("/{id}/disable")
    public String disable(@PathVariable Long id) {
        jdbc.update("UPDATE app_users SET enabled=FALSE,updated_at=CURRENT_TIMESTAMP WHERE id=?", id);
        audit.record("DISABLE", "APP_USER", id, "enabled=false");
        return "redirect:/users";
    }
}
