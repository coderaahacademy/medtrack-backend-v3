package com.coderaah.medtrack.doctor.exception;

public class DoctorAlreadyExistsException extends RuntimeException {

    public DoctorAlreadyExistsException(Long personId) {
        super("A doctor profile already exists for person id: " + personId);
    }

}
