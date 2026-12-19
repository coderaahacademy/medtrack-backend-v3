package com.coderaah.medtrack.doctor.dto;

import jakarta.validation.constraints.NotNull;

public class AssignDoctorSpecialtyRequest {
    @NotNull
    private Long specialtyId;
    private boolean primarySpecialty;

    // Empty constructor for JSON deserialization.
    public AssignDoctorSpecialtyRequest() {
    }
    // Get specialty ID.
    public Long getSpecialtyId() {
        return specialtyId;
    }

    // Set specialty ID.
    public void setSpecialtyId(Long specialtyId) {
        this.specialtyId = specialtyId;
    }

    // Get primary specialty flag.
    public boolean isPrimarySpecialty() {
        return primarySpecialty;
    }
    // Set primary specialty flag.
    public void setPrimarySpecialty(boolean primarySpecialty) {
        this.primarySpecialty = primarySpecialty;
    }
}
