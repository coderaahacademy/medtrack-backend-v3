package com.coderaah.medtrack.notification;

import com.coderaah.medtrack.MedTrackApplication;
import com.coderaah.medtrack.identity.domain.Person;
import com.coderaah.medtrack.identity.domain.UserAccount;
import com.coderaah.medtrack.identity.domain.UserAccountStatus;
import com.coderaah.medtrack.notification.domain.Notification;
import com.coderaah.medtrack.notification.domain.NotificationStatus;
import com.coderaah.medtrack.notification.domain.NotificationType;
import com.coderaah.medtrack.notification.dto.NotificationResponse;
import com.coderaah.medtrack.notification.exception.NotificationNotFoundException;
import com.coderaah.medtrack.notification.repository.NotificationRepository;
import com.coderaah.medtrack.notification.service.NotificationService;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.transaction.support.TransactionTemplate;

import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.*;

import static org.junit.jupiter.api.Assertions.*;

@Testcontainers
@SpringBootTest(classes = MedTrackApplication.class)
@ActiveProfiles("postgres-test")
class NotificationInboxIT {

    @Container
    static final PostgreSQLContainer<?> postgres =
            new PostgreSQLContainer<>("postgres:16-alpine");

    @DynamicPropertySource
    static void configureDatabase(
            DynamicPropertyRegistry registry) {

        registry.add(
                "spring.datasource.url",
                postgres::getJdbcUrl
        );

        registry.add(
                "spring.datasource.username",
                postgres::getUsername
        );

        registry.add(
                "spring.datasource.password",
                postgres::getPassword
        );
    }

    @Autowired
    private NotificationService notificationService;

    @Autowired
    private NotificationRepository notificationRepository;

    @Autowired
    private TransactionTemplate transactionTemplate;

    @Autowired
    private ObjectMapper objectMapper;

    @PersistenceContext
    private EntityManager entityManager;

    private Long accountA;
    private Long accountB;
    private LocalDateTime now;

    @BeforeEach
    void setUp() {

        now = LocalDateTime.now().withNano(0);

        accountA = createAccount("Account A");
        accountB = createAccount("Account B");
    }

    // Create a synthetic account
    private Long createAccount(String name) {

        return transactionTemplate.execute(status -> {

            Person person = new Person(
                    name,
                    "Test",
                    null,
                    null
            );

            entityManager.persist(person);

            UserAccount account = new UserAccount(
                    person,
                    UUID.randomUUID() + "@example.test",
                    "synthetic-password-hash",
                    UserAccountStatus.ACTIVE
            );

            entityManager.persist(account);

            return account.getId();
        });
    }

    // Create a synthetic notification
    private Long createNotification(
            Long accountId,
            NotificationStatus status,
            LocalDateTime sentAt,
            LocalDateTime scheduledFor) {

        return transactionTemplate.execute(transaction -> {

            UserAccount account = entityManager.getReference(
                    UserAccount.class,
                    accountId
            );

            Notification notification = new Notification(
                    account,
                    NotificationType.GENERAL,
                    "Test notification",
                    "Synthetic inbox message",
                    status
            );

            notification.setSentAt(sentAt);
            notification.setScheduledFor(scheduledFor);

            if (status == NotificationStatus.READ) {
                notification.setReadAt(sentAt.plusMinutes(5));
            }

            return notificationRepository
                    .save(notification)
                    .getId();
        });
    }

    // TEST 1: Account scoping and visibility

    @Test
    void shouldReturnOnlyOwnedVisibleNotifications() {

        Long sentId = createNotification(
                accountA,
                NotificationStatus.SENT,
                now.minusHours(2),
                null
        );

        Long readId = createNotification(
                accountA,
                NotificationStatus.READ,
                now.minusHours(1),
                null
        );

        createNotification(
                accountB,
                NotificationStatus.SENT,
                now.minusHours(1),
                null
        );

        createNotification(
                accountA,
                NotificationStatus.PENDING,
                null,
                null
        );

        createNotification(
                accountA,
                NotificationStatus.FAILED,
                now.minusHours(1),
                null
        );

        createNotification(
                accountA,
                NotificationStatus.SENT,
                null,
                null
        );

        createNotification(
                accountA,
                NotificationStatus.SENT,
                now.plusDays(1),
                null
        );

        createNotification(
                accountA,
                NotificationStatus.SENT,
                now.minusHours(1),
                now.plusDays(1)
        );

        Page<NotificationResponse> result =
                notificationService.getUserNotifications(
                        accountA, 0, 100
                );

        List<Long> returnedIds = result.getContent()
                .stream()
                .map(NotificationResponse::id)
                .toList();

        assertEquals(2L, result.getTotalElements());

        assertEquals(
                List.of(readId, sentId),
                returnedIds
        );
    }

    // TEST 2: Sorting, tie-breaker and pagination

    @Test
    void shouldReturnNotificationsInStableOrderAndPaginate() {

        Long olderId = createNotification(
                accountA,
                NotificationStatus.SENT,
                now.minusHours(3),
                null
        );

        Long firstId = createNotification(
                accountA,
                NotificationStatus.SENT,
                now.minusHours(1),
                null
        );

        Long secondId = createNotification(
                accountA,
                NotificationStatus.SENT,
                now.minusHours(1),
                null
        );

        Page<NotificationResponse> firstPage =
                notificationService.getUserNotifications(
                        accountA, 0, 2
                );

        Page<NotificationResponse> secondPage =
                notificationService.getUserNotifications(
                        accountA, 1, 2
                );

        assertEquals(
                List.of(secondId, firstId),
                firstPage.getContent()
                        .stream()
                        .map(NotificationResponse::id)
                        .toList()
        );

        assertEquals(
                List.of(olderId),
                secondPage.getContent()
                        .stream()
                        .map(NotificationResponse::id)
                        .toList()
        );

        assertEquals(3L, firstPage.getTotalElements());
        assertEquals(2, firstPage.getTotalPages());
        assertEquals(2, firstPage.getNumberOfElements());
        assertEquals(1, secondPage.getNumberOfElements());
    }

    // TEST 3: Prevent cross-account updates

    @Test
    void shouldRejectMarkingAnotherAccountsNotification() {

        Long notificationId = createNotification(
                accountB,
                NotificationStatus.SENT,
                now.minusHours(1),
                null
        );

        assertThrows(
                NotificationNotFoundException.class,
                () -> notificationService.markAsRead(
                        accountA, notificationId
                )
        );

        Notification saved = notificationRepository
                .findById(notificationId)
                .orElseThrow();

        assertEquals(
                NotificationStatus.SENT,
                saved.getStatus()
        );

        assertNull(saved.getReadAt());
    }

    // TEST 4: Prevent marking invisible notifications

    @Test
    void shouldRejectMarkingInvisibleNotification() {

        Long pendingId = createNotification(
                accountA,
                NotificationStatus.PENDING,
                null,
                null
        );

        Long failedId = createNotification(
                accountA,
                NotificationStatus.FAILED,
                now.minusHours(1),
                null
        );

        Long unsentId = createNotification(
                accountA,
                NotificationStatus.SENT,
                null,
                null
        );

        Long futureId = createNotification(
                accountA,
                NotificationStatus.SENT,
                now.plusDays(1),
                null
        );

        Long scheduledId = createNotification(
                accountA,
                NotificationStatus.SENT,
                now.minusHours(1),
                now.plusDays(1)
        );

        for (Long notificationId : List.of(
                pendingId,
                failedId,
                unsentId,
                futureId,
                scheduledId)) {

            assertThrows(
                    NotificationNotFoundException.class,
                    () -> notificationService.markAsRead(
                            accountA, notificationId
                    )
            );

            Notification saved = notificationRepository
                    .findById(notificationId)
                    .orElseThrow();

            assertNull(saved.getReadAt());

            assertNotEquals(
                    NotificationStatus.READ,
                    saved.getStatus()
            );
        }
    }

    // TEST 5: Persistence and sequential idempotency

    @Test
    void shouldPersistReadStatusAndPreserveReadAt() {

        Long notificationId = createNotification(
                accountA,
                NotificationStatus.SENT,
                now.minusHours(1),
                null
        );

        notificationService.markAsRead(
                accountA, notificationId
        );

        Notification firstSaved = notificationRepository
                .findById(notificationId)
                .orElseThrow();

        assertEquals(
                NotificationStatus.READ,
                firstSaved.getStatus()
        );

        assertNotNull(firstSaved.getReadAt());

        LocalDateTime originalReadAt =
                firstSaved.getReadAt();

        NotificationResponse secondResponse =
                notificationService.markAsRead(
                        accountA, notificationId
                );

        Notification secondSaved = notificationRepository
                .findById(notificationId)
                .orElseThrow();

        assertEquals(
                originalReadAt,
                secondResponse.readAt()
        );

        assertEquals(
                originalReadAt,
                secondSaved.getReadAt()
        );
    }

    // TEST 6: Concurrent requests and pessimistic locking

    @Test
    void shouldPreserveReadAtOnConcurrentRequests()
            throws Exception {

        Long notificationId = createNotification(
                accountA,
                NotificationStatus.SENT,
                now.minusHours(1),
                null
        );

        ExecutorService executor =
                Executors.newFixedThreadPool(2);

        CountDownLatch firstUpdated = new CountDownLatch(1);
        CountDownLatch releaseFirst = new CountDownLatch(1);
        CountDownLatch secondStarted = new CountDownLatch(1);

        try {

            Future<NotificationResponse> firstRequest =
                    executor.submit(() ->
                            transactionTemplate.execute(transaction -> {

                                NotificationResponse response =
                                        notificationService.markAsRead(
                                                accountA,
                                                notificationId
                                        );

                                firstUpdated.countDown();

                                awaitLatch(releaseFirst);

                                return response;
                            })
                    );

            assertTrue(
                    firstUpdated.await(10, TimeUnit.SECONDS)
            );

            Future<NotificationResponse> secondRequest =
                    executor.submit(() -> {

                        secondStarted.countDown();

                        return notificationService.markAsRead(
                                accountA,
                                notificationId
                        );
                    });

            assertTrue(
                    secondStarted.await(10, TimeUnit.SECONDS)
            );

            // Second request should wait while A holds the lock.
            assertThrows(
                    TimeoutException.class,
                    () -> secondRequest.get(
                            300, TimeUnit.MILLISECONDS
                    )
            );

            // Allow the first transaction to commit.
            releaseFirst.countDown();

            NotificationResponse firstResponse =
                    firstRequest.get(20, TimeUnit.SECONDS);

            NotificationResponse secondResponse =
                    secondRequest.get(20, TimeUnit.SECONDS);

            Notification saved = notificationRepository
                    .findById(notificationId)
                    .orElseThrow();

            assertNotNull(firstResponse.readAt());

            assertEquals(
                    NotificationStatus.READ,
                    saved.getStatus()
            );

            assertEquals(
                    secondResponse.readAt(),
                    saved.getReadAt()
            );

            // PostgreSQL timestamps have microsecond precision.
            assertTrue(
                    Duration.between(
                            firstResponse.readAt(),
                            saved.getReadAt()
                    ).abs().compareTo(
                            Duration.ofNanos(1000)
                    ) <= 0
            );

        } finally {

            releaseFirst.countDown();
            executor.shutdownNow();
        }
    }

    private void awaitLatch(CountDownLatch latch) {

        try {

            if (!latch.await(10, TimeUnit.SECONDS)) {
                throw new IllegalStateException(
                        "Timed out waiting for transaction"
                );
            }

        } catch (InterruptedException exception) {

            Thread.currentThread().interrupt();

            throw new IllegalStateException(exception);
        }
    }

    // TEST 7: Verify response DTO fields

    @Test
    void shouldExposeOnlyInboxFields() {

        createNotification(
                accountA,
                NotificationStatus.READ,
                now.minusHours(1),
                null
        );

        NotificationResponse response =
                notificationService.getUserNotifications(
                        accountA, 0, 5
                ).getContent().getFirst();

        JsonNode json = objectMapper.valueToTree(response);

        Set<String> fields = new HashSet<>();

        json.fieldNames().forEachRemaining(fields::add);

        assertEquals(
                Set.of(
                        "id",
                        "type",
                        "title",
                        "message",
                        "status",
                        "sentAt",
                        "readAt"
                ),
                fields
        );
    }
}