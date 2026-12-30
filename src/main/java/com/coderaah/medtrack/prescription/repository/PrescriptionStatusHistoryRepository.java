package com.coderaah.medtrack.prescription.repository;

import com.coderaah.medtrack.prescription.domain.PrescriptionStatusHistory;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PrescriptionStatusHistoryRepository
        extends JpaRepository<PrescriptionStatusHistory, Long> {

    List<PrescriptionStatusHistory> findAllByPrescription_IdOrderByChangedAtAscIdAsc(
            Long prescriptionId);
}
