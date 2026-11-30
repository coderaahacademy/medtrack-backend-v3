package com.coderaah.medtrack.doctor.dto;

import java.time.LocalDate;

public record DoctorResponse(

        Long id,
        Long personId,
        String firstName,
        String lastName,
        LocalDate birthDate,
        String phone,
        String licenseNumber,
        String professionalPhone,
        String timeZone,
        boolean active

) {
}
