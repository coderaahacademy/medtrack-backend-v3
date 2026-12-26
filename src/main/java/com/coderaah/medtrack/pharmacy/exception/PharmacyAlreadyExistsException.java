package com.coderaah.medtrack.pharmacy.exception;

public class PharmacyAlreadyExistsException extends RuntimeException {
    public PharmacyAlreadyExistsException(String licenseNumber) {
        super("A pharmacy already exists with this license number: " + licenseNumber);
    }
}
