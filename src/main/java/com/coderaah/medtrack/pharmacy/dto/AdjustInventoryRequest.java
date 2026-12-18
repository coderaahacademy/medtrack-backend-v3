package com.coderaah.medtrack.pharmacy.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.NotBlank;


public class AdjustInventoryRequest {

    @NotNull(message = "Quantity delta cannot be null")
    private Integer quantityDelta;

    @NotBlank(message = "Adjustment reason cannot be blank")
    private String reason;

    public Integer getQuantityDelta() {
        return quantityDelta;
    }

    public String getReason() {
        return reason;
    }

    public void setQuantityDelta(Integer quantityDelta) {
        this.quantityDelta = quantityDelta;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }
}
