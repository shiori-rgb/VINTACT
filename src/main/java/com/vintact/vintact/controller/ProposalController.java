package com.vintact.vintact.controller;

import com.vintact.vintact.service.AuditLogService;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.access.prepost.PreAuthorize;
import java.util.Map;

@Controller
@RequestMapping("/service-records/{tableId}/proposals")
public class ProposalController {
    private final JdbcTemplate jdbc;
    private final AuditLogService audit;
    public ProposalController(JdbcTemplate jdbc, AuditLogService audit) { this.jdbc = jdbc; this.audit = audit; }

    @GetMapping("/new")
    public String form(@PathVariable Long tableId, Model model) {
        if (!activeTableExists(tableId)) return "redirect:/service-records/" + tableId + "/record-view?closed";
        model.addAttribute("tableId", tableId);
        model.addAttribute("myWines", jdbc.queryForList("SELECT mw.id,w.name,mw.wine_id AS wineId,mw.bottle_price AS bottlePrice FROM my_wines mw JOIN wines w ON w.id=mw.wine_id WHERE mw.is_active=TRUE AND w.is_deleted=FALSE ORDER BY w.name"));
        return "service/proposal-form";
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('OWNER','MANAGER','STAFF')")
    @Transactional(rollbackFor = Exception.class)
    public String save(@PathVariable Long tableId, @RequestParam Long myWineId, @RequestParam(required=false) String appealPoints, @RequestParam(required=false) String actualTalk) {
        if (!activeTableExists(tableId)) return "redirect:/service-records/" + tableId + "/record-view?closed";
        Map<String,Object> wine = jdbc.queryForMap("SELECT mw.wine_id,mw.bottle_price FROM my_wines mw JOIN wines w ON w.id=mw.wine_id WHERE mw.id=? AND mw.is_active=TRUE AND w.is_deleted=FALSE", myWineId);
        jdbc.update("INSERT INTO wine_proposals(service_table_id,wine_id,proposed_price,proposed_at,appeal_points,actual_talk) VALUES(?,?,?,CURRENT_TIMESTAMP,?,?)", tableId, wine.get("wine_id"), wine.get("bottle_price"), appealPoints, actualTalk);
        audit.record("CREATE", "PROPOSAL", tableId, "wine_id=" + wine.get("wine_id"));
        return "redirect:/service-records/" + tableId + "?saved=proposal";
    }

    private boolean activeTableExists(Long tableId) {
        Integer count = jdbc.queryForObject("SELECT COUNT(*) FROM service_tables WHERE id=? AND status='ACTIVE'", Integer.class, tableId);
        return count != null && count > 0;
    }
}
