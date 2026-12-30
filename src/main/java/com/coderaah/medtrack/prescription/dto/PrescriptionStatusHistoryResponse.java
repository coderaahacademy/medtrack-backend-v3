package com.coderaah.medtrack.prescription.dto;

import com.coderaah.medtrack.prescription.domain.PrescriptionStatus;
import java.time.LocalDateTime;

public record PrescriptionStatusHistoryResponse(
        PrescriptionStatus previousStatus,
        PrescriptionStatus newStatus,
        LocalDateTime changedAt,
        String reason,
        Long changedByUserId
) {
}
