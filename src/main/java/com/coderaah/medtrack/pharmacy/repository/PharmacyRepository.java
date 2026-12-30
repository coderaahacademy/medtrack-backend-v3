package com.coderaah.medtrack.pharmacy.repository;

import com.coderaah.medtrack.pharmacy.domain.Pharmacy;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface PharmacyRepository extends JpaRepository<Pharmacy, Long> {

    boolean existsByLicenseNumber(String licenseNumber);
    boolean existsByLicenseNumberAndIdNot(String licenseNumber, Long id);

    // Lock the pharmacy row to prevent concurrent conflicting staff changes
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM Pharmacy p WHERE p.id = :id")
    Optional<Pharmacy> findByIdForUpdate(@Param("id") Long id);
}
