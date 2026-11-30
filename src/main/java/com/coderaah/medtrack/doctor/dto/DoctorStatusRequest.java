package com.coderaah.medtrack.doctor.dto;

import jakarta.validation.constraints.NotNull;

public record DoctorStatusRequest(

        @NotNull(message = "Active status is required")
                Boolean active

) {
}
