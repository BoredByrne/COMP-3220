package com.jack.clinic.domain;

import java.util.Objects;

public record Session(Role role, Doctor doctor, Patient patient) {

    public Session {
        Objects.requireNonNull(role, "role");
        if (role == Role.DOCTOR && doctor == null) {
            throw new IllegalArgumentException("A doctor session needs a doctor.");
        }
        if (role == Role.PATIENT && patient == null) {
            throw new IllegalArgumentException("A patient session needs a patient.");
        }
    }

    public static Session receptionist() {
        return new Session(Role.RECEPTIONIST, null, null);
    }

    public static Session asDoctor(Doctor doctor) {
        return new Session(Role.DOCTOR, doctor, null);
    }

    public static Session asPatient(Patient patient) {
        return new Session(Role.PATIENT, null, patient);
    }

    public String describe() {
        return switch (role) {
            case RECEPTIONIST -> "Receptionist";
            case DOCTOR -> doctor.toString();
            case PATIENT -> patient.fullName() + " (patient)";
        };
    }
}