package com.jack.clinic.domain;

public record Doctor(long id, String firstName, String lastName, String specialty) {

    @Override
    public String toString() {
        return "Dr. " + firstName + " " + lastName + " (" + specialty + ")";
    }
}