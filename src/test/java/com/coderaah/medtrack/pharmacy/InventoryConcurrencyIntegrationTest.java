
package com.coderaah.medtrack.pharmacy;

import com.coderaah.medtrack.MedTrackApplication;
import com.coderaah.medtrack.medication.domain.DosageForm;
import com.coderaah.medtrack.medication.domain.Medication;
import com.coderaah.medtrack.medication.repository.MedicationRepository;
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

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

import java.util.Optional;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.doAnswer;

@SpringBootTest(classes = MedTrackApplication.class)
class InventoryConcurrencyIntegrationTest {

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

    @PersistenceContext
    private EntityManager entityManager;

    private Long pharmacyId;
    private Long inventoryId;

    @BeforeEach
    void setUp() {
        Pharmacy pharmacy = pharmacyRepository.save(
                new Pharmacy("Concurrency Test Pharmacy", "CONC-TEST-001")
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
    }

    @AfterEach
    void tearDown() {
        inventoryMovementRepository.deleteAll();
        pharmacyInventoryRepository.deleteAll();
        medicationRepository.deleteAll();
        pharmacyRepository.deleteAll();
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

            int successfulRequests = 0;
            int failedRequests = 0;

            try {
                firstRequest.get(20, TimeUnit.SECONDS);
                successfulRequests++;
            } catch (ExecutionException exception) {
                exception.getCause().printStackTrace();
                failedRequests++;
            }

            try {
                secondRequest.get(20, TimeUnit.SECONDS);
                successfulRequests++;
            } catch (ExecutionException exception) {
                exception.getCause().printStackTrace();
                failedRequests++;
            }

            assertEquals(1, successfulRequests);
            assertEquals(1, failedRequests);

        } finally {
            executor.shutdownNow();
        }

        PharmacyInventory updatedInventory =
                pharmacyInventoryRepository.findById(inventoryId)
                        .orElseThrow();

        assertTrue(
                updatedInventory.getQuantityOnHand() == 101
                        || updatedInventory.getQuantityOnHand() == 102
        );

        assertEquals(
                1,
                inventoryMovementRepository
                        .findByInventory_IdOrderByCreatedAtDesc(inventoryId)
                        .size()
        );
    }
}
