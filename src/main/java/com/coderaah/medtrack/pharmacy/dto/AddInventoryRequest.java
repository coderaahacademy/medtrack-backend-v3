package com.coderaah.medtrack.pharmacy.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;

public class AddInventoryRequest {

    @NotNull(message = "medication id cannot be null")
    @Positive(message = "medication id must be greater than zero")
    private Long medicationId;

    @NotNull(message = "quantity on hand cannot be null")
    @PositiveOrZero(message = "quantity on hand cannot be less than zero")
    private Integer quantityOnHand;

    @PositiveOrZero(message = "reorder level cannot be less than zero")
    private Integer reorderLevel;

    // Getter
    public Long getMedicationId() {
        return medicationId;
    }

    public Integer getQuantityOnHand() {
        return quantityOnHand;
    }

    public Integer getReorderLevel() {
        return reorderLevel;
    }

    // Setter
    public void setMedicationId(Long medicationId) {
        this.medicationId = medicationId;
    }

    public void setQuantityOnHand(Integer quantityOnHand) {
        this.quantityOnHand = quantityOnHand;
    }

    public void setReorderLevel(Integer reorderLevel) {
        this.reorderLevel = reorderLevel;
    }
}
