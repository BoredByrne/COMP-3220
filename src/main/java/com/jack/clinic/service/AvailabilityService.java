package com.jack.clinic.service;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.HashSet;
import java.util.Set;

import com.jack.clinic.domain.ClinicCalendar;
import com.jack.clinic.domain.TimeSlot;
import com.jack.clinic.domain.ValidationException;
import com.jack.clinic.persistence.SlotRepository;

//AI USED

public class AvailabilityService {

    private final SlotRepository slots;

    public AvailabilityService(SlotRepository slots) {
        this.slots = slots;
    }

    public int createDaySlots(long doctorId, LocalDate date) {
        if (date.isBefore(LocalDate.now())) {
            throw new ValidationException("You cannot create slots in the past.");
        }

        Set<LocalTime> existing = new HashSet<>();
        for (TimeSlot slot : slots.findByDoctorAndDate(doctorId, date)) {
            existing.add(slot.startTime());
        }

        int created = 0;
        for (LocalTime start = ClinicCalendar.OPENING;
                !start.isAfter(ClinicCalendar.LAST_SLOT_START);
                start = start.plus(ClinicCalendar.SLOT_LENGTH)) {
            if (!existing.contains(start)) {
                slots.save(TimeSlot.newSlot(doctorId, date, start));
                created++;
            }
        }
        return created;
    }
}