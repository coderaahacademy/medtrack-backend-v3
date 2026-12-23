package com.coderaah.medtrack.notification.repository;

import com.coderaah.medtrack.notification.domain.Notification;
import com.coderaah.medtrack.notification.domain.NotificationStatus;

import jakarta.persistence.LockModeType;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.Optional;


public interface NotificationRepository extends JpaRepository<Notification, Long> {

    @Query("""
        SELECT n FROM Notification n
        WHERE n.userAccount.id = :accountId
        AND n.status IN (:statuses)
        AND n.sentAt <= :now
        AND (n.scheduledFor IS NULL OR n.scheduledFor <= :now)
        ORDER BY n.sentAt DESC, n.id DESC
        """)
    Page<Notification> findVisibleNotifications(
            @Param("accountId") Long accountId,
            @Param("statuses") Collection<NotificationStatus> statuses,
            @Param("now") LocalDateTime now,
            Pageable pageable
    );
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT n FROM Notification n
        WHERE n.id = :notificationId
        AND n.userAccount.id = :accountId
        AND n.status IN (:statuses)
        AND n.sentAt IS NOT NULL
        AND n.sentAt <= :now
        AND (n.scheduledFor IS NULL OR n.scheduledFor <= :now)
        """)
    Optional<Notification> findVisibleNotificationForUpdate(
            @Param("notificationId") Long notificationId,
            @Param("accountId") Long accountId,
            @Param("statuses")
            Collection<NotificationStatus> statuses,
            @Param("now") LocalDateTime now
    );


}

