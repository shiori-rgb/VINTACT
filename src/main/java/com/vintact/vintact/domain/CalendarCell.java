package com.vintact.vintact.domain;

import java.time.LocalDate;

public class CalendarCell {
    private final LocalDate date;
    private final Long businessDayId;
    private final boolean registered;

    public CalendarCell(LocalDate date, Long businessDayId, boolean registered) {
        this.date = date;
        this.businessDayId = businessDayId;
        this.registered = registered;
    }

    public LocalDate getDate() { return date; }
    public Long getBusinessDayId() { return businessDayId; }
    public boolean isRegistered() { return registered; }
}
