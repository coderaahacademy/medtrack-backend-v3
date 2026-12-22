package com.coderaah.medtrack.patient.dto;

import com.coderaah.medtrack.patient.domain.PatientConditionStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record ConditionRequest(
        @NotBlank(message = "Condition name is required")
        @Size(max = 255)
        String conditionName,

        @Size(max = 100)
        String conditionCode,

        LocalDate diagnosedAt,

        @NotNull(message = "Status is required")
        PatientConditionStatus status,

        String notes
) { }
