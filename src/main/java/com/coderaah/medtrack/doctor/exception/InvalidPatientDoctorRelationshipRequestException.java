package com.coderaah.medtrack.doctor.exception;

public class InvalidPatientDoctorRelationshipRequestException extends RuntimeException {
    public InvalidPatientDoctorRelationshipRequestException(String message) {
        super(message);
    }
}
