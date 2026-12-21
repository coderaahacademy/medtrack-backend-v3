package com.coderaah.medtrack.prescription.exception;

public class InvalidPrescriptionRequestException extends RuntimeException {

    public InvalidPrescriptionRequestException(String message) {
        super(message);
    }
}
