package com.vintact.vintact.domain;

import java.time.LocalDate;

public class CalendarCell {
    private final LocalDate date;
    private final Long businessDayId;
    private final boolean registered;
    private final boolean wineRecorded;

    public CalendarCell(LocalDate date, Long businessDayId, boolean registered) {
        this(date, businessDayId, registered, false);
    }

    public CalendarCell(LocalDate date, Long businessDayId, boolean registered, boolean wineRecorded) {
        this.date = date;
        this.businessDayId = businessDayId;
        this.registered = registered;
        this.wineRecorded = wineRecorded;
    }

    public LocalDate getDate() { return date; }
    public Long getBusinessDayId() { return businessDayId; }
    public boolean isRegistered() { return registered; }
    public boolean isWineRecorded() { return wineRecorded; }
}
