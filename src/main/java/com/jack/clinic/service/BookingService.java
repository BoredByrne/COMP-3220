package com.jack.clinic.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import com.jack.clinic.domain.Appointment;
import com.jack.clinic.domain.PatientAppointment;
import com.jack.clinic.domain.ScheduleEntry;
import com.jack.clinic.domain.SlotUnavailableException;
import com.jack.clinic.domain.TimeSlot;
import com.jack.clinic.domain.ValidationException;
import com.jack.clinic.persistence.AppointmentRepository;
import com.jack.clinic.persistence.AppointmentRepository.ActiveBooking;
import com.jack.clinic.persistence.SlotRepository;

//AI USED
public class BookingService {

    private final SlotRepository slots;
    private final AppointmentRepository appointments;

    public BookingService(SlotRepository slots, AppointmentRepository appointments) {
        this.slots = slots;
        this.appointments = appointments;
    }

    public List<ScheduleEntry> daySchedule(long doctorId, LocalDate date) {
        Map<Long, ActiveBooking> bookings = appointments.findBookingsForDay(doctorId, date);
        List<ScheduleEntry> entries = new ArrayList<>();
        for (TimeSlot slot : slots.findByDoctorAndDate(doctorId, date)) {
            ActiveBooking booking = bookings.get(slot.id());
            entries.add(booking == null
                    ? ScheduleEntry.free(slot)
                    : new ScheduleEntry(slot, booking.appointmentId(), booking.patientId(),
                            booking.patientName()));
        }
        return entries;
    }

    public Appointment book(long patientId, long slotId) {
        LocalDateTime now = LocalDateTime.now().withNano(0);
        TimeSlot slot = slots.findById(slotId)
                .orElseThrow(() -> new ValidationException("That slot no longer exists."));
        if (!slot.isBookableAt(now)) {
            throw new SlotUnavailableException("This slot is blocked or has already started.");
        }
        if (appointments.isSlotBooked(slotId)) {
            throw new SlotUnavailableException("This slot is already booked.");
        }
        if (appointments.patientHasBookingAt(patientId, slot.date(), slot.startTime())) {
            throw new ValidationException("This patient already has an appointment at that time.");
        }
        return appointments.save(Appointment.book(slotId, patientId, now));
    }

    public Appointment cancel(long appointmentId) {
        LocalDateTime now = LocalDateTime.now().withNano(0);
        Appointment appointment = appointments.findById(appointmentId)
                .orElseThrow(() -> new ValidationException("That appointment no longer exists."));
        TimeSlot slot = slots.findById(appointment.slotId())
                .orElseThrow(() -> new ValidationException("That slot no longer exists."));
        if (!slot.start().isAfter(now)) {
            throw new ValidationException("Past appointments cannot be cancelled.");
        }
        Appointment cancelled = appointment.cancel(now);
        appointments.saveCancellation(cancelled);
        return cancelled;
    }

    public List<PatientAppointment> patientAppointments(long patientId) {
        return appointments.findForPatient(patientId, LocalDateTime.now().withNano(0));
    }
}