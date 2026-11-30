package com.jack.clinic.domain;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Objects;


//AI USED
public record TimeSlot(Long id, long doctorId, LocalDate date, LocalTime startTime, boolean blocked) {

    public TimeSlot {
        Objects.requireNonNull(date, "date");
        Objects.requireNonNull(startTime, "startTime");
        if (!ClinicCalendar.isWorkingDay(date)) {
            throw new ValidationException("The clinic is closed on " + date.getDayOfWeek() + ".");
        }
        if (!ClinicCalendar.isValidSlotStart(startTime)) {
            throw new ValidationException(
                    "A slot must start between 08:00 and 15:30, on the hour or half hour.");
        }
    }

    public static TimeSlot newSlot(long doctorId, LocalDate date, LocalTime startTime) {
        return new TimeSlot(null, doctorId, date, startTime, false);
    }

    public TimeSlot withId(long newId) {
        return new TimeSlot(newId, doctorId, date, startTime, blocked);
    }

    public TimeSlot block() {
        return new TimeSlot(id, doctorId, date, startTime, true);
    }

    public TimeSlot unblock() {
        return new TimeSlot(id, doctorId, date, startTime, false);
    }

    public LocalTime endTime() {
        return startTime.plus(ClinicCalendar.SLOT_LENGTH);
    }

    public LocalDateTime start() {
        return LocalDateTime.of(date, startTime);
    }

    public boolean isBookableAt(LocalDateTime now) {
        return !blocked && start().isAfter(now);
    }

    public String describe() {
        return startTime + " - " + endTime() + (blocked ? "  (blocked)" : "");
    }
}