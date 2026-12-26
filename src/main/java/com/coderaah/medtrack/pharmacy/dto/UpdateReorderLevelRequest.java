package com.coderaah.medtrack.pharmacy.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

public class UpdateReorderLevelRequest {

    @NotNull(message = "Reorder level cannot be null")
    @PositiveOrZero(message = "Reorder level cannot be negative")
    private Integer reorderLevel;

    public Integer getReorderLevel() {
        return reorderLevel;
    }

    public void setReorderLevel(Integer reorderLevel) {
        this.reorderLevel = reorderLevel;
    }
}