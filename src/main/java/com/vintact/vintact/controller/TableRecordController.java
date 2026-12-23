package com.vintact.vintact.controller;

import com.vintact.vintact.service.AuditLogService;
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
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/service-records")
public class TableRecordController {
    private final JdbcTemplate jdbc;
    private final AuditLogService audit;

    public TableRecordController(JdbcTemplate jdbc, AuditLogService audit) {
        this.jdbc = jdbc; this.audit = audit;
    }

    @GetMapping("/record")
    public String form(Model model) {
        List<Map<String, Object>> allWines = wines();
        model.addAttribute("wines", allWines);
        model.addAttribute("frequentWines", allWines.stream().sorted((left, right) -> Long.compare(numberValue(right.get("order_count")), numberValue(left.get("order_count")))).limit(5).toList());
        model.addAttribute("today", currentBusinessDate());
        return "service/record-form-new";
    }

    @PostMapping("/record")
    @PreAuthorize("hasAnyRole('OWNER','MANAGER','STAFF')")
    @Transactional(rollbackFor = Exception.class)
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
                       @RequestParam(required = false) List<String> directOrderTiming,
                       RedirectAttributes redirectAttributes) {
        String wineValidationError = validateWineInputs(proposalWineId, proposalPrice, proposalActualPrice, proposalQuantity,
                directWineId, directActualPrice, directQuantity);
        if (wineValidationError != null) {
            redirectAttributes.addFlashAttribute("error", wineValidationError);
            return "redirect:/service-records/record";
        }
        String validationError = validate(tableLabel, budgetStatus, budget, guestCount, proposalWineId, proposalPrice,
                proposalStatus, proposalActualPrice, proposalQuantity, directWineId, directActualPrice, directQuantity);
        if (validationError != null) {
            redirectAttributes.addFlashAttribute("error", validationError);
            return "redirect:/service-records/record";
        }
        tableLabel = tableLabel.trim();
        Long businessDayId = findOrCreateBusinessDay(businessDate);
        if (jdbc.queryForObject("SELECT COUNT(*) FROM service_tables WHERE business_day_id=? AND table_label=? AND status='ACTIVE'", Integer.class, businessDayId, tableLabel.trim()) > 0) {
            redirectAttributes.addFlashAttribute("error", "同じ営業日の卓番号・名称がすでに登録されています。");
            return "redirect:/service-records/record";
        }
        BigDecimal savedBudget = "known".equals(budgetStatus) ? (budget == null ? BigDecimal.ZERO : budget) : null;
        if (guestCount == null && customerName != null && !customerName.isBlank()) {
            List<Integer> registeredCounts = jdbc.query("SELECT registered_guest_count FROM customers WHERE management_name=? AND is_deleted=FALSE AND registered_guest_count IS NOT NULL LIMIT 1", (rs, n) -> rs.getInt(1), customerName.trim());
            if (!registeredCounts.isEmpty()) guestCount = registeredCounts.get(0);
        }
        Long tableId = insertTable(businessDayId, tableLabel, savedBudget, customerName, guestCount,
                visitPurpose, preferredTaste, serviceFlow, memo);
        audit.record("CREATE", "SERVICE_TABLE", tableId, "business_date=" + businessDate + ",table=" + tableLabel);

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
        return "redirect:/service-records/calendar-new";
    }

    @GetMapping("/{tableId}/record-view")
    public String detail(@PathVariable Long tableId, @RequestParam(required = false) LocalDate from, @RequestParam(required = false) LocalDate to, Model model) {
        List<Map<String, Object>> tables = jdbc.queryForList("SELECT st.*, bd.business_date FROM service_tables st JOIN business_days bd ON bd.id=st.business_day_id WHERE st.id=? AND st.status<>'DELETED'", tableId);
        if (tables.isEmpty()) return "redirect:/service-records/record";
        model.addAttribute("table", tables.get(0));
        model.addAttribute("proposals", jdbc.queryForList("SELECT p.*, w.name AS wine_name FROM wine_proposals p JOIN wines w ON w.id=p.wine_id WHERE p.service_table_id=? ORDER BY p.proposed_at,p.id", tableId));
        model.addAttribute("orders", jdbc.queryForList("SELECT o.*, w.name AS wine_name FROM orders o JOIN wines w ON w.id=o.wine_id WHERE o.service_table_id=? ORDER BY o.ordered_at,o.id", tableId));
        model.addAttribute("sales", jdbc.queryForObject("SELECT COALESCE(SUM(final_amount),0) FROM orders WHERE service_table_id=?", BigDecimal.class, tableId));
        model.addAttribute("analysisStart", from);
        model.addAttribute("analysisEnd", to);
        return "service/record-detail";
    }

    @PostMapping("/{tableId}/close")
    @PreAuthorize("hasAnyRole('OWNER','MANAGER')")
    public String close(@PathVariable Long tableId, RedirectAttributes redirectAttributes) {
        int updated = jdbc.update("UPDATE service_tables SET status='CLOSED', closed_at=CURRENT_TIMESTAMP, updated_at=CURRENT_TIMESTAMP WHERE id=? AND status='ACTIVE'", tableId);
        if (updated == 1) audit.record("CLOSE", "SERVICE_TABLE", tableId, "status=CLOSED");
        redirectAttributes.addFlashAttribute("notice", updated == 1 ? "卓を閉じ、履歴として保存しました。" : "この卓はすでに閉じられているか、存在しません。");
        return "redirect:/service-records/" + tableId + "/record-view";
    }

    @PostMapping("/{tableId}/reopen")
    @PreAuthorize("hasAnyRole('OWNER','MANAGER')")
    public String reopen(@PathVariable Long tableId, RedirectAttributes redirectAttributes) {
        int updated = jdbc.update("UPDATE service_tables SET status='ACTIVE', closed_at=NULL, updated_at=CURRENT_TIMESTAMP WHERE id=? AND status='CLOSED'", tableId);
        if (updated == 1) audit.record("REOPEN", "SERVICE_TABLE", tableId, "status=ACTIVE");
        redirectAttributes.addFlashAttribute("notice", updated == 1 ? "卓を再開しました。" : "再開できる閉鎖済み卓がありません。");
        return "redirect:/service-records/" + tableId + "/record-view";
    }

    @PostMapping("/{tableId}/delete")
    @PreAuthorize("hasAnyRole('OWNER','MANAGER')")
    public String delete(@PathVariable Long tableId, RedirectAttributes redirectAttributes) {
        int updated = jdbc.update("UPDATE service_tables SET status='DELETED', updated_at=CURRENT_TIMESTAMP WHERE id=? AND status='ACTIVE'", tableId);
        if (updated == 1) audit.record("DELETE", "SERVICE_TABLE", tableId, "status=DELETED");
        redirectAttributes.addFlashAttribute("notice", updated == 1 ? "記録を削除しました。データは履歴として保持されています。" : "記録はすでに削除されています。");
        return "redirect:/sales-analysis";
    }

    private List<Map<String, Object>> wines() {
        return jdbc.queryForList("SELECT id,name,producer,reference_price,COALESCE((SELECT SUM(o.quantity) FROM orders o WHERE o.wine_id=wines.id),0) AS order_count FROM wines WHERE is_deleted=FALSE ORDER BY name");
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
        return ((Number) keys.getKeyList().get(0).get("id")).longValue();
    }

    private LocalDate currentBusinessDate() {
        LocalDate today = LocalDate.now();
        return LocalTime.now().isBefore(LocalTime.of(7, 0)) ? today.minusDays(1) : today;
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
        return ((Number) keys.getKeyList().get(0).get("id")).longValue();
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
    private static long numberValue(Object value) { return value instanceof Number ? ((Number) value).longValue() : 0L; }

    private String validateWineInputs(List<String> proposalWineId, List<String> proposalPrice,
                                      List<String> proposalActualPrice, List<String> proposalQuantity,
                                      List<String> directWineId, List<String> directActualPrice,
                                      List<String> directQuantity) {
        int proposalCount = maxSize(proposalWineId, proposalPrice, proposalActualPrice, proposalQuantity);
        for (int i = 0; i < proposalCount; i++) {
            String wineIdText = value(proposalWineId, i);
            String priceText = value(proposalPrice, i);
            String actualPriceText = value(proposalActualPrice, i);
            String quantityText = value(proposalQuantity, i);
            if (!hasInput(wineIdText, priceText, actualPriceText, quantityText)) continue;
            Long wineId = longValue(wineIdText);
            if (wineId == null || !activeWineExists(wineId)) return "提案するワインが存在しないか、無効になっています。";
            if (invalidPrice(priceText) || invalidPrice(actualPriceText)) return "ワイン価格は0円以上の数値で入力してください。";
            if (invalidQuantity(quantityText)) return "数量は1以上の整数で入力してください。";
        }

        int directCount = maxSize(directWineId, directActualPrice, directQuantity);
        for (int i = 0; i < directCount; i++) {
            String wineIdText = value(directWineId, i);
            String priceText = value(directActualPrice, i);
            String quantityText = value(directQuantity, i);
            if (!hasInput(wineIdText, priceText, quantityText)) continue;
            Long wineId = longValue(wineIdText);
            if (wineId == null || !activeWineExists(wineId)) return "注文するワインが存在しないか、無効になっています。";
            if (invalidPrice(priceText)) return "ワイン価格は0円以上の数値で入力してください。";
            if (invalidQuantity(quantityText)) return "数量は1以上の整数で入力してください。";
        }
        return null;
    }

    private boolean activeWineExists(Long wineId) {
        Integer count = jdbc.queryForObject("SELECT COUNT(*) FROM wines WHERE id=? AND is_deleted=FALSE", Integer.class, wineId);
        return count != null && count > 0;
    }

    private static boolean invalidPrice(String value) {
        if (value == null || value.isBlank()) return false;
        try { return new BigDecimal(value).compareTo(BigDecimal.ZERO) < 0; }
        catch (NumberFormatException e) { return true; }
    }

    private static boolean invalidQuantity(String value) {
        if (value == null || value.isBlank()) return false;
        try { return Integer.parseInt(value) < 1; }
        catch (NumberFormatException e) { return true; }
    }

    private static boolean hasInput(String wineId, String... values) {
        if (wineId != null && !wineId.isBlank()) return true;
        for (String value : values) if (value != null && !value.isBlank() && !"1".equals(value)) return true;
        return false;
    }

    private String validate(String tableLabel, String budgetStatus, BigDecimal budget, Integer guests,
                            List<String> proposalWineId, List<String> proposalPrice, List<String> proposalStatus,
                            List<String> proposalActualPrice, List<String> proposalQuantity,
                            List<String> directWineId, List<String> directActualPrice, List<String> directQuantity) {
        if (tableLabel == null || tableLabel.isBlank()) return "卓番号・名称を入力してください。";
        if (guests != null && guests < 1) return "人数は1以上で入力してください。";
        if (!"unknown".equals(budgetStatus) && !"known".equals(budgetStatus)) return "予算の設定を選択してください。";
        if ("known".equals(budgetStatus) && (budget == null || budget.compareTo(BigDecimal.ZERO) < 0)) return "予算は0円以上で入力してください。";
        int proposalCount = maxSize(proposalWineId, proposalPrice, proposalStatus, proposalActualPrice, proposalQuantity);
        for (int i = 0; i < proposalCount; i++) {
            if (!touched(value(proposalWineId, i), value(proposalPrice, i), value(proposalActualPrice, i), value(proposalQuantity, i))) continue;
            if (longValue(value(proposalWineId, i)) == null) return "提案したワインを選択してください。";
            BigDecimal proposed = decimal(value(proposalPrice, i));
            if (proposed == null || proposed.compareTo(BigDecimal.ZERO) < 0) return "提案時の価格は0円以上で入力してください。";
            String status = value(proposalStatus, i);
            if (!"PURCHASED".equals(status) && !"DECLINED".equals(status)) return "提案結果を選択してください。";
            if ("PURCHASED".equals(status)) {
                BigDecimal actual = decimal(value(proposalActualPrice, i), proposed);
                if (actual == null || actual.compareTo(BigDecimal.ZERO) < 0) return "購入したワインの実売価格を入力してください。";
                if (integerValue(value(proposalQuantity, i)) < 1) return "購入本数は1本以上で入力してください。";
            }
        }
        int directCount = maxSize(directWineId, directActualPrice, directQuantity);
        for (int i = 0; i < directCount; i++) {
            if (!touched(value(directWineId, i), value(directActualPrice, i), value(directQuantity, i))) continue;
            if (longValue(value(directWineId, i)) == null) return "注文するワインを選択してください。";
            BigDecimal actual = decimal(value(directActualPrice, i));
            if (actual == null || actual.compareTo(BigDecimal.ZERO) < 0) return "注文の実売価格を入力してください。";
            if (integerValue(value(directQuantity, i)) < 1) return "注文本数は1本以上で入力してください。";
        }
        return null;
    }

    private static boolean touched(String... values) { for (String value : values) if (value != null && !value.isBlank() && !"1".equals(value)) return true; return false; }
}
