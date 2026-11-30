package com.coderaah.medtrack.doctor.exception;

public class ScheduleConflictException extends RuntimeException {
    public ScheduleConflictException() {
        super("Schedule conflict detected");
    }
}