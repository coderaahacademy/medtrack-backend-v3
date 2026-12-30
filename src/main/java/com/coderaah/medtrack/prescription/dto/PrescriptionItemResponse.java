package com.coderaah.medtrack.prescription.dto;

public record PrescriptionItemResponse(
        Long id,
        Long medicationId,
        String dosage,
        String frequency,
        String route,
        Integer durationDays,
        Integer quantityPrescribed,
        String instructions
) {
}
