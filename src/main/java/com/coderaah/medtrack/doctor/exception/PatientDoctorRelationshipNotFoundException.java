package com.coderaah.medtrack.doctor.exception;

public class PatientDoctorRelationshipNotFoundException extends RuntimeException {
    public PatientDoctorRelationshipNotFoundException(Long id) {
        super("Patient-doctor relationship not found with id: " + id);
    }
}
