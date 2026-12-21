package com.vintact.vintact.controller;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.math.BigDecimal;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/service-records")
public class TableRecordController {
    private final JdbcTemplate jdbc;

    public TableRecordController(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @GetMapping("/record")
    public String form(Model model) {
        model.addAttribute("wines", wines());
        model.addAttribute("today", LocalDate.now());
        return "service/record-form";
    }

    @PostMapping("/record")
    public String save(@RequestParam LocalDate businessDate,
                       @RequestParam String tableLabel,
                       @RequestParam(defaultValue = "unknown") String budgetStatus,
                       @RequestParam(required = false) BigDecimal budget,
                       @RequestParam(required = false) String customerName,
                       @RequestParam(required = false) Integer guestCount,
                       @RequestParam(required = false) String visitPurpose,
                       @RequestParam(required = false) String preferredTaste,
                       @RequestParam(required = false) String serviceFlow,
                       @RequestParam(required = false) String memo,
                       @RequestParam(required = false) List<String> proposalWineId,
                       @RequestParam(required = false) List<String> proposalPrice,
                       @RequestParam(required = false) List<String> proposalStatus,
                       @RequestParam(required = false) List<String> proposalTalk,
                       @RequestParam(required = false) List<String> proposalReaction,
                       @RequestParam(required = false) List<String> proposalActualPrice,
                       @RequestParam(required = false) List<String> proposalQuantity,
                       @RequestParam(required = false) List<String> proposalOrderTiming,
                       @RequestParam(required = false) List<String> directWineId,
                       @RequestParam(required = false) List<String> directActualPrice,
                       @RequestParam(required = false) List<String> directQuantity,
                       @RequestParam(required = false) List<String> directOrderTiming) {
        Long businessDayId = findOrCreateBusinessDay(businessDate);
        BigDecimal savedBudget = "known".equals(budgetStatus) ? (budget == null ? BigDecimal.ZERO : budget) : null;
        Long tableId = insertTable(businessDayId, tableLabel, savedBudget, customerName, guestCount,
                visitPurpose, preferredTaste, serviceFlow, memo);

        int proposalCount = maxSize(proposalWineId, proposalPrice, proposalStatus, proposalTalk, proposalReaction,
                proposalActualPrice, proposalQuantity, proposalOrderTiming);
        for (int i = 0; i < proposalCount; i++) {
            Long wineId = longValue(value(proposalWineId, i));
            if (wineId == null) continue;
            BigDecimal proposed = decimal(value(proposalPrice, i));
            if (proposed == null) proposed = referencePrice(wineId);
            if (proposed == null) proposed = BigDecimal.ZERO;
            String status = value(proposalStatus, i);
            if (status == null || status.isBlank()) status = "DECLINED";
            String talk = value(proposalTalk, i);
            String reaction = value(proposalReaction, i);
            Long proposalId = insertProposal(tableId, wineId, proposed, status, talk, reaction);
            if ("PURCHASED".equals(status)) {
                insertOrder(tableId, proposalId, wineId, decimal(value(proposalActualPrice, i), proposed),
                        integerValue(value(proposalQuantity, i)), timing(value(proposalOrderTiming, i)));
            }
        }

        int directCount = maxSize(directWineId, directActualPrice, directQuantity, directOrderTiming);
        for (int i = 0; i < directCount; i++) {
            Long wineId = longValue(value(directWineId, i));
            if (wineId == null) continue;
            BigDecimal price = decimal(value(directActualPrice, i));
            if (price == null) price = referencePrice(wineId);
            if (price != null) {
                insertOrder(tableId, null, wineId, price, integerValue(value(directQuantity, i)),
                        timing(value(directOrderTiming, i)));
            }
        }
        return "redirect:/service-records/" + tableId + "/record-view";
    }

    @GetMapping("/{tableId}/record-view")
    public String detail(@PathVariable Long tableId, @RequestParam(required = false) LocalDate from, @RequestParam(required = false) LocalDate to, Model model) {
        List<Map<String, Object>> tables = jdbc.queryForList("SELECT st.*, bd.business_date FROM service_tables st JOIN business_days bd ON bd.id=st.business_day_id WHERE st.id=?", tableId);
        if (tables.isEmpty()) return "redirect:/service-records/record";
        model.addAttribute("table", tables.get(0));
        model.addAttribute("proposals", jdbc.queryForList("SELECT p.*, w.name AS wine_name FROM wine_proposals p JOIN wines w ON w.id=p.wine_id WHERE p.service_table_id=? ORDER BY p.proposed_at,p.id", tableId));
        model.addAttribute("orders", jdbc.queryForList("SELECT o.*, w.name AS wine_name FROM orders o JOIN wines w ON w.id=o.wine_id WHERE o.service_table_id=? ORDER BY o.ordered_at,o.id", tableId));
        model.addAttribute("sales", jdbc.queryForObject("SELECT COALESCE(SUM(bottle_price * quantity),0) FROM orders WHERE service_table_id=?", BigDecimal.class, tableId));
        model.addAttribute("analysisStart", from);
        model.addAttribute("analysisEnd", to);
        return "service/record-detail";
    }

    private List<Map<String, Object>> wines() {
        return jdbc.queryForList("SELECT id,name,producer,reference_price FROM wines WHERE is_deleted=FALSE ORDER BY name");
    }

    private Long findOrCreateBusinessDay(LocalDate date) {
        List<Long> ids = jdbc.query("SELECT id FROM business_days WHERE business_date=?", (rs, n) -> rs.getLong(1), date);
        if (!ids.isEmpty()) return ids.get(0);
        KeyHolder keys = new GeneratedKeyHolder();
        jdbc.update(connection -> {
            PreparedStatement ps = connection.prepareStatement("INSERT INTO business_days(business_date) VALUES(?)", Statement.RETURN_GENERATED_KEYS);
            ps.setObject(1, date);
            return ps;
        }, keys);
        return keys.getKey().longValue();
    }

    private Long insertTable(Long dayId, String label, BigDecimal budget, String customerName, Integer guests,
                             String purpose, String taste, String flow, String memo) {
        KeyHolder keys = new GeneratedKeyHolder();
        jdbc.update(connection -> {
            PreparedStatement ps = connection.prepareStatement("INSERT INTO service_tables(business_day_id,table_label,visited_at,customer_name,guest_count,visit_purpose,budget,preferred_taste,reflection,service_flow,memo) VALUES(?,?,?,?,?,?,?,?,?,?,?)", Statement.RETURN_GENERATED_KEYS);
            ps.setLong(1, dayId); ps.setString(2, label); ps.setObject(3, LocalDateTime.now()); ps.setString(4, customerName);
            if (guests == null) ps.setObject(5, null); else ps.setInt(5, guests);
            ps.setString(6, purpose); ps.setBigDecimal(7, budget); ps.setString(8, taste); ps.setString(9, memo); ps.setString(10, flow); ps.setString(11, memo);
            return ps;
        }, keys);
        return keys.getKey().longValue();
    }

    private Long insertProposal(Long tableId, Long wineId, BigDecimal price, String status, String talk, String reaction) {
        KeyHolder keys = new GeneratedKeyHolder();
        jdbc.update(connection -> {
            PreparedStatement ps = connection.prepareStatement("INSERT INTO wine_proposals(service_table_id,wine_id,proposed_price,proposed_at,actual_talk,appeal_points,result_type,result_basis) VALUES(?,?,?,?,?,?,?,?)", Statement.RETURN_GENERATED_KEYS);
            ps.setLong(1, tableId); ps.setLong(2, wineId); ps.setBigDecimal(3, price); ps.setObject(4, LocalDateTime.now()); ps.setString(5, talk); ps.setString(6, reaction); ps.setString(7, status); ps.setString(8, reaction);
            return ps;
        }, keys);
        return keys.getKey().longValue();
    }

    private void insertOrder(Long tableId, Long proposalId, Long wineId, BigDecimal price, int quantity, String timing) {
        int count = Math.max(1, quantity);
        jdbc.update("INSERT INTO orders(service_table_id,proposal_id,wine_id,ordered_at,order_timing,bottle_price,quantity,discount_amount,final_amount) VALUES(?,?,?,?,?,?,?,0,?)",
                tableId, proposalId, wineId, LocalDateTime.now(), timing, price, count, price.multiply(BigDecimal.valueOf(count)));
    }

    private BigDecimal referencePrice(Long wineId) {
        return jdbc.queryForObject("SELECT reference_price FROM wines WHERE id=?", BigDecimal.class, wineId);
    }

    private static String value(List<String> values, int index) { return values != null && index < values.size() ? values.get(index) : null; }
    private static int maxSize(List<String>... lists) { int max = 0; for (List<String> list : lists) max = Math.max(max, list == null ? 0 : list.size()); return max; }
    private static Long longValue(String value) { try { return value == null || value.isBlank() ? null : Long.valueOf(value); } catch (NumberFormatException e) { return null; } }
    private static BigDecimal decimal(String value) { return decimal(value, null); }
    private static BigDecimal decimal(String value, BigDecimal fallback) { try { return value == null || value.isBlank() ? fallback : new BigDecimal(value); } catch (NumberFormatException e) { return fallback; } }
    private static int integerValue(String value) { try { return value == null || value.isBlank() ? 1 : Math.max(1, Integer.parseInt(value)); } catch (NumberFormatException e) { return 1; } }
    private static String timing(String value) { return "ADDITIONAL".equals(value) ? "ADDITIONAL" : "FIRST"; }
}
