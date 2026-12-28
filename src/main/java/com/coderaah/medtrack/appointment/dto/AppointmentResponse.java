package com.coderaah.medtrack.appointment.dto;

import com.coderaah.medtrack.appointment.domain.AppointmentStatus;
import com.coderaah.medtrack.appointment.domain.AppointmentStatusHistory;
import com.coderaah.medtrack.appointment.dto.AppointmentStatusHistoryResponse;
import com.coderaah.medtrack.appointment.domain.AppointmentType;


import java.time.LocalDateTime;
import java.util.List;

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

        List<AppointmentStatusHistoryResponse> statusHistory

        ) {}
