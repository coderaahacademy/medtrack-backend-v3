package com.coderaah.medtrack.notification.dto;

import com.coderaah.medtrack.notification.domain.NotificationStatus;
import com.coderaah.medtrack.notification.domain.NotificationType;

import java.time.LocalDateTime;


public record NotificationResponse(
        Long id,
        NotificationType type,
        String title,
        String message,
        NotificationStatus status,
        LocalDateTime sentAt,
        LocalDateTime readAt
) {
}