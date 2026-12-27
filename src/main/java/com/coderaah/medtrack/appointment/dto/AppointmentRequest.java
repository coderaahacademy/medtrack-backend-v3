package com.coderaah.medtrack.appointment.dto;

import com.coderaah.medtrack.appointment.domain.AppointmentType;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

public record AppointmentRequest(

        @NotNull(message = "Patient ID is required.")
        Long patientId,

        @NotNull(message = "Doctor ID is required.")
        Long doctorId,

        @NotNull(message = "Appointment start date and time is required.")
        LocalDateTime scheduledStart,

        @NotNull(message = "Appointment end date and time is required.")
        LocalDateTime scheduledEnd,

        @NotNull(message = "Appointment type is required.")
        AppointmentType appointmentType,

        @Size(max = 100, message = "Location must not exceed 100 characters.")
        String location,

        @Size(max = 300, message = "Reason must not exceed 300 characters.")
        String reason

) {}