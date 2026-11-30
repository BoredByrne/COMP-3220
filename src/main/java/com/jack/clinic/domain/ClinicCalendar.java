package com.jack.clinic.domain;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;

//AI USED
public final class ClinicCalendar {

    public static final LocalTime OPENING = LocalTime.of(8, 0);
    public static final LocalTime CLOSING = LocalTime.of(16, 0);
    public static final Duration SLOT_LENGTH = Duration.ofMinutes(30);
    public static final LocalTime LAST_SLOT_START = CLOSING.minus(SLOT_LENGTH);

    private ClinicCalendar() {
    }

    public static boolean isWorkingDay(LocalDate date) {
        DayOfWeek day = date.getDayOfWeek();
        return day != DayOfWeek.SATURDAY && day != DayOfWeek.SUNDAY;
    }

    public static boolean isValidSlotStart(LocalTime start) {
        boolean withinHours = !start.isBefore(OPENING) && !start.isAfter(LAST_SLOT_START);
        boolean onHalfHour = (start.getMinute() == 0 || start.getMinute() == 30)
                && start.getSecond() == 0 && start.getNano() == 0;
        return withinHours && onHalfHour;
    }
}