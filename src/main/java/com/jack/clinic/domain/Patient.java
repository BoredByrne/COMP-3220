package com.jack.clinic.domain;

import java.time.LocalDate;
import java.util.Objects;

public record Patient(Long id, String firstName, String lastName, LocalDate dateOfBirth) {

    public Patient {
        Objects.requireNonNull(dateOfBirth, "dateOfBirth");
        if (firstName == null || firstName.isBlank() || lastName == null || lastName.isBlank()) {
            throw new ValidationException("A patient needs a first and a last name.");
        }
        if (dateOfBirth.isAfter(LocalDate.now())) {
            throw new ValidationException("A date of birth cannot be in the future.");
        }
    }

    public String fullName() {
        return firstName + " " + lastName;
    }

    @Override
    public String toString() {
        return fullName() + " (born " + dateOfBirth + ")";
    }
}