package com.coderaah.medtrack.doctor.dto;

import com.coderaah.medtrack.doctor.domain.DoctorRelationshipType;

import java.time.LocalDateTime;

public class PatientDoctorRelationshipResponse {
    private Long id;
    private Long patientId;
    private Long doctorId;
    private DoctorRelationshipType relationshipType;
    private boolean active;
    private LocalDateTime startedAt;
    private LocalDateTime endedAt;

    // Constructor
    public PatientDoctorRelationshipResponse(
            Long id,
            Long patientId,
            Long doctorId,
            DoctorRelationshipType relationshipType,
            boolean active,
            LocalDateTime startedAt,
            LocalDateTime endedAt
        ) {
        this.id = id;
        this.patientId = patientId;
        this.doctorId = doctorId;
        this.relationshipType = relationshipType;
        this.active = active;
        this.startedAt = startedAt;
        this.endedAt = endedAt;
    }

    public Long getId() {
        return id;
    }

    public Long getPatientId() {
        return patientId;
    }

    public Long getDoctorId() {
        return doctorId;
    }

    public DoctorRelationshipType getRelationshipType() {
        return relationshipType;
    }

    public boolean isActive() {
        return active;
    }

    public LocalDateTime getStartedAt() {
        return startedAt;
    }

    public LocalDateTime getEndedAt() {
        return endedAt;
    }
}
