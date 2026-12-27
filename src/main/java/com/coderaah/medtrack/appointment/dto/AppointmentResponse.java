package com.coderaah.medtrack.appointment.dto;

import com.coderaah.medtrack.appointment.domain.AppointmentStatus;
import com.coderaah.medtrack.appointment.domain.AppointmentStatusHistory;
import com.coderaah.medtrack.appointment.domain.AppointmentType;


import java.time.LocalDateTime;

public record AppointmentResponse(

        Long id,
        Long patientId,

        Long doctorId,

        LocalDateTime scheduledStart,

        LocalDateTime scheduledEnd,

        AppointmentType appointmentType,

        String location,

        String reason,

        AppointmentStatus status,

        LocalDateTime createdAt,

        LocalDateTime updatedAt,

        AppointmentStatusHistory appointmentStatusHistory

) {}
