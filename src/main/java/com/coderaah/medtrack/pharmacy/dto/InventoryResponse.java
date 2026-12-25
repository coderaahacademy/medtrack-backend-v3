package com.coderaah.medtrack.pharmacy.dto;

import java.time.LocalDateTime;

public record InventoryResponse(

        Long id,
        Long pharmacyId,
        Long medicationId,
        Integer quantityOnHand,
        Integer quantityReserved,
        Integer availableQuantity,
        Integer reorderLevel,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {

}
