package com.coderaah.medtrack.patient.dto;
import com.coderaah.medtrack.patient.domain.PatientConditionStatus;
import java.time.LocalDate;

public record ConditionResponse(
        Long id,

        String conditionName,

        String conditionCode,

        LocalDate diagnosedAt,

        PatientConditionStatus status,

        String notes
) { }
