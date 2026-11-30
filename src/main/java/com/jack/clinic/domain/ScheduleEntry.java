package com.jack.clinic.domain;

//AI USED
public record ScheduleEntry(TimeSlot slot, Long appointmentId, Long patientId, String patientName) {

    public static ScheduleEntry free(TimeSlot slot) {
        return new ScheduleEntry(slot, null, null, null);
    }

    public boolean isBooked() {
        return appointmentId != null;
    }

    public boolean isBookedBy(long viewerPatientId) {
        return patientId != null && patientId == viewerPatientId;
    }

    public ScheduleEntry withPatientHiddenUnless(long viewerPatientId) {
        if (isBooked() && !isBookedBy(viewerPatientId)) {
            return new ScheduleEntry(slot, appointmentId, patientId, "another patient");
        }
        return this;
    }

    public String state() {
        if (isBooked()) {
            return "booked: " + patientName;
        }
        return slot.blocked() ? "blocked" : "free";
    }

    @Override
    public String toString() {
        return slot.startTime() + " - " + slot.endTime() + "    " + state();
    }
}