package com.coderaah.medtrack.doctor.exception;

public class DoctorSpecialtyNotFoundException extends RuntimeException {
    public DoctorSpecialtyNotFoundException(Long id) {
        super("Doctor specialty assignment not found with ID: " + id);
    }
}
