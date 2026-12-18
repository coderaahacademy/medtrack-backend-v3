package com.coderaah.medtrack.pharmacy.service;

import com.coderaah.medtrack.pharmacy.exception.InvalidInventoryException;
import com.coderaah.medtrack.pharmacy.exception.PharmacyNotFoundException;
import com.coderaah.medtrack.pharmacy.exception.InventoryNotFoundException;
import com.coderaah.medtrack.pharmacy.exception.InventoryAlreadyExistsException;
import com.coderaah.medtrack.pharmacy.repository.PharmacyInventoryRepository;
import com.coderaah.medtrack.pharmacy.repository.InventoryMovementRepository;
import com.coderaah.medtrack.pharmacy.repository.PharmacyRepository;
import com.coderaah.medtrack.pharmacy.domain.Pharmacy;
import com.coderaah.medtrack.pharmacy.domain.PharmacyInventory;
import com.coderaah.medtrack.pharmacy.domain.InventoryMovement;
import com.coderaah.medtrack.pharmacy.domain.InventoryMovementType;
import com.coderaah.medtrack.pharmacy.dto.AddInventoryRequest;
import com.coderaah.medtrack.pharmacy.dto.InventoryResponse;
import com.coderaah.medtrack.pharmacy.dto.UpdateReorderLevelRequest;


import com.coderaah.medtrack.medication.repository.MedicationRepository;
import com.coderaah.medtrack.medication.domain.Medication;
import com.coderaah.medtrack.medication.exception.MedicationNotFoundException;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;


@Service
public class InventoryService {

    private final PharmacyInventoryRepository pharmacyInventoryRepository;
    private final InventoryMovementRepository inventoryMovementRepository;
    private final PharmacyRepository pharmacyRepository;
    private final MedicationRepository medicationRepository;

    public InventoryService(
            PharmacyInventoryRepository pharmacyInventoryRepository,
            InventoryMovementRepository inventoryMovementRepository,
            PharmacyRepository pharmacyRepository,
            MedicationRepository medicationRepository
    ) {
        this.pharmacyInventoryRepository = pharmacyInventoryRepository;
        this.inventoryMovementRepository = inventoryMovementRepository;
        this.pharmacyRepository = pharmacyRepository;
        this.medicationRepository = medicationRepository;
    }

    private Pharmacy getPharmacyOrThrow(Long pharmacyId) {
        return pharmacyRepository.findById(pharmacyId)
                .orElseThrow(() -> new PharmacyNotFoundException(pharmacyId));
    }

    private Medication getMedicationOrThrow(Long medicationId) {
        return medicationRepository.findById(medicationId)
                .orElseThrow(() -> new MedicationNotFoundException(medicationId));
    }

    private void checkInventoryDoesNotExist(Long pharmacyId, Long medicationId) {

        if (pharmacyInventoryRepository
                .existsByPharmacy_IdAndMedication_Id(pharmacyId, medicationId)) {

            throw new InventoryAlreadyExistsException(pharmacyId, medicationId);

        }
    }

    @Transactional
    public InventoryResponse addInventory(Long pharmacyId, AddInventoryRequest request){

        if (request.getQuantityOnHand() == null ||
                request.getQuantityOnHand() < 0) {

            throw new InvalidInventoryException(
                    "Quantity on hand cannot be null or negative"
            );
        }

        if (request.getReorderLevel() != null && request.getReorderLevel() < 0) {
            throw new InvalidInventoryException("Reorder level cannot be negative");
        }

        Pharmacy pharmacy = getPharmacyOrThrow(pharmacyId);
        Medication medication = getMedicationOrThrow(request.getMedicationId());
        checkInventoryDoesNotExist(pharmacyId, medication.getId());

        PharmacyInventory inventory = new PharmacyInventory(
                pharmacy,
                medication,
                request.getQuantityOnHand(),
                0,
                request.getReorderLevel()
        );
        PharmacyInventory savedInventory =
                pharmacyInventoryRepository.save(inventory);

        InventoryMovement movement = new InventoryMovement(
                savedInventory,
                InventoryMovementType.RESTOCK,
                request.getQuantityOnHand(),
                0
        );

        if (request.getQuantityOnHand() > 0) {
            inventoryMovementRepository.save(movement);
        }

        return toResponse(savedInventory);
    }

    private InventoryResponse toResponse(PharmacyInventory inventory) {
        return new InventoryResponse(
                inventory.getId(),
                inventory.getPharmacy().getId(),
                inventory.getMedication().getId(),
                inventory.getQuantityOnHand(),
                inventory.getQuantityReserved(),
                inventory.getQuantityOnHand() -  inventory.getQuantityReserved(),
                inventory.getReorderLevel(),
                inventory.getCreatedAt(),
                inventory.getUpdatedAt()
        );
    }

    @Transactional(readOnly = true)
    public List<InventoryResponse> getAllInventory(Long pharmacyId) {

        getPharmacyOrThrow(pharmacyId);

        List<PharmacyInventory> inventories =
                pharmacyInventoryRepository.findByPharmacy_Id(pharmacyId);

        return inventories.stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public InventoryResponse getInventoryById(Long pharmacyId, Long inventoryId) {

        getPharmacyOrThrow(pharmacyId);

        PharmacyInventory inventory = pharmacyInventoryRepository
                .findByIdAndPharmacy_Id(inventoryId, pharmacyId)
                .orElseThrow(() -> new InventoryNotFoundException(inventoryId));

        return toResponse(inventory);
    }

    @Transactional(readOnly = true)

    public List<InventoryResponse> getLowStockInventory(Long pharmacyId) {

        getPharmacyOrThrow(pharmacyId);

        List<PharmacyInventory> inventories =
                pharmacyInventoryRepository.findLowStockByPharmacyId(pharmacyId);

        return inventories.stream()
                .map(this::toResponse)
                .toList();

    }

    @Transactional
    public InventoryResponse updateReorderLevel(
            Long pharmacyId,
            Long inventoryId,
            UpdateReorderLevelRequest request
    ) {
        if (request == null || request.getReorderLevel() == null
        || request.getReorderLevel() < 0) {
            throw new InvalidInventoryException(
                    "Reorder level cannot be null or negative"
            );
        }
        getPharmacyOrThrow(pharmacyId);

        PharmacyInventory inventory = pharmacyInventoryRepository
                .findByIdAndPharmacy_Id(inventoryId, pharmacyId)
                .orElseThrow(() -> new InventoryNotFoundException(inventoryId));

        inventory.setReorderLevel(request.getReorderLevel());

        PharmacyInventory savedInventory =
                pharmacyInventoryRepository.save(inventory);

        return toResponse(savedInventory);

    }

}
