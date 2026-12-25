package com.coderaah.medtrack.pharmacy.exception;

public class InventoryAlreadyExistsException extends RuntimeException {

    public InventoryAlreadyExistsException(Long pharmacyId, Long medicationId) {
        super("Medication " + medicationId
                + " already exists in pharmacy inventory: " + pharmacyId);
    }
}