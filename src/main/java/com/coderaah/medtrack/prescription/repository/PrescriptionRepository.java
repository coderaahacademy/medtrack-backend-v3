package com.coderaah.medtrack.prescription.repository;

import com.coderaah.medtrack.prescription.domain.Prescription;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PrescriptionRepository extends JpaRepository<Prescription, Long> {

    List<Prescription> findAllByVisit_Id(Long visitId);

    List<Prescription> findAllByVisit_Patient_Id(Long patientId);
}
