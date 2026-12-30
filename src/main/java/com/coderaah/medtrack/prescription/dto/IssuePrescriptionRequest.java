package com.coderaah.medtrack.prescription.dto;

import java.time.LocalDate;

public record IssuePrescriptionRequest(LocalDate expiresAt) {
}
