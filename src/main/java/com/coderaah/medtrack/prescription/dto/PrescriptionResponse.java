package com.coderaah.medtrack.prescription.dto;

import com.coderaah.medtrack.prescription.domain.PrescriptionStatus;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record PrescriptionResponse(
        Long id,
        Long visitId,
        PrescriptionStatus status,
        String notes,
        LocalDateTime issuedAt,
        LocalDate expiresAt
) {
}
