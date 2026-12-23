package com.coderaah.medtrack.patient.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

//without status
public record ConditionUpdateRequest(
        @NotBlank(message = "Condition name is required")
        @Size(max = 255)
        String conditionName,

        @Size(max = 100)
        String conditionCode,

        LocalDate diagnosedAt,

        String notes
) {
}
