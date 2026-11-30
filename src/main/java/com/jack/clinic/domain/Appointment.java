package com.jack.clinic.domain;

import java.time.LocalDateTime;
import java.util.Objects;


//AI USED
public record Appointment(Long id, long slotId, long patientId, AppointmentStatus status,
                          LocalDateTime bookedAt, LocalDateTime cancelledAt) {

    public Appointment {
        Objects.requireNonNull(status, "status");
        Objects.requireNonNull(bookedAt, "bookedAt");
        if ((status == AppointmentStatus.CANCELLED) != (cancelledAt != null)) {
            throw new IllegalArgumentException(
                    "Only a cancelled appointment has a cancellation time, and it must have one.");
        }
    }

    public static Appointment book(long slotId, long patientId, LocalDateTime now) {
        return new Appointment(null, slotId, patientId, AppointmentStatus.BOOKED, now, null);
    }

    public Appointment withId(long newId) {
        return new Appointment(newId, slotId, patientId, status, bookedAt, cancelledAt);
    }

    public Appointment cancel(LocalDateTime now) {
        if (status == AppointmentStatus.CANCELLED) {
            throw new ValidationException("This appointment is already cancelled.");
        }
        return new Appointment(id, slotId, patientId, AppointmentStatus.CANCELLED, bookedAt, now);
    }
}