package com.coderaah.medtrack.doctor.exception;

public class ScheduleExceptionNotFoundException extends RuntimeException {
    public ScheduleExceptionNotFoundException(Long id) {
        super("Schedule exception not found with id: " + id);
    }
}