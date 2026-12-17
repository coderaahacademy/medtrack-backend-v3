package com.coderaah.medtrack.doctor.exception;

public class AvailabilityRuleNotFoundException extends RuntimeException {
    public AvailabilityRuleNotFoundException(long id) {
        super("Availability rule not found with id: " + id);
    }
}