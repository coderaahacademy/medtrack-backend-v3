package com.coderaah.medtrack.prescription.controller;

import com.coderaah.medtrack.prescription.dto.PrescriptionResponse;
import com.coderaah.medtrack.prescription.dto.PrescriptionStatusHistoryResponse;
import com.coderaah.medtrack.prescription.service.PrescriptionService;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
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
