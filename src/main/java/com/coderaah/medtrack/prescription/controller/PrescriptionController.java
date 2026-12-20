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
@RequestMapping("/api/prescriptions")
public class PrescriptionController {

    private final PrescriptionService prescriptionService;

    public PrescriptionController(PrescriptionService prescriptionService) {
        this.prescriptionService = prescriptionService;
    }

    @GetMapping("/{id}")
    public ResponseEntity<PrescriptionResponse> getPrescription(@PathVariable("id") Long id) {
        return ResponseEntity.of(prescriptionService.getPrescription(id));
    }

    @GetMapping("/{id}/history")
    public ResponseEntity<List<PrescriptionStatusHistoryResponse>> getPrescriptionHistory(
            @PathVariable("id") Long id) {
        return ResponseEntity.of(prescriptionService.getPrescriptionHistory(id));
    }
}
