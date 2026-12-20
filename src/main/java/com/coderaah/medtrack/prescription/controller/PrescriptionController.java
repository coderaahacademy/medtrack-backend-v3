package com.coderaah.medtrack.prescription.controller;

import com.coderaah.medtrack.prescription.dto.CreatePrescriptionRequest;
import com.coderaah.medtrack.prescription.dto.PrescriptionItemRequest;
import com.coderaah.medtrack.prescription.dto.PrescriptionItemResponse;
import com.coderaah.medtrack.prescription.dto.PrescriptionResponse;
import com.coderaah.medtrack.prescription.dto.PrescriptionStatusHistoryResponse;
import com.coderaah.medtrack.prescription.service.PrescriptionService;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class PrescriptionController {

    private final PrescriptionService prescriptionService;

    public PrescriptionController(PrescriptionService prescriptionService) {
        this.prescriptionService = prescriptionService;
    }

    @GetMapping("/prescriptions/{id}")
    public ResponseEntity<PrescriptionResponse> getPrescription(@PathVariable("id") Long id) {
        return ResponseEntity.of(prescriptionService.getPrescription(id));
    }

    @PostMapping("/visits/{visitId}/prescriptions")
    public ResponseEntity<PrescriptionResponse> createDraft(
            @PathVariable Long visitId, @RequestBody(required = false) CreatePrescriptionRequest request) {
        var response = prescriptionService.createDraft(visitId,
                request == null ? new CreatePrescriptionRequest(null) : request);
        return ResponseEntity.created(URI.create("/api/prescriptions/" + response.id())).body(response);
    }

    @PostMapping("/prescriptions/{id}/items")
    @ResponseStatus(HttpStatus.CREATED)
    public PrescriptionItemResponse addItem(@PathVariable Long id, @Valid @RequestBody PrescriptionItemRequest request) {
        return prescriptionService.addItem(id, request);
    }

    @PutMapping("/prescriptions/{id}/items/{itemId}")
    public PrescriptionItemResponse updateItem(
            @PathVariable Long id, @PathVariable Long itemId, @Valid @RequestBody PrescriptionItemRequest request) {
        return prescriptionService.updateItem(id, itemId, request);
    }

    @DeleteMapping("/prescriptions/{id}/items/{itemId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeItem(@PathVariable Long id, @PathVariable Long itemId) {
        prescriptionService.removeItem(id, itemId);
    }

    @GetMapping("/visits/{visitId}/prescriptions")
    public List<PrescriptionResponse> getVisitPrescriptions(@PathVariable Long visitId) {
        return prescriptionService.getVisitPrescriptions(visitId);
    }

    @GetMapping("/patients/{patientId}/prescriptions")
    public List<PrescriptionResponse> getPatientPrescriptions(@PathVariable Long patientId) {
        return prescriptionService.getPatientPrescriptions(patientId);
    }

    @GetMapping("/prescriptions/{id}/history")
    public ResponseEntity<List<PrescriptionStatusHistoryResponse>> getPrescriptionHistory(
            @PathVariable("id") Long id) {
        return ResponseEntity.of(prescriptionService.getPrescriptionHistory(id));
    }
}
