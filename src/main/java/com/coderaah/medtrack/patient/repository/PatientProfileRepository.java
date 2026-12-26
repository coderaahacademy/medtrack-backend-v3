package com.coderaah.medtrack.patient.repository;

import com.coderaah.medtrack.patient.domain.PatientProfile;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface PatientProfileRepository extends JpaRepository<PatientProfile, Long> {
    Optional<PatientProfile> findByPersonId(Long personId);
    boolean existsByMedicalRecordNumber(String medicalRecordNumber);

    // lock the patient row to prevent concurrent conflicting writes
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM PatientProfile p WHERE p.id = :id")
    Optional<PatientProfile> findByIdForUpdate(@Param("id") Long id);
}