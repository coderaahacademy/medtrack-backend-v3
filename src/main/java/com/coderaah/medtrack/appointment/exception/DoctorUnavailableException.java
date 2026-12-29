package com.coderaah.medtrack.appointment.exception;

public class DoctorUnavailableException extends RuntimeException {

    public DoctorUnavailableException() {
        super("Doctor is not available at this time.");
    }
}