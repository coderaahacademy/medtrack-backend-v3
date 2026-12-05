package com.coderaah.medtrack.pharmacy.repository;

import com.coderaah.medtrack.pharmacy.domain.PharmacyInventory;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PharmacyInventoryRepository extends  JpaRepository<PharmacyInventory, Long> {
}
