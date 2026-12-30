package com.coderaah.medtrack.prescription.exception;

public class PrescriptionItemNotFoundException extends RuntimeException {

    public PrescriptionItemNotFoundException(Long itemId) {
        super("Prescription item not found with id: " + itemId);
    }
}
