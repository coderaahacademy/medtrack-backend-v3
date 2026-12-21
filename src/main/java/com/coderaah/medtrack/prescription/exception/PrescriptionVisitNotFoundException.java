package com.coderaah.medtrack.prescription.exception;

public class PrescriptionVisitNotFoundException extends RuntimeException {

    public PrescriptionVisitNotFoundException(Long visitId) {
        super("Visit not found with id: " + visitId);
    }
}
