package com.jack.clinic.service;

import java.time.LocalDate;

import com.jack.clinic.domain.Patient;
import com.jack.clinic.domain.ValidationException;
import com.jack.clinic.persistence.PatientRepository;

//AI USED
public class RegistrationService {

    private final PatientRepository patients;

    public RegistrationService(PatientRepository patients) {
        this.patients = patients;
    }

    public Patient registerPatient(String firstName, String lastName, LocalDate dateOfBirth) {
        if (dateOfBirth == null) {
            throw new ValidationException("Enter a date of birth.");
        }
        Patient patient = Patient.newPatient(trim(firstName), trim(lastName), dateOfBirth);
        if (patients.existsWithNameAndBirthDate(patient.firstName(), patient.lastName(), dateOfBirth)) {
            throw new ValidationException(patient.fullName() + " is already registered.");
        }
        return patients.save(patient);
    }

    private static String trim(String text) {
        return text == null ? null : text.trim();
    }
}