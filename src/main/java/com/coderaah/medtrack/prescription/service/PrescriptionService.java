package com.coderaah.medtrack.prescription.service;

import com.coderaah.medtrack.prescription.domain.Prescription;
import com.coderaah.medtrack.prescription.domain.PrescriptionItem;
import com.coderaah.medtrack.prescription.domain.PrescriptionStatus;
import com.coderaah.medtrack.prescription.domain.PrescriptionStatusHistory;
import com.coderaah.medtrack.prescription.dto.CreatePrescriptionRequest;
import com.coderaah.medtrack.prescription.dto.PrescriptionItemResponse;
import com.coderaah.medtrack.prescription.dto.PrescriptionResponse;
import com.coderaah.medtrack.prescription.dto.PrescriptionStatusHistoryResponse;
import com.coderaah.medtrack.prescription.repository.PrescriptionItemRepository;
import com.coderaah.medtrack.prescription.repository.PrescriptionRepository;
import com.coderaah.medtrack.prescription.repository.PrescriptionStatusHistoryRepository;
import com.coderaah.medtrack.visit.repository.VisitRepository;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class PrescriptionService {

    private final PrescriptionRepository prescriptionRepository;
    private final PrescriptionItemRepository itemRepository;
    private final PrescriptionStatusHistoryRepository historyRepository;
    private final VisitRepository visitRepository;

    public PrescriptionService(
            PrescriptionRepository prescriptionRepository,
            PrescriptionItemRepository itemRepository,
            PrescriptionStatusHistoryRepository historyRepository,
            VisitRepository visitRepository) {
        this.prescriptionRepository = prescriptionRepository;
        this.itemRepository = itemRepository;
        this.historyRepository = historyRepository;
        this.visitRepository = visitRepository;
    }

    @Transactional
    public PrescriptionResponse createDraft(Long visitId, CreatePrescriptionRequest request) {
        var visit = visitRepository.findById(visitId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Visit not found with id: " + visitId));
        var draft = new Prescription(visit, PrescriptionStatus.DRAFT, null, null, request.notes());
        return toResponse(prescriptionRepository.save(draft), List.of());
    }

    @Transactional(readOnly = true)
    public Optional<PrescriptionResponse> getPrescription(Long id) {
        return prescriptionRepository.findById(id)
                .map(prescription -> toResponse(prescription, itemRepository.findAllByPrescription_Id(id)));
    }

    @Transactional(readOnly = true)
    public List<PrescriptionResponse> getVisitPrescriptions(Long visitId) {
        return toResponses(prescriptionRepository.findAllByVisit_Id(visitId));
    }

    @Transactional(readOnly = true)
    public List<PrescriptionResponse> getPatientPrescriptions(Long patientId) {
        return toResponses(prescriptionRepository.findAllByVisit_Patient_Id(patientId));
    }

    private List<PrescriptionResponse> toResponses(List<Prescription> prescriptions) {
        if (prescriptions.isEmpty()) {
            return List.of();
        }

        List<Long> ids = prescriptions.stream().map(Prescription::getId).toList();
        Map<Long, List<PrescriptionItem>> itemsByPrescription = itemRepository
                .findAllByPrescription_IdIn(ids)
                .stream()
                .collect(Collectors.groupingBy(item -> item.getPrescription().getId()));

        return prescriptions.stream()
                .map(prescription -> toResponse(prescription,
                        itemsByPrescription.getOrDefault(prescription.getId(), List.of())))
                .toList();
    }

    private PrescriptionResponse toResponse(Prescription prescription, List<PrescriptionItem> items) {
        return new PrescriptionResponse(
                prescription.getId(),
                prescription.getVisit().getId(),
                prescription.getStatus(),
                prescription.getNotes(),
                prescription.getIssuedAt(),
                prescription.getExpiresAt(),
                items.stream().map(this::toItemResponse).toList());
    }

    @Transactional(readOnly = true)
    public Optional<List<PrescriptionStatusHistoryResponse>> getPrescriptionHistory(Long id) {
        if (!prescriptionRepository.existsById(id)) {
            return Optional.empty();
        }

        return Optional.of(historyRepository
                .findAllByPrescription_IdOrderByChangedAtAscIdAsc(id)
                .stream()
                .map(this::toHistoryResponse)
                .toList());
    }

    private PrescriptionStatusHistoryResponse toHistoryResponse(PrescriptionStatusHistory entry) {
        var actor = entry.getChangedByUser();
        return new PrescriptionStatusHistoryResponse(
                entry.getOldStatus(),
                entry.getNewStatus(),
                entry.getChangedAt(),
                entry.getReason(),
                actor == null ? null : actor.getId());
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
