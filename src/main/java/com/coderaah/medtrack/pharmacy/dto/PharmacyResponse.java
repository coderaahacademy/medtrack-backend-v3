package com.coderaah.medtrack.pharmacy.dto;

import java.time.LocalDateTime;

// Represents the pharmacy data returned to API clients.
public record PharmacyResponse (

        Long id,

        boolean active,

        LocalDateTime createdAt,

        LocalDateTime updatedAt,

        String name,

        String licenseNumber,

        String email,

        String phone,

        String street,

        String city,

        String postalCode,

        String country
)
{
}