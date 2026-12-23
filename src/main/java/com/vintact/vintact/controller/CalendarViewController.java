package com.vintact.vintact.controller;

import com.vintact.vintact.domain.BusinessDay;
import com.vintact.vintact.domain.CalendarCell;
import com.vintact.vintact.service.ServiceTableService;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

@Controller
@RequestMapping("/service-records")
public class CalendarViewController {
    private final ServiceTableService service;
    private final JdbcTemplate jdbc;

    public CalendarViewController(ServiceTableService service, JdbcTemplate jdbc) {
        this.service = service;
        this.jdbc = jdbc;
    }

    @GetMapping("/calendar-new")
    public String calendar(@RequestParam(required = false) Integer year,
                           @RequestParam(required = false) Integer month,
                           @RequestParam(required = false) String customer,
                           Model model) {
        YearMonth target = YearMonth.of(year == null ? LocalDate.now().getYear() : year, month == null ? LocalDate.now().getMonthValue() : month);
        List<BusinessDay> days = service.days();
        Map<LocalDate, BusinessDay> registered = days.stream().collect(Collectors.toMap(BusinessDay::getBusinessDate, d -> d, (a, b) -> a));
        Set<LocalDate> wineDates = jdbc.query("SELECT DISTINCT bd.business_date FROM orders o JOIN service_tables st ON st.id=o.service_table_id JOIN business_days bd ON bd.id=st.business_day_id WHERE o.status='CONFIRMED'", (rs, n) -> rs.getDate(1).toLocalDate()).stream().collect(Collectors.toSet());
        LocalDate first = target.atDay(1);
        int start = first.getDayOfWeek().getValue() % 7;
        int cells = ((start + target.lengthOfMonth() + 6) / 7) * 7;
        List<CalendarCell> calendarCells = IntStream.range(0, cells).mapToObj(i -> {
            LocalDate date = first.minusDays(start).plusDays(i);
            BusinessDay day = registered.get(date);
            return new CalendarCell(date, day == null ? null : day.getId(), day != null, wineDates.contains(date));
        }).toList();
        String keyword = customer == null ? "" : customer.trim();
        List<Map<String, Object>> customerRecords = keyword.isBlank() ? List.of() : jdbc.queryForList("SELECT st.id,bd.business_date,st.visited_at,st.table_label,COALESCE(st.customer_name,c.management_name) AS customer_name FROM service_tables st JOIN business_days bd ON bd.id=st.business_day_id LEFT JOIN customers c ON c.id=st.customer_id WHERE st.status<>'DELETED' AND COALESCE(st.customer_name,c.management_name) LIKE ? ORDER BY bd.business_date DESC,st.visited_at DESC", "%" + keyword + "%");
        if (!keyword.isBlank()) {
            List<Map<String, Object>> matches = jdbc.queryForList("SELECT bd.id AS business_day_id,bd.business_date,st.table_label FROM service_tables st JOIN business_days bd ON bd.id=st.business_day_id LEFT JOIN customers c ON c.id=st.customer_id WHERE st.status<>'DELETED' AND COALESCE(st.customer_name,c.management_name) LIKE ? ORDER BY bd.business_date DESC,st.table_label", "%" + keyword + "%");
            Map<Object, Map<String, Object>> grouped = new java.util.LinkedHashMap<>();
            for (Map<String, Object> match : matches) {
                Object dayId = match.get("business_day_id");
                Map<String, Object> row = grouped.computeIfAbsent(dayId, ignored -> {
                    Map<String, Object> created = new java.util.LinkedHashMap<>();
                    created.put("business_day_id", dayId);
                    created.put("business_date", match.get("business_date"));
                    created.put("table_label", new StringBuilder());
                    return created;
                });
                StringBuilder labels = (StringBuilder) row.get("table_label");
                if (labels.length() > 0) labels.append(", ");
                labels.append(match.get("table_label"));
            }
            customerRecords = new java.util.ArrayList<>(grouped.values());
            customerRecords.forEach(row -> row.put("table_label", row.get("table_label").toString()));
        }
        model.addAttribute("calendarCells", calendarCells);
        model.addAttribute("calendarMonth", target);
        model.addAttribute("previousMonth", target.minusMonths(1));
        model.addAttribute("nextMonth", target.plusMonths(1));
        model.addAttribute("today", LocalDate.now());
        model.addAttribute("customer", customer);
        model.addAttribute("customerRecords", customerRecords);
        return "service/calendar-new";
    }
}
