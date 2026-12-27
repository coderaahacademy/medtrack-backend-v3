package com.coderaah.medtrack.appointment.dto;

import com.coderaah.medtrack.appointment.domain.AppointmentStatus;

import java.time.LocalDateTime;

public record AppointmentStatusHistoryResponse(

        Long id,

        AppointmentStatus oldStatus,

        AppointmentStatus newStatus,

        Long changedByUserId,

        String reason,

        LocalDateTime changedAt

) {}
