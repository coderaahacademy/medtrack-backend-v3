package com.coderaah.medtrack.pharmacy;

import com.coderaah.medtrack.pharmacy.exception.InvalidInventoryException;
import com.coderaah.medtrack.pharmacy.exception.InventoryAlreadyExistsException;
import com.coderaah.medtrack.pharmacy.exception.InventoryNotFoundException;
import com.coderaah.medtrack.pharmacy.exception.PharmacyNotFoundException;
import com.coderaah.medtrack.pharmacy.repository.PharmacyInventoryRepository;
import com.coderaah.medtrack.pharmacy.repository.InventoryMovementRepository;
import com.coderaah.medtrack.pharmacy.repository.PharmacyRepository;
import com.coderaah.medtrack.pharmacy.service.InventoryService;
import com.coderaah.medtrack.pharmacy.dto.AddInventoryRequest;
import com.coderaah.medtrack.pharmacy.dto.InventoryResponse;
import com.coderaah.medtrack.pharmacy.dto.UpdateReorderLevelRequest;
import com.coderaah.medtrack.pharmacy.domain.Pharmacy;
import com.coderaah.medtrack.pharmacy.domain.PharmacyInventory;
import com.coderaah.medtrack.pharmacy.domain.InventoryMovement;

import com.coderaah.medtrack.medication.repository.MedicationRepository;
import com.coderaah.medtrack.medication.domain.Medication;
import com.coderaah.medtrack.medication.domain.DosageForm;
import com.coderaah.medtrack.medication.exception.MedicationNotFoundException;

import java.util.Optional;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.any;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;


@ExtendWith(MockitoExtension.class)
public class InventoryServiceTest {

    @Mock
    private PharmacyInventoryRepository pharmacyInventoryRepository;

    @Mock
    private InventoryMovementRepository inventoryMovementRepository;

    @Mock
    private PharmacyRepository pharmacyRepository;

    @Mock
    private MedicationRepository medicationRepository;

    @InjectMocks
    private InventoryService inventoryService;

    private Pharmacy samplePharmacy;
    private Medication sampleMedication;

    @BeforeEach
    void setUp() {

        samplePharmacy = new Pharmacy("Test Pharmacy", "LIC-001");
        samplePharmacy.setId(1L);

        sampleMedication = new Medication(
                "Amoxicillin",
                "Amoxil",
                "500",
                "mg",
                DosageForm.CAPSULE,
                "Pfizer"
        );
        sampleMedication.setId(1L);
    }

    @Test
    void shouldAddMedicationToPharmacyInventory(){
        when(pharmacyRepository.findById(1L))
        .thenReturn(Optional.of(samplePharmacy));

        when(medicationRepository.findById(1L))
        .thenReturn(Optional.of(sampleMedication));

        when(pharmacyInventoryRepository
                .existsByPharmacy_IdAndMedication_Id(1L, 1L))
                .thenReturn(false);

        AddInventoryRequest request = new AddInventoryRequest();
        request.setMedicationId(1L);
        request.setQuantityOnHand(100);
        request.setReorderLevel(10);

        when(pharmacyInventoryRepository.save(any(PharmacyInventory.class)))
        .thenAnswer(invocation -> invocation.getArgument(0));

        InventoryResponse response = inventoryService.addInventory(1L, request);

        assertNotNull(response);

        assertEquals(100, response.quantityOnHand());
        assertEquals(0, response.quantityReserved());
        assertEquals(100, response.availableQuantity());
        assertEquals(10, response.reorderLevel());

        verify(inventoryMovementRepository, times(1))
                .save(any(InventoryMovement.class));
    }

    @Test
    void shouldThrowExceptionWhenMedicationAlreadyExistsInInventory(){

        when(pharmacyRepository.findById(1L))
        .thenReturn(Optional.of(samplePharmacy));

        when(medicationRepository.findById(1L))
        .thenReturn(Optional.of(sampleMedication));

        when(pharmacyInventoryRepository
            .existsByPharmacy_IdAndMedication_Id(1L, 1L))
            .thenReturn(true);

        AddInventoryRequest request = new AddInventoryRequest();
        request.setMedicationId(1L);
        request.setQuantityOnHand(100);
        request.setReorderLevel(10);

        assertThrows(
                InventoryAlreadyExistsException.class,
                () -> inventoryService.addInventory(1L, request)
        );

        verify(pharmacyInventoryRepository, never())
                .save(any(PharmacyInventory.class));

        verify(inventoryMovementRepository, never())
                .save(any(InventoryMovement.class));

    }

    @Test
    void shouldThrowExceptionWhenPharmacyDoesNotExist(){

        when(pharmacyRepository.findById(99L))
        .thenReturn(Optional.empty());

        AddInventoryRequest request = new AddInventoryRequest();
        request.setMedicationId(1L);
        request.setQuantityOnHand(100);
        request.setReorderLevel(10);

        assertThrows(
                PharmacyNotFoundException.class,
                () -> inventoryService.addInventory(99L, request)
        );

        verify(pharmacyInventoryRepository, never())
        .save(any(PharmacyInventory.class));

        verify(inventoryMovementRepository, never())
                .save(any(InventoryMovement.class));

    }

    @Test
    void shouldThrowExceptionWhenMedicationDoesNotExist(){

        when(pharmacyRepository.findById(1L))
        .thenReturn(Optional.of(samplePharmacy));

        when(medicationRepository.findById(99L))
        .thenReturn(Optional.empty());

        AddInventoryRequest request = new AddInventoryRequest();
        request.setMedicationId(99L);
        request.setQuantityOnHand(100);
        request.setReorderLevel(10);

        assertThrows(
                MedicationNotFoundException.class,
                () -> inventoryService.addInventory(1L, request)
        );

        verify(pharmacyInventoryRepository, never())
        .save(any(PharmacyInventory.class));

        verify(inventoryMovementRepository, never())
        .save(any(InventoryMovement.class));

    }

    @Test
    void shouldAddInventoryWithoutMovementWhenInitialQuantityIsZero(){

        when(pharmacyRepository.findById(1L))
        .thenReturn(Optional.of(samplePharmacy));

        when(medicationRepository.findById(1L))
        .thenReturn(Optional.of(sampleMedication));

        when(pharmacyInventoryRepository
                .existsByPharmacy_IdAndMedication_Id(1L, 1L))
        .thenReturn(false);

        AddInventoryRequest request = new AddInventoryRequest();
        request.setMedicationId(1L);
        request.setQuantityOnHand(0);
        request.setReorderLevel(10);

        when(pharmacyInventoryRepository.save(any(PharmacyInventory.class)))
        .thenAnswer(invocation -> invocation.getArgument(0));

        InventoryResponse response = inventoryService.addInventory(1L, request);

        assertNotNull(response);
        assertEquals(0, response.quantityOnHand());
        assertEquals(0, response.quantityReserved());
        assertEquals(0, response.availableQuantity());
        assertEquals(10, response.reorderLevel());

        verify(inventoryMovementRepository, never())
                .save(any(InventoryMovement.class));

    }

    @Test
    void shouldThrowExceptionWhenInitialQuantityIsNegative(){

        AddInventoryRequest request = new AddInventoryRequest();

        request.setMedicationId(1L);
        request.setQuantityOnHand(-10);
        request.setReorderLevel(10);

        assertThrows(
                InvalidInventoryException.class,
                () -> inventoryService.addInventory(1L, request)
        );

        verify(pharmacyInventoryRepository, never())
        .save(any(PharmacyInventory.class));

        verify(inventoryMovementRepository, never())
        .save(any(InventoryMovement.class));

    }

    @Test
    void shouldThrowExceptionWhenReorderLevelIsNegative(){

        AddInventoryRequest request = new AddInventoryRequest();

        request.setMedicationId(1L);
        request.setQuantityOnHand(100);
        request.setReorderLevel(-5);

        assertThrows(
                InvalidInventoryException.class,
                () -> inventoryService.addInventory(1L, request)
        );

        verify(pharmacyInventoryRepository, never())
        .save(any(PharmacyInventory.class));

        verify(inventoryMovementRepository, never())
        .save(any(InventoryMovement.class));

    }

    @Test
    void shouldReturnAllInventoryForPharmacy(){

        when(pharmacyRepository.findById(1L))
                .thenReturn(Optional.of(samplePharmacy));

        PharmacyInventory firstInventory = new PharmacyInventory(
                samplePharmacy,
                sampleMedication,
                100,
                0,
                10
        );

        PharmacyInventory secondInventory = new PharmacyInventory(
                samplePharmacy,
                sampleMedication,
                50,
                5,
                15
        );

        when(pharmacyInventoryRepository.findByPharmacy_Id(1L))
        .thenReturn(List.of(firstInventory, secondInventory));

        List<InventoryResponse> response = inventoryService.getAllInventory(1L);

        assertNotNull(response);
        assertEquals(2, response.size());
        assertEquals(100, response.get(0).quantityOnHand());
        assertEquals(45, response.get(1).availableQuantity());

        verify(pharmacyInventoryRepository, times(1))
        .findByPharmacy_Id(1L);

    }

    @Test
    void shouldReturnInventoryById(){

        when(pharmacyRepository.findById(1L))
        .thenReturn(Optional.of(samplePharmacy));

        PharmacyInventory inventory = new PharmacyInventory(
                samplePharmacy,
                sampleMedication,
                100,
                20,
                10
        );

        when(pharmacyInventoryRepository.findByIdAndPharmacy_Id(10L, 1L))
                .thenReturn(Optional.of(inventory));

        InventoryResponse response =
                inventoryService.getInventoryById(1L, 10L);

        assertNotNull(response);
        assertEquals(100, response.quantityOnHand());
        assertEquals(20, response.quantityReserved());
        assertEquals(80, response.availableQuantity());
        assertEquals(10, response.reorderLevel());

        verify(pharmacyInventoryRepository, times(1))
                .findByIdAndPharmacy_Id(10L, 1L);

    }

    @Test
    void shouldThrowExceptionWhenInventoryDoesNotExist(){

        when(pharmacyRepository.findById(1L))
        .thenReturn(Optional.of(samplePharmacy));

        when(pharmacyInventoryRepository.findByIdAndPharmacy_Id(10L, 1L))
                .thenReturn(Optional.empty());

        assertThrows(
                InventoryNotFoundException.class,
                () -> inventoryService.getInventoryById(1L, 10L)
        );

        verify(pharmacyInventoryRepository, times(1))
        .findByIdAndPharmacy_Id(10L, 1L);

    }

    @Test
    void shouldReturnLowStockInventory(){

        when(pharmacyRepository.findById(1L))
        .thenReturn(Optional.of(samplePharmacy));

        PharmacyInventory inventory = new PharmacyInventory(
                samplePharmacy,
                sampleMedication,
                100,
                85,
                20
        );

        when(pharmacyInventoryRepository.findLowStockByPharmacyId(1L))
        .thenReturn(List.of(inventory));

        List<InventoryResponse> response =
                inventoryService.getLowStockInventory(1L);


        assertNotNull(response);
        assertEquals(1, response.size());
        assertEquals(15, response.get(0).availableQuantity());
        assertEquals(20, response.get(0).reorderLevel());

        verify(pharmacyInventoryRepository, times(1))
                .findLowStockByPharmacyId(1L);
    }

    @Test
    void shouldNotReturnInventoryWhenStockIsAboveReorderLevel(){

        when(pharmacyRepository.findById(1L))
        .thenReturn(Optional.of(samplePharmacy));

        when(pharmacyInventoryRepository.findLowStockByPharmacyId(1L))
        .thenReturn(List.of());

        List<InventoryResponse> response =
                inventoryService.getLowStockInventory(1L);

        assertNotNull(response);
        assertEquals(0, response.size());

    }

    @Test
    void shouldThrowExceptionWhenPharmacyDoesNotExistForLowStock(){

        when(pharmacyRepository.findById(1L))
        .thenReturn(Optional.empty());

        assertThrows(
                PharmacyNotFoundException.class,
                () -> inventoryService.getLowStockInventory(1L));

        verify(pharmacyInventoryRepository, never())
        .findLowStockByPharmacyId(1L);

    }

    @Test
    void shouldUpdateReorderLevel(){
        when(pharmacyRepository.findById(1L))
        .thenReturn(Optional.of(samplePharmacy));

        PharmacyInventory inventory = new PharmacyInventory(
                samplePharmacy,
                sampleMedication,
                100,
                20,
                10
        );

        when(pharmacyInventoryRepository.findByIdAndPharmacy_Id(10L, 1L))
        .thenReturn(Optional.of(inventory));

        UpdateReorderLevelRequest request = new UpdateReorderLevelRequest();
        request.setReorderLevel(30);

        when(pharmacyInventoryRepository.save(any(PharmacyInventory.class)))
        .thenAnswer(i -> i.getArgument(0));

        InventoryResponse response =
                inventoryService.updateReorderLevel(1L, 10L, request);

        assertEquals(30, response.reorderLevel());
        assertEquals(100, response.quantityOnHand());
        assertEquals(20, response.quantityReserved());
        assertEquals(80, response.availableQuantity());

        verify(inventoryMovementRepository, never()).save(any(InventoryMovement.class));
    }

    @Test
    void shouldThrowExceptionWhenPharmacyDoesNotExistForReorderLevelUpdate() {

        when(pharmacyRepository.findById(1L))
                .thenReturn(Optional.empty());

        UpdateReorderLevelRequest request = new UpdateReorderLevelRequest();
        request.setReorderLevel(20);

        assertThrows(
                PharmacyNotFoundException.class,
                () -> inventoryService.updateReorderLevel(1L, 10L, request)
        );

        verify(pharmacyInventoryRepository, never())
                .findByIdAndPharmacy_Id(10L, 1L);
    }

    @Test
    void shouldThrowExceptionWhenInventoryDoesNotExistForReorderLevelUpdate() {

        when(pharmacyRepository.findById(1L))
                .thenReturn(Optional.of(samplePharmacy));

        when(pharmacyInventoryRepository.findByIdAndPharmacy_Id(10L, 1L))
                .thenReturn(Optional.empty());

        UpdateReorderLevelRequest request = new UpdateReorderLevelRequest();
        request.setReorderLevel(20);

        assertThrows(
                InventoryNotFoundException.class,
                () -> inventoryService.updateReorderLevel(
                        1L,
                        10L,
                        request
                )
        );

        verify(pharmacyInventoryRepository, never())
                .save(any(PharmacyInventory.class));

    }

    @Test
    void shouldThrowExceptionWhenReorderLevelRequestIsNull() {

        assertThrows(
                InvalidInventoryException.class,
                () -> inventoryService.updateReorderLevel(
                        1L,
                        10L,
                        null
                )
        );

        verify(pharmacyRepository, never()).findById(1L);
        verify(pharmacyInventoryRepository, never())
                .findByIdAndPharmacy_Id(10L, 1L);
    }

    @Test
    void shouldThrowExceptionWhenReorderLevelIsNull(){

        UpdateReorderLevelRequest request = new UpdateReorderLevelRequest();
        request.setReorderLevel(null);

        assertThrows(
                InvalidInventoryException.class,
                () -> inventoryService.updateReorderLevel(
                        1L,
                        10L,
                        request
                )
        );

        verify(pharmacyRepository, never()).findById(1L);

        verify(pharmacyInventoryRepository, never())
        .findByIdAndPharmacy_Id(10L, 1L);

        verify(pharmacyInventoryRepository, never())
        .save(any(PharmacyInventory.class));
    }

    @Test
    void shouldThrowExceptionWhenReorderLevelIsNegativeDuringUpdate(){

        UpdateReorderLevelRequest request = new UpdateReorderLevelRequest();
        request.setReorderLevel(-1);

        assertThrows(
                InvalidInventoryException.class,
                () -> inventoryService.updateReorderLevel(
                        1L,
                        10L,
                        request
                )
        );

        verify(pharmacyRepository, never()).findById(1L);

        verify(pharmacyInventoryRepository, never())
        .findByIdAndPharmacy_Id(10L, 1L);

        verify(pharmacyInventoryRepository, never())
        .save(any(PharmacyInventory.class));
    }


}
