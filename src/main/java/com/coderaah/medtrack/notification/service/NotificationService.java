package com.coderaah.medtrack.notification.service;

import com.coderaah.medtrack.notification.domain.Notification;
import com.coderaah.medtrack.notification.domain.NotificationStatus;
import com.coderaah.medtrack.notification.dto.NotificationResponse;
import com.coderaah.medtrack.notification.exception.NotificationNotFoundException;
import com.coderaah.medtrack.notification.repository.NotificationRepository;

import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;


@Service
public class NotificationService {
    private final NotificationRepository notificationRepository;
    private static final int MAX_PAGE_SIZE = 100;

    private static final List<NotificationStatus> VISIBLE_STATUSES =
            List.of(
                    NotificationStatus.SENT,
                    NotificationStatus.READ
            );

    public NotificationService(NotificationRepository notificationRepository) {
        this.notificationRepository = notificationRepository;
    }
    // Retrieve the notification inbox
    @Transactional(readOnly = true)
    public Page<NotificationResponse> getUserNotifications(
            Long accountId,
            int page,
            int size) {

        if (accountId == null) {
            throw new IllegalArgumentException("Account is required");
        }

        if (page < 0 || size < 1 || size > MAX_PAGE_SIZE) {
            throw new IllegalArgumentException(
                    "Invalid pagination parameters"
            );
        }

        Pageable pageable = PageRequest.of(page, size);

        Page<Notification> notifications =
                notificationRepository.findVisibleNotifications(
                        accountId,
                        VISIBLE_STATUSES,
                        LocalDateTime.now(),
                        pageable
                );

        return notifications.map(this::toResponse);
    }

    // Mark a notification as read
    @Transactional
    public NotificationResponse markAsRead(
            Long accountId,
            Long notificationId) {

        if (accountId == null || notificationId == null) {
            throw new IllegalArgumentException(
                    "Account and notification IDs are required"
            );
        }

        Notification notification =
                notificationRepository.findVisibleNotificationForUpdate(
                        notificationId,
                        accountId,
                        VISIBLE_STATUSES,
                        LocalDateTime.now()
                ).orElseThrow(NotificationNotFoundException::new);


        if (notification.getReadAt() == null) {
            notification.setReadAt(LocalDateTime.now());
        }

        notification.setStatus(NotificationStatus.READ);

        return toResponse(notification);
    }
    // Convert entity to DTO
    private NotificationResponse toResponse(
            Notification notification) {

        return new NotificationResponse(
                notification.getId(),
                notification.getType(),
                notification.getTitle(),
                notification.getMessage(),
                notification.getStatus(),
                notification.getSentAt(),
                notification.getReadAt()
        );
    }

}
