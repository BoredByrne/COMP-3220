package com.jack.clinic.domain;

import java.time.LocalDateTime;

//AI USED
public record PatientAppointment(long appointmentId, LocalDateTime start, String doctorName,
                                 AppointmentStatus status, boolean upcoming) {

    public boolean isCancellable() {
        return status == AppointmentStatus.BOOKED && upcoming;
    }

    public String label() {
        if (status == AppointmentStatus.CANCELLED) {
            return "Cancelled";
        }
        return upcoming ? "Upcoming" : "Past";
    }

    @Override
    public String toString() {
        return start.toLocalDate() + " " + start.toLocalTime() + "    " + doctorName + "    " + label();
    }
}