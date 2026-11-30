package com.coderaah.medtrack.doctor.exception;

public class DuplicateLicenseNumberException extends RuntimeException {

    public DuplicateLicenseNumberException(String licenseNumber) {
        super("License number already exists: " + licenseNumber);
    }

}
