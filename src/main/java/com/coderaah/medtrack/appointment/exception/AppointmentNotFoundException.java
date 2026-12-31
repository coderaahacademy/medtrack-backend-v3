package com.coderaah.medtrack.appointment.exception;

import com.coderaah.medtrack.appointment.exception.AppointmentNotFoundException;

public class AppointmentNotFoundException extends RuntimeException {

    public AppointmentNotFoundException(String message) {
        super(message);
    }
}