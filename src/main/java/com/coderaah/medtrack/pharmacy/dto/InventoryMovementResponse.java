package com.coderaah.medtrack.pharmacy.dto;

import com.coderaah.medtrack.pharmacy.domain.InventoryMovementType;

import java.time.LocalDateTime;

public record InventoryMovementResponse(
        Long id,
        InventoryMovementType movementType,
        Integer onHandDelta,
        Integer reservedDelta,
        String reason,
        LocalDateTime createdAt
) {
}