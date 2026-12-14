package com.coderaah.medtrack.pharmacy.service;

import com.coderaah.medtrack.pharmacy.exception.PharmacyNotFoundException;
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


import com.coderaah.medtrack.medication.repository.MedicationRepository;
import com.coderaah.medtrack.medication.domain.Medication;
import com.coderaah.medtrack.medication.exception.MedicationNotFoundException;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;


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

}
