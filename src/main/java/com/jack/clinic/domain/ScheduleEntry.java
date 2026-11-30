package com.jack.clinic.domain;

public record ScheduleEntry(TimeSlot slot, Long appointmentId, String patientName) {

    public static ScheduleEntry free(TimeSlot slot) {
        return new ScheduleEntry(slot, null, null);
    }

    public boolean isBooked() {
        return appointmentId != null;
    }

    @Override
    public String toString() {
        return slot.describe() + (isBooked() ? "    booked: " + patientName : "    free");
    }
}