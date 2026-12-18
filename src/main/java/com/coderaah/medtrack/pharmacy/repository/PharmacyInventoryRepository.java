package com.coderaah.medtrack.pharmacy.repository;

import com.coderaah.medtrack.pharmacy.domain.PharmacyInventory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface PharmacyInventoryRepository extends  JpaRepository<PharmacyInventory, Long> {

    boolean existsByPharmacy_IdAndMedication_Id(
            Long pharmacyId,
            Long medicationId
    );

    List<PharmacyInventory> findByPharmacy_Id(Long pharmacyId);

    Optional<PharmacyInventory> findByIdAndPharmacy_Id(
            Long inventoryId,
            Long pharmacyId
    );

    @Query("""
        SELECT inventory
        FROM PharmacyInventory inventory
        WHERE inventory.pharmacy.id = :pharmacyId
          AND inventory.reorderLevel IS NOT NULL
          AND (inventory.quantityOnHand - inventory.quantityReserved)
              <= inventory.reorderLevel
        """)
    List<PharmacyInventory> findLowStockByPharmacyId(
            @Param("pharmacyId") Long pharmacyId
    );
}
