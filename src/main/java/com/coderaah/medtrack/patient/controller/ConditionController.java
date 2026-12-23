package com.coderaah.medtrack.patient.controller;

import com.coderaah.medtrack.patient.domain.PatientConditionStatus;
import com.coderaah.medtrack.patient.dto.ConditionRequest;
import com.coderaah.medtrack.patient.dto.ConditionResponse;
import com.coderaah.medtrack.patient.dto.ConditionStatusRequest;
import com.coderaah.medtrack.patient.dto.ConditionUpdateRequest;
import com.coderaah.medtrack.patient.service.ConditionService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/patients/{patientId}/conditions")
public class ConditionController {

    private final ConditionService conditionService;

    public ConditionController(ConditionService conditionService) {
        this.conditionService = conditionService;
    }

    @PostMapping
    public ResponseEntity<ConditionResponse> createCondition(
            @PathVariable Long patientId,
            @Valid @RequestBody ConditionRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(conditionService.createCondition(patientId, request));
    }

    @GetMapping
    public ResponseEntity<List<ConditionResponse>> getConditions(
            @PathVariable Long patientId,
            @RequestParam(required = false) PatientConditionStatus status) {
        return ResponseEntity.ok(conditionService.getConditions(patientId, status));
    }

    @PutMapping("/{conditionId}")
    public ResponseEntity<ConditionResponse> updateCondition(
            @PathVariable Long patientId,
            @PathVariable Long conditionId,
            @Valid @RequestBody ConditionUpdateRequest request) {
        return ResponseEntity.ok(conditionService.updateCondition(patientId, conditionId, request));
    }

    @PatchMapping("/{conditionId}/status")
    public ResponseEntity<ConditionResponse> changeStatus(
            @PathVariable Long patientId,
            @PathVariable Long conditionId,
            @Valid @RequestBody ConditionStatusRequest request) {
        return ResponseEntity.ok(conditionService.changeStatus(patientId, conditionId, request));
    }
}