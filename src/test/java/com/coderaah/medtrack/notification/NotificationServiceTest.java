package com.coderaah.medtrack.notification;

import com.coderaah.medtrack.notification.domain.Notification;
import com.coderaah.medtrack.notification.domain.NotificationStatus;
import com.coderaah.medtrack.notification.domain.NotificationType;
import com.coderaah.medtrack.notification.dto.NotificationResponse;
import com.coderaah.medtrack.notification.exception.NotificationNotFoundException;
import com.coderaah.medtrack.notification.repository.NotificationRepository;
import com.coderaah.medtrack.notification.service.NotificationService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class NotificationServiceTest {

    @Mock
    private NotificationRepository notificationRepository;

    @InjectMocks
    private NotificationService notificationService;

    private Notification notification;

    private static final Long ACCOUNT_ID = 10L;
    private static final Long NOTIFICATION_ID = 101L;

    private static final List<NotificationStatus> VISIBLE_STATUSES =
            List.of(NotificationStatus.SENT, NotificationStatus.READ);

    @BeforeEach
    void setUp() {

        notification = new Notification();

        notification.setId(NOTIFICATION_ID);
        notification.setTitle("Test notification");
        notification.setMessage("Synthetic test message");
        notification.setType(NotificationType.GENERAL);
        notification.setStatus(NotificationStatus.SENT);
        notification.setSentAt(LocalDateTime.now().minusHours(1));
    }

    @Test
    void shouldRetrieveNotificationsForAccount() {

        PageRequest pageable = PageRequest.of(0, 5);

        Page<Notification> notificationPage =
                new PageImpl<>(
                        List.of(notification),
                        pageable,
                        1
                );

        when(notificationRepository.findVisibleNotifications(
                eq(ACCOUNT_ID),
                eq(VISIBLE_STATUSES),
                any(LocalDateTime.class),
                eq(pageable)
        )).thenReturn(notificationPage);

        Page<NotificationResponse> result =
                notificationService.getUserNotifications(
                        ACCOUNT_ID, 0, 5
                );

        assertEquals(1, result.getTotalElements());
        assertEquals(0, result.getNumber());
        assertEquals(5, result.getSize());

        NotificationResponse response =
                result.getContent().getFirst();

        assertEquals(NOTIFICATION_ID, response.id());
        assertEquals("Test notification", response.title());
        assertEquals("Synthetic test message", response.message());
        assertEquals(NotificationType.GENERAL, response.type());
        assertEquals(NotificationStatus.SENT, response.status());
        assertEquals(notification.getSentAt(), response.sentAt());
        assertNull(response.readAt());

        verify(notificationRepository).findVisibleNotifications(
                eq(ACCOUNT_ID),
                eq(VISIBLE_STATUSES),
                any(LocalDateTime.class),
                eq(pageable)
        );
    }

    @Test
    void shouldRejectInvalidPagination() {

        assertThrows(IllegalArgumentException.class,
                () -> notificationService.getUserNotifications(
                        ACCOUNT_ID, -1, 5));

        assertThrows(IllegalArgumentException.class,
                () -> notificationService.getUserNotifications(
                        ACCOUNT_ID, 0, 0));

        assertThrows(IllegalArgumentException.class,
                () -> notificationService.getUserNotifications(
                        ACCOUNT_ID, 0, 101));

        verifyNoInteractions(notificationRepository);
    }

    @Test
    void shouldRejectMissingAccount() {

        assertThrows(IllegalArgumentException.class,
                () -> notificationService.getUserNotifications(
                        null, 0, 5));

        verifyNoInteractions(notificationRepository);
    }

    @Test
    void shouldMarkNotificationAsRead() {

        when(notificationRepository.findVisibleNotificationForUpdate(
                eq(NOTIFICATION_ID),
                eq(ACCOUNT_ID),
                eq(VISIBLE_STATUSES),
                any(LocalDateTime.class)
        )).thenReturn(Optional.of(notification));

        NotificationResponse response =
                notificationService.markAsRead(
                        ACCOUNT_ID, NOTIFICATION_ID
                );

        assertEquals(NotificationStatus.READ, response.status());
        assertNotNull(response.readAt());

        assertEquals(NotificationStatus.READ, notification.getStatus());
        assertEquals(notification.getReadAt(), response.readAt());
    }

    @Test
    void shouldPreserveOriginalReadAt() {

        LocalDateTime originalReadAt =
                LocalDateTime.now().minusMinutes(10);

        notification.setStatus(NotificationStatus.READ);
        notification.setReadAt(originalReadAt);

        when(notificationRepository.findVisibleNotificationForUpdate(
                eq(NOTIFICATION_ID),
                eq(ACCOUNT_ID),
                eq(VISIBLE_STATUSES),
                any(LocalDateTime.class)
        )).thenReturn(Optional.of(notification));

        NotificationResponse response =
                notificationService.markAsRead(
                        ACCOUNT_ID, NOTIFICATION_ID
                );

        assertEquals(originalReadAt, response.readAt());
        assertEquals(originalReadAt, notification.getReadAt());
    }

    @Test
    void shouldBeIdempotentWhenMarkedAsReadTwice() {

        when(notificationRepository.findVisibleNotificationForUpdate(
                eq(NOTIFICATION_ID),
                eq(ACCOUNT_ID),
                eq(VISIBLE_STATUSES),
                any(LocalDateTime.class)
        )).thenReturn(Optional.of(notification));

        NotificationResponse firstResponse =
                notificationService.markAsRead(
                        ACCOUNT_ID, NOTIFICATION_ID
                );

        NotificationResponse secondResponse =
                notificationService.markAsRead(
                        ACCOUNT_ID, NOTIFICATION_ID
                );

        assertNotNull(firstResponse.readAt());

        assertEquals(
                firstResponse.readAt(),
                secondResponse.readAt()
        );

        verify(notificationRepository, times(2))
                .findVisibleNotificationForUpdate(
                        eq(NOTIFICATION_ID),
                        eq(ACCOUNT_ID),
                        eq(VISIBLE_STATUSES),
                        any(LocalDateTime.class)
                );
    }

    @Test
    void shouldRejectNotificationNotAccessibleToAccount() {

        Long anotherAccountId = 20L;

        when(notificationRepository.findVisibleNotificationForUpdate(
                eq(NOTIFICATION_ID),
                eq(anotherAccountId),
                eq(VISIBLE_STATUSES),
                any(LocalDateTime.class)
        )).thenReturn(Optional.empty());

        assertThrows(
                NotificationNotFoundException.class,
                () -> notificationService.markAsRead(
                        anotherAccountId, NOTIFICATION_ID
                )
        );
    }
}