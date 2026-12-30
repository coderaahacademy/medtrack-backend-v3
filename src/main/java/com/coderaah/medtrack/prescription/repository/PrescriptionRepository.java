package com.coderaah.medtrack.prescription.repository;

import com.coderaah.medtrack.prescription.domain.Prescription;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

public interface PrescriptionRepository extends JpaRepository<Prescription, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Prescription> findForUpdateById(Long id);

    List<Prescription> findAllByVisit_Id(Long visitId);

    List<Prescription> findAllByVisit_Patient_Id(Long patientId);
}
