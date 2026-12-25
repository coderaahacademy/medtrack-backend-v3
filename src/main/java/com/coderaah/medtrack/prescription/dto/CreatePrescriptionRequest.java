package com.coderaah.medtrack.prescription.dto;

import jakarta.validation.constraints.Size;

public record CreatePrescriptionRequest(@Size(max = 2000) String notes) {
}
