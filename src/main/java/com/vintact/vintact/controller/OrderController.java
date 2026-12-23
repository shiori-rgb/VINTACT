package com.vintact.vintact.controller;

import com.vintact.vintact.service.AuditLogService;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.access.prepost.PreAuthorize;
import java.util.Map;
import org.springframework.dao.EmptyResultDataAccessException;

@Controller
@RequestMapping("/service-records/{tableId}/orders")
public class OrderController {
    private final JdbcTemplate jdbc;
    private final AuditLogService audit;
    public OrderController(JdbcTemplate jdbc, AuditLogService audit) { this.jdbc = jdbc; this.audit = audit; }

    @GetMapping("/new")
    public String form(@PathVariable Long tableId, Model model) {
        if (!activeTableExists(tableId)) return "redirect:/service-records/" + tableId + "/record-view?closed";
        model.addAttribute("tableId", tableId);
        model.addAttribute("myWines", jdbc.queryForList("SELECT mw.id, mw.wine_id AS wineId, w.name, mw.bottle_price AS bottlePrice FROM my_wines mw JOIN wines w ON w.id=mw.wine_id WHERE mw.is_active=TRUE AND w.is_deleted=FALSE ORDER BY w.name"));
        return "service/order-form";
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('OWNER','MANAGER','STAFF')")
    @Transactional(rollbackFor = Exception.class)
    public String save(@PathVariable Long tableId, @RequestParam Long myWineId, @RequestParam(defaultValue="0") Long discountAmount) {
        if (!activeTableExists(tableId)) return "redirect:/service-records/" + tableId + "/record-view?closed";
        Map<String,Object> wine;
        try {
            wine = jdbc.queryForMap("SELECT mw.wine_id,mw.bottle_price FROM my_wines mw JOIN wines w ON w.id=mw.wine_id WHERE mw.id=? AND mw.is_active=TRUE AND w.is_deleted=FALSE", myWineId);
        } catch (EmptyResultDataAccessException e) {
            return "redirect:/service-records/" + tableId + "/record-view?error=invalidWine";
        }
        long bottlePrice = ((Number) wine.get("bottle_price")).longValue();
        long discount = Math.max(0, Math.min(discountAmount, bottlePrice));
        long finalAmount = bottlePrice - discount;
        jdbc.update("INSERT INTO orders(service_table_id,wine_id,ordered_at,bottle_price,discount_amount,final_amount) VALUES(?,?,CURRENT_TIMESTAMP,?,?,?)", tableId, wine.get("wine_id"), bottlePrice, discount, finalAmount);
        audit.record("CREATE", "ORDER", tableId, "final_amount=" + finalAmount);
        return "redirect:/service-records/" + tableId + "?saved=order";
    }

    private boolean activeTableExists(Long tableId) {
        Integer count = jdbc.queryForObject("SELECT COUNT(*) FROM service_tables WHERE id=? AND status='ACTIVE'", Integer.class, tableId);
        return count != null && count > 0;
    }
}
