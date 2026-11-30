package com.jack.clinic.domain;

public class SlotUnavailableException extends DomainException {

    private static final long serialVersionUID = 1L;

    public SlotUnavailableException(String message) {
        super(message);
    }
}