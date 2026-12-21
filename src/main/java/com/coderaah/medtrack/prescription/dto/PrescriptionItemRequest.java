package com.coderaah.medtrack.prescription.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record PrescriptionItemRequest(
        @NotNull @Positive Long medicationId,
        @NotBlank @Size(max = 100) String dosage,
        @NotBlank @Size(max = 100) String frequency,
        @Size(max = 100) String route,
        @Positive Integer durationDays,
        @NotNull @Positive Integer quantityPrescribed,
        @Size(max = 2000) String instructions
) {
}
