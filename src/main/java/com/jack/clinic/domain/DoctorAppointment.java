package com.jack.clinic.domain;

import java.time.LocalDateTime;
import java.time.format.TextStyle;
import java.util.Locale;

public record DoctorAppointment(long appointmentId, LocalDateTime start, String patientName,
                                boolean upcoming) {

    @Override
    public String toString() {
        String day = start.getDayOfWeek().getDisplayName(TextStyle.SHORT, Locale.ENGLISH);
        return day + " " + start.toLocalDate() + " " + start.toLocalTime() + "    " + patientName
                + (upcoming ? "" : "    (past)");
    }
}