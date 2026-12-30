package com.coderaah.medtrack.doctor.exception;

public class SpecialtyNotFoundException extends RuntimeException {
    public SpecialtyNotFoundException(Long id) {
        super("No Specialty found with id: " + id);
    }
}
