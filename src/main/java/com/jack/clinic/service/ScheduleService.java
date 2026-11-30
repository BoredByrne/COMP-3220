package com.jack.clinic.service;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.TemporalAdjusters;
import java.util.List;

import com.jack.clinic.domain.Appointment;
import com.jack.clinic.domain.AppointmentStatus;
import com.jack.clinic.domain.DoctorAppointment;
import com.jack.clinic.domain.Patient;
import com.jack.clinic.domain.TimeSlot;
import com.jack.clinic.domain.ValidationException;
import com.jack.clinic.persistence.AppointmentRepository;
import com.jack.clinic.persistence.PatientRepository;
import com.jack.clinic.persistence.SlotRepository;

//AI USED
public class ScheduleService {

    private final SlotRepository slots;
    private final AppointmentRepository appointments;
    private final PatientRepository patients;

    public ScheduleService(SlotRepository slots, AppointmentRepository appointments,
                           PatientRepository patients) {
        this.slots = slots;
        this.appointments = appointments;
        this.patients = patients;
    }

    public List<DoctorAppointment> weekSchedule(long doctorId, LocalDate anyDayOfWeek) {
        LocalDate monday = anyDayOfWeek.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        LocalDate friday = monday.plusDays(4);
        return appointments.findForDoctorBetween(doctorId, monday, friday,
                LocalDateTime.now().withNano(0));
    }

    public Patient patientDetails(long doctorId, long appointmentId) {
        Appointment appointment = appointments.findById(appointmentId)
                .orElseThrow(() -> new ValidationException("That appointment no longer exists."));
        TimeSlot slot = slots.findById(appointment.slotId())
                .orElseThrow(() -> new ValidationException("That slot no longer exists."));
        if (slot.doctorId() != doctorId) {
            throw new ValidationException("This appointment is not with this doctor.");
        }
        if (appointment.status() != AppointmentStatus.BOOKED || !slot.start().isAfter(LocalDateTime.now())) {
            throw new ValidationException("Patient details are only shown for upcoming appointments.");
        }
        return patients.findById(appointment.patientId())
                .orElseThrow(() -> new ValidationException("That patient no longer exists."));
    }
}