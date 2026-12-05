package com.coderaah.medtrack.patient.exception;

public class ConditionNotFoundException extends RuntimeException {
    public ConditionNotFoundException(Long id) {
        super("Condition not found with id: " + id);
    }
}
