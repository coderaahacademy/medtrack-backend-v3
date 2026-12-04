package com.coderaah.medtrack.doctor.dto;



public class DoctorSpecialtyResponse {
    // ID of the assignment.
    private Long id;

    // ID of the doctor.
    private Long doctorId;

    // ID of the specialty.
    private Long specialtyId;

    // Whether this is the primary specialty.
    private boolean primarySpecialty;

    // Create a response with assignment information
    public DoctorSpecialtyResponse(
            Long doctorId,
            Long id,
            Long specialtyId,
            boolean primarySpecialty) {
        this.doctorId = doctorId;
        this.id = id;
        this.specialtyId = specialtyId;
        this.primarySpecialty = primarySpecialty;
    }

    public Long getId() {
        return id;
    }

    public Long getDoctorId() {
        return doctorId;
    }

    public Long getSpecialtyId() {
        return specialtyId;
    }

    public boolean isPrimarySpecialty() {
        return primarySpecialty;
    }
}

