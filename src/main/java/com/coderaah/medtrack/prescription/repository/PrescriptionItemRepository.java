package com.coderaah.medtrack.prescription.repository;

import com.coderaah.medtrack.prescription.domain.PrescriptionItem;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PrescriptionItemRepository extends JpaRepository<PrescriptionItem, Long> {

    List<PrescriptionItem> findAllByPrescription_Id(Long prescriptionId);

    List<PrescriptionItem> findAllByPrescription_IdIn(List<Long> prescriptionIds);

    Optional<PrescriptionItem> findByIdAndPrescription_Id(Long itemId, Long prescriptionId);

    boolean existsByPrescription_Id(Long prescriptionId);
}
