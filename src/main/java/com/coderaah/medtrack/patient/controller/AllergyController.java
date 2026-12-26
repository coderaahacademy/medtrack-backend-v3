package com.coderaah.medtrack.patient.controller;

import com.coderaah.medtrack.patient.domain.AllergyStatus;
import com.coderaah.medtrack.patient.dto.AllergyRequest;
import com.coderaah.medtrack.patient.dto.AllergyResponse;
import com.coderaah.medtrack.patient.dto.AllergyStatusRequest;
import com.coderaah.medtrack.patient.dto.AllergyUpdateRequest;
import com.coderaah.medtrack.patient.service.AllergyService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/patients/{patientId}/allergies")

public class AllergyController {
    private final AllergyService allergyService;

    public AllergyController(AllergyService allergyService) {
        this.allergyService = allergyService;
    }

    @PostMapping
    public ResponseEntity<AllergyResponse> createAllergy(
            @PathVariable Long patientId,
            @Valid @RequestBody AllergyRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(allergyService.createAllergy(patientId, request));
    }

    @GetMapping
    public ResponseEntity<List<AllergyResponse>> getAllergies(
            @PathVariable Long patientId,
            @RequestParam(required = false) AllergyStatus status) {
                return  ResponseEntity.ok(allergyService.getAllergies(patientId, status));
            }

    @PutMapping("/{allergyId}")
    public ResponseEntity<AllergyResponse> updateAllergy(
            @PathVariable Long patientId,
            @PathVariable Long allergyId,
            @Valid @RequestBody AllergyUpdateRequest request) {
        return ResponseEntity.ok(allergyService.updateAllergy(patientId, allergyId, request));
    }

    @PatchMapping("/{allergyId}/status")
    public ResponseEntity<AllergyResponse> changeStatus(
            @PathVariable Long patientId,
            @PathVariable Long allergyId,
            @Valid @RequestBody AllergyStatusRequest request) {
        return ResponseEntity.ok(allergyService.changeStatus(patientId, allergyId, request));
    }



}
