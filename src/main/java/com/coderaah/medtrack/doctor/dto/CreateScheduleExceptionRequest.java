package com.coderaah.medtrack.doctor.dto;

import com.coderaah.medtrack.doctor.domain.ScheduleExceptionReason;
import com.coderaah.medtrack.doctor.domain.ScheduleExceptionType;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

public record CreateScheduleExceptionRequest(
        @NotNull(message = "Start date and time is required")
        LocalDateTime startsAt,

        @NotNull(message = "End date and time is required")
        LocalDateTime endsAt,

        @NotNull(message = "Exception type is required")
        ScheduleExceptionType exceptionType,

        ScheduleExceptionReason reasonType,

        @Size(max = 255, message = "Reason must not exceed 255 characters")
        String reason
) {
}
