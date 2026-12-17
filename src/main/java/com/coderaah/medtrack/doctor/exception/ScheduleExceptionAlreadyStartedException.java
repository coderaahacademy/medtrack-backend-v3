package com.coderaah.medtrack.doctor.exception;

public class ScheduleExceptionAlreadyStartedException extends RuntimeException {
    public ScheduleExceptionAlreadyStartedException(Long id) {
        super("Cannot cancel schedule exception with id " + id + ": it has already started");
    }
}