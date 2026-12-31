package com.coderaah.medtrack.patient.dto;

import com.coderaah.medtrack.patient.domain.PatientConditionStatus;
import jakarta.validation.constraints.NotNull;

public record ConditionStatusRequest(
        @NotNull(message = "Status is required")
        PatientConditionStatus status
) { }
