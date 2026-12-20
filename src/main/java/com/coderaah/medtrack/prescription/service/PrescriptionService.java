package com.coderaah.medtrack.prescription.service;

import com.coderaah.medtrack.identity.domain.UserAccount;
import com.coderaah.medtrack.identity.repository.UserAccountRepository;
import com.coderaah.medtrack.medication.domain.Medication;
import com.coderaah.medtrack.medication.exception.MedicationNotFoundException;
import com.coderaah.medtrack.medication.repository.MedicationRepository;
import com.coderaah.medtrack.prescription.domain.Prescription;
import com.coderaah.medtrack.prescription.domain.PrescriptionItem;
import com.coderaah.medtrack.prescription.domain.PrescriptionStatus;
import com.coderaah.medtrack.prescription.domain.PrescriptionStatusHistory;
import com.coderaah.medtrack.prescription.dto.CreatePrescriptionRequest;
import com.coderaah.medtrack.prescription.dto.PrescriptionItemRequest;
import com.coderaah.medtrack.prescription.dto.PrescriptionItemResponse;
import com.coderaah.medtrack.prescription.dto.PrescriptionResponse;
import com.coderaah.medtrack.prescription.dto.PrescriptionStatusHistoryResponse;
import com.coderaah.medtrack.prescription.repository.PrescriptionItemRepository;
import com.coderaah.medtrack.prescription.repository.PrescriptionRepository;
import com.coderaah.medtrack.prescription.repository.PrescriptionStatusHistoryRepository;
import com.coderaah.medtrack.visit.repository.VisitRepository;
import java.time.LocalDate;
import java.time.LocalDateTime;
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
    private final MedicationRepository medicationRepository;
    private final UserAccountRepository userAccountRepository;

    public PrescriptionService(
            PrescriptionRepository prescriptionRepository,
            PrescriptionItemRepository itemRepository,
            PrescriptionStatusHistoryRepository historyRepository,
            VisitRepository visitRepository,
            MedicationRepository medicationRepository,
            UserAccountRepository userAccountRepository) {
        this.prescriptionRepository = prescriptionRepository;
        this.itemRepository = itemRepository;
        this.historyRepository = historyRepository;
        this.visitRepository = visitRepository;
        this.medicationRepository = medicationRepository;
        this.userAccountRepository = userAccountRepository;
    }

    @Transactional
    public PrescriptionResponse createDraft(Long visitId, CreatePrescriptionRequest request) {
        var visit = visitRepository.findById(visitId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Visit not found with id: " + visitId));
        var draft = new Prescription(visit, PrescriptionStatus.DRAFT, null, null, request.notes());
        return toResponse(prescriptionRepository.save(draft), List.of());
    }

    @Transactional
    public PrescriptionItemResponse addItem(Long prescriptionId, PrescriptionItemRequest request) {
        Prescription prescription = requireDraftForUpdate(prescriptionId);
        Medication medication = requireActiveMedication(request.medicationId());
        var item = new PrescriptionItem(
                prescription, medication, request.dosage(), request.frequency(), request.route(),
                request.durationDays(), request.quantityPrescribed(), request.instructions());
        return toItemResponse(itemRepository.save(item));
    }

    @Transactional
    public PrescriptionItemResponse updateItem(Long prescriptionId, Long itemId, PrescriptionItemRequest request) {
        requireDraftForUpdate(prescriptionId);
        PrescriptionItem item = requireItem(prescriptionId, itemId);
        item.setMedication(requireActiveMedication(request.medicationId()));
        item.setDosage(request.dosage());
        item.setFrequency(request.frequency());
        item.setRoute(request.route());
        item.setDurationDays(request.durationDays());
        item.setQuantityPrescribed(request.quantityPrescribed());
        item.setInstructions(request.instructions());
        return toItemResponse(item);
    }

    @Transactional
    public void removeItem(Long prescriptionId, Long itemId) {
        requireDraftForUpdate(prescriptionId);
        itemRepository.delete(requireItem(prescriptionId, itemId));
    }

    @Transactional
    public PrescriptionResponse issue(Long id, LocalDate expiresAt, String actorEmail) {
        Prescription prescription = requireDraftForUpdate(id);
        List<PrescriptionItem> items = itemRepository.findAllByPrescription_Id(id);
        if (items.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Prescription must contain at least one item");
        }

        LocalDateTime issuedAt = LocalDateTime.now();
        LocalDate expiry = expiresAt == null ? prescription.getExpiresAt() : expiresAt;
        if (expiry != null && expiry.isBefore(issuedAt.toLocalDate())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Expiration date cannot precede issue date");
        }

        prescription.setIssuedAt(issuedAt);
        prescription.setExpiresAt(expiry);
        recordTransition(prescription, PrescriptionStatus.ISSUED, issuedAt, null, actorEmail);
        return toResponse(prescription, items);
    }

    @Transactional
    public PrescriptionResponse cancel(Long id, String reason, String actorEmail) {
        Prescription prescription = requirePrescriptionForUpdate(id);
        LocalDateTime cancelledAt = LocalDateTime.now();
        PrescriptionStatus status = effectiveStatus(prescription, cancelledAt.toLocalDate());
        if (status != PrescriptionStatus.DRAFT && status != PrescriptionStatus.ISSUED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Cannot cancel a prescription with status " + status);
        }

        prescription.setCancelledAt(cancelledAt);
        prescription.setCancellationReason(reason);
        recordTransition(prescription, PrescriptionStatus.CANCELLED, cancelledAt, reason, actorEmail);
        return toResponse(prescription, itemRepository.findAllByPrescription_Id(id));
    }

    private void recordTransition(Prescription prescription, PrescriptionStatus newStatus,
            LocalDateTime changedAt, String reason, String actorEmail) {
        UserAccount actor = actorEmail == null ? null : userAccountRepository.findByEmail(actorEmail).orElse(null);
        var history = new PrescriptionStatusHistory(prescription, prescription.getStatus(), newStatus, actor, reason);
        history.setChangedAt(changedAt);
        prescription.setStatus(newStatus);
        historyRepository.save(history);
    }

    private PrescriptionStatus effectiveStatus(Prescription prescription, LocalDate date) {
        LocalDate expiry = prescription.getExpiresAt();
        if (prescription.getStatus() == PrescriptionStatus.ISSUED && expiry != null && expiry.isBefore(date)) {
            return PrescriptionStatus.EXPIRED;
        }
        return prescription.getStatus();
    }

    private Prescription requireDraftForUpdate(Long id) {
        Prescription prescription = requirePrescriptionForUpdate(id);
        if (prescription.getStatus() != PrescriptionStatus.DRAFT) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Prescription must be a draft");
        }
        return prescription;
    }

    private Prescription requirePrescriptionForUpdate(Long id) {
        return prescriptionRepository.findForUpdateById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Prescription not found with id: " + id));
    }

    private PrescriptionItem requireItem(Long prescriptionId, Long itemId) {
        return itemRepository.findByIdAndPrescription_Id(itemId, prescriptionId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Prescription item not found with id: " + itemId));
    }

    private Medication requireActiveMedication(Long id) {
        Medication medication = medicationRepository.findById(id)
                .orElseThrow(() -> new MedicationNotFoundException(id));
        if (!medication.isActive()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Medication must be active");
        }
        return medication;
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
                effectiveStatus(prescription, LocalDate.now()),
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
