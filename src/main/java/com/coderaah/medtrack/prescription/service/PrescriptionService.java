package com.coderaah.medtrack.prescription.service;

import com.coderaah.medtrack.prescription.domain.PrescriptionItem;
import com.coderaah.medtrack.prescription.dto.PrescriptionItemResponse;
import com.coderaah.medtrack.prescription.dto.PrescriptionResponse;
import com.coderaah.medtrack.prescription.repository.PrescriptionItemRepository;
import com.coderaah.medtrack.prescription.repository.PrescriptionRepository;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PrescriptionService {

    private final PrescriptionRepository prescriptionRepository;
    private final PrescriptionItemRepository itemRepository;

    public PrescriptionService(
            PrescriptionRepository prescriptionRepository,
            PrescriptionItemRepository itemRepository) {
        this.prescriptionRepository = prescriptionRepository;
        this.itemRepository = itemRepository;
    }

    @Transactional(readOnly = true)
    public Optional<PrescriptionResponse> getPrescription(Long id) {
        return prescriptionRepository.findById(id).map(prescription -> {
            List<PrescriptionItemResponse> items = itemRepository
                    .findAllByPrescription_Id(prescription.getId())
                    .stream()
                    .map(this::toItemResponse)
                    .toList();

            return new PrescriptionResponse(
                    prescription.getId(),
                    prescription.getVisit().getId(),
                    prescription.getStatus(),
                    prescription.getNotes(),
                    prescription.getIssuedAt(),
                    prescription.getExpiresAt(),
                    items);
        });
    }

    private PrescriptionItemResponse toItemResponse(PrescriptionItem item) {
        return new PrescriptionItemResponse(
                item.getId(),
                item.getMedication().getId(),
                item.getDosage(),
                item.getFrequency(),
                item.getRoute(),
                item.getDurationDays(),
                item.getQuantityPrescribed(),
                item.getInstructions());
    }
}
