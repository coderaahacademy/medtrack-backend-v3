package com.coderaah.medtrack.doctor.dto;

import java.time.LocalDateTime;

public record SpecialtyResponse(
        Long id,
        String code,
        String name,
        boolean active,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}
