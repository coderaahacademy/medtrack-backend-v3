package com.coderaah.medtrack.prescription.exception;

public class InactiveMedicationException extends RuntimeException {

    public InactiveMedicationException(Long medicationId) {
        super("Medication is not active: " + medicationId);
    }
}
