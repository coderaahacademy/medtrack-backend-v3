package com.coderaah.medtrack.prescription.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CancelPrescriptionRequest(@NotBlank @Size(max = 255) String reason) {
}
