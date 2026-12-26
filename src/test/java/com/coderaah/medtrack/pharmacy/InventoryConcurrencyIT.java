
package com.coderaah.medtrack.pharmacy;

import com.coderaah.medtrack.MedTrackApplication;
import com.coderaah.medtrack.common.exception.GlobalExceptionHandler;
import com.coderaah.medtrack.medication.domain.DosageForm;
import com.coderaah.medtrack.medication.domain.Medication;
import com.coderaah.medtrack.medication.repository.MedicationRepository;
import com.coderaah.medtrack.pharmacy.domain.InventoryMovement;
import com.coderaah.medtrack.pharmacy.domain.Pharmacy;
import com.coderaah.medtrack.pharmacy.domain.PharmacyInventory;
import com.coderaah.medtrack.pharmacy.dto.AdjustInventoryRequest;
import com.coderaah.medtrack.pharmacy.dto.InventoryResponse;
import com.coderaah.medtrack.pharmacy.repository.InventoryMovementRepository;
import com.coderaah.medtrack.pharmacy.repository.PharmacyInventoryRepository;
import com.coderaah.medtrack.pharmacy.repository.PharmacyRepository;
import com.coderaah.medtrack.pharmacy.service.InventoryService;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.doAnswer;

@Testcontainers
@SpringBootTest(classes = MedTrackApplication.class)
@ActiveProfiles("postgres-test")
class InventoryConcurrencyIT {

    @Container
    static final PostgreSQLContainer<?> postgres =
            new PostgreSQLContainer<>("postgres:16-alpine");

    @DynamicPropertySource
    static void configureDatabase(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }

    @Autowired
    private InventoryService inventoryService;

    @Autowired
    private PharmacyInventoryRepository pharmacyInventoryRepository;

    @MockitoSpyBean
    private PharmacyInventoryRepository pharmacyInventoryRepositorySpy;

    @Autowired
    private InventoryMovementRepository inventoryMovementRepository;

    @Autowired
    private PharmacyRepository pharmacyRepository;

    @Autowired
    private MedicationRepository medicationRepository;

    @Autowired
    private GlobalExceptionHandler globalExceptionHandler;

    @PersistenceContext
    private EntityManager entityManager;

    private Long pharmacyId;
    private Long inventoryId;
    private Long medicationId;

    @BeforeEach
    void setUp() {

        Pharmacy pharmacy = pharmacyRepository.save(
                new Pharmacy(
                        "Concurrency Test Pharmacy",
                        "CONC-" + UUID.randomUUID()
                )
        );

        Medication medication = medicationRepository.save(
                new Medication(
                        "Test Medication",
                        "Test Brand",
                        "500",
                        "mg",
                        DosageForm.TABLET,
                        "Test Manufacturer"
                )
        );

        PharmacyInventory inventory = pharmacyInventoryRepository.save(
                new PharmacyInventory(
                        pharmacy,
                        medication,
                        100,
                        0,
                        10
                )
        );

        pharmacyId = pharmacy.getId();
        inventoryId = inventory.getId();
        medicationId = medication.getId();
    }

    @Test
    void shouldRollbackMovementWhenConcurrentInventoryUpdateFails()
            throws Exception {

        CyclicBarrier barrier = new CyclicBarrier(2);

        doAnswer(invocation -> {
            Optional<PharmacyInventory> result =
                    entityManager.createQuery(
                                    """
                                    SELECT inventory
                                    FROM PharmacyInventory inventory
                                    WHERE inventory.id = :inventoryId
                                      AND inventory.pharmacy.id = :pharmacyId
                                    """,
                                    PharmacyInventory.class
                            )
                            .setParameter("inventoryId", inventoryId)
                            .setParameter("pharmacyId", pharmacyId)
                            .getResultStream()
                            .findFirst();

            barrier.await(10, TimeUnit.SECONDS);

            return result;
        }).when(pharmacyInventoryRepositorySpy)
                .findByIdAndPharmacy_Id(inventoryId, pharmacyId);

        ExecutorService executor = Executors.newFixedThreadPool(2);

        InventoryResponse firstResponse = null;
        InventoryResponse secondResponse = null;

        ExecutionException firstFailure = null;
        ExecutionException secondFailure = null;

        try {
            Future<InventoryResponse> firstRequest =
                    executor.submit(() -> {
                        AdjustInventoryRequest request =
                                new AdjustInventoryRequest();

                        request.setQuantityDelta(1);
                        request.setReason("First concurrent adjustment");

                        return inventoryService.adjustInventory(
                                pharmacyId,
                                inventoryId,
                                request
                        );
                    });

            Future<InventoryResponse> secondRequest =
                    executor.submit(() -> {
                        AdjustInventoryRequest request =
                                new AdjustInventoryRequest();

                        request.setQuantityDelta(2);
                        request.setReason("Second concurrent adjustment");

                        return inventoryService.adjustInventory(
                                pharmacyId,
                                inventoryId,
                                request
                        );
                    });

            try {
                firstResponse = firstRequest.get(20, TimeUnit.SECONDS);
            } catch (ExecutionException exception) {
                firstFailure = exception;
            }

            try {
                secondResponse = secondRequest.get(20, TimeUnit.SECONDS);
            } catch (ExecutionException exception) {
                secondFailure = exception;
            }

            assertEquals(
                    1,
                    (firstResponse != null ? 1 : 0)
                            + (secondResponse != null ? 1 : 0)
            );

            assertEquals(
                    1,
                    (firstFailure != null ? 1 : 0)
                            + (secondFailure != null ? 1 : 0)
            );

            ExecutionException failedRequest =
                    firstFailure != null ? firstFailure : secondFailure;

            assertNotNull(failedRequest);

            Throwable cause = failedRequest.getCause();

            assertTrue(
                    cause instanceof OptimisticLockingFailureException,
                    "Expected an optimistic locking conflict, but got: "
                            + cause
            );

        } finally {
            executor.shutdownNow();
        }

        PharmacyInventory updatedInventory =
                pharmacyInventoryRepository.findById(inventoryId)
                        .orElseThrow();

        assertNotNull(firstResponse != null ? firstResponse : secondResponse);

        int expectedDelta;
        String expectedReason;

        if (firstResponse != null) {
            expectedDelta = 1;
            expectedReason = "First concurrent adjustment";
        } else {
            expectedDelta = 2;
            expectedReason = "Second concurrent adjustment";
        }

        assertEquals(100 + expectedDelta, updatedInventory.getQuantityOnHand());

        List<InventoryMovement> movements =
                inventoryMovementRepository
                        .findByInventory_IdOrderByCreatedAtDesc(inventoryId);

        assertEquals(1, movements.size());

        InventoryMovement savedMovement = movements.get(0);

        assertEquals(expectedDelta, savedMovement.getOnHandDelta());
        assertEquals(expectedReason, savedMovement.getReason());
    }

    @Test
    void shouldReturn409ForDuplicatePharmacyLicenseNumber() {

        Pharmacy existingPharmacy = pharmacyRepository.findById(pharmacyId)
                .orElseThrow();

        DataIntegrityViolationException exception = assertThrows(
                DataIntegrityViolationException.class,
                () -> pharmacyRepository.saveAndFlush(
                        new Pharmacy(
                                "Duplicate Pharmacy",
                                existingPharmacy.getLicenseNumber()
                        )
                )
        );

        assertEquals(
                HttpStatus.CONFLICT,
                globalExceptionHandler
                        .handleDataIntegrityViolation(exception)
                        .getStatusCode()
        );
    }

    @Test
    void shouldReturn409ForDuplicateInventoryConstraint() {

        Pharmacy pharmacy = pharmacyRepository.findById(pharmacyId)
                .orElseThrow();

        Medication medication = medicationRepository.findById(medicationId)
                .orElseThrow();

        DataIntegrityViolationException exception = assertThrows(
                DataIntegrityViolationException.class,
                () -> pharmacyInventoryRepository.saveAndFlush(
                        new PharmacyInventory(
                                pharmacy,
                                medication,
                                1,
                                0,
                                0
                        )
                )
        );

        assertEquals(
                HttpStatus.CONFLICT,
                globalExceptionHandler
                        .handleDataIntegrityViolation(exception)
                        .getStatusCode()
        );
    }

    @Test
    void shouldRethrowUnrelatedDatabaseConstraintViolation() {

        DataIntegrityViolationException exception = assertThrows(
                DataIntegrityViolationException.class,
                () -> pharmacyRepository.saveAndFlush(
                        new Pharmacy(
                                null,
                                "NULL-NAME-" + UUID.randomUUID()
                        )
                )
        );

        assertThrows(
                DataIntegrityViolationException.class,
                () -> globalExceptionHandler.handleDataIntegrityViolation(exception)
        );
    }
}
