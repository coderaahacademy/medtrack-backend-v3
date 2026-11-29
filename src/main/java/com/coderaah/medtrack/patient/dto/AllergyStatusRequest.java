package com.coderaah.medtrack.patient.dto;

import com.coderaah.medtrack.patient.domain.AllergyStatus;
import jakarta.validation.constraints.NotNull;

public record AllergyStatusRequest(
        @NotNull(message = "Status is required")
        AllergyStatus status
) {

}
