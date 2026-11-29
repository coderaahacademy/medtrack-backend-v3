package com.coderaah.medtrack.doctor.dto;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record DoctorUpdateRequest(

        @NotBlank(message = "License number is required")
        @Size(max = 100, message = "License number must not exceed 100 characters")
        String licenseNumber,

        @Size(max = 50, message = "Professional phone must not exceed 50 characters")
        String professionalPhone,

        @Size(max = 50, message = "Time zone must not exceed 50 characters")
        String timeZone
) {
}
