package com.coderaah.medtrack.doctor.dto;

import com.coderaah.medtrack.doctor.domain.DoctorRelationshipType;
import jakarta.validation.constraints.NotNull;

public class AssignDoctorToPatientRequest {
    @NotNull(message = "Doctor ID is required")
    private Long doctorId;
    @NotNull(message = "Relationship type is required")
    private DoctorRelationshipType relationshipType;

    public Long getDoctorId() {
        return doctorId;
    }

    public void setDoctorId(Long doctorId) {
        this.doctorId = doctorId;
    }

    public DoctorRelationshipType getRelationshipType() {
        return relationshipType;
    }

    public void setRelationshipType(DoctorRelationshipType relationshipType) {
        this.relationshipType = relationshipType;
    }
}
