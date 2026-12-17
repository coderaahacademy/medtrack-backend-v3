package com.coderaah.medtrack.doctor.exception;

public class InvalidScheduleException extends RuntimeException {
    public InvalidScheduleException() {
        super("Start time must be before end time");
    }
}