package com.coderaah.medtrack.pharmacy.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record PharmacyRequest(

        @NotBlank(message = "pharmacy name is required")
        @Size(max = 255, message = "pharmacy name cannot be longer than 255 characters")
        String name,

        @NotBlank(message = "license number is required")
        @Size(max = 100, message = "license number cannot be longer than 100 characters")
        String licenseNumber,

        @Size(max = 50, message = "phone number cannot be longer than 50 characters")
        String phone,

        @Email(message = "email must be valid")
        @Size(max = 255, message = "email cannot be longer than 255 characters")
        String email,

        @Size(max = 255, message = "street cannot be longer than 255 characters")
        String street,

        @Size(max = 100, message = "city cannot be longer than 100 characters")
        String city,

        @Size(max = 50, message = "postal code cannot be longer than 50 characters")
        String postalCode,

        @Size(max = 100, message = "country cannot be longer than 100 characters")
        String country
)
{
}