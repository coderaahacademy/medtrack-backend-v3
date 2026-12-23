package com.coderaah.medtrack.doctor.controller;

import com.coderaah.medtrack.doctor.dto.AvailabilityRuleResponse;
import com.coderaah.medtrack.doctor.dto.CreateAvailabilityRuleRequest;
import com.coderaah.medtrack.doctor.dto.UpdateAvailabilityRuleRequest;
import com.coderaah.medtrack.doctor.service.DoctorAvailabilityService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/doctors/{doctorId}/availability")
public class DoctorAvailabilityController {
    private final DoctorAvailabilityService service;

    public DoctorAvailabilityController(DoctorAvailabilityService service) {
        this.service = service;
    }

    @GetMapping()
    public ResponseEntity<List<AvailabilityRuleResponse>> getAllAvailabilityRules(
            @PathVariable Long doctorId) {
        return ResponseEntity.ok(service.getAllAvailabilityRules(doctorId));
    }

    @PostMapping()
    public ResponseEntity<AvailabilityRuleResponse> createAvailabilityRule(
            @PathVariable Long doctorId,
            @Valid @RequestBody CreateAvailabilityRuleRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.createAvailabilityRule(doctorId, request));
    }

    @PutMapping("/{ruleId}")
    public ResponseEntity<AvailabilityRuleResponse> updateAvailabilityRule(
            @PathVariable Long doctorId,
            @PathVariable Long ruleId,
            @Valid @RequestBody UpdateAvailabilityRuleRequest request) {
        return ResponseEntity.ok(service.updateAvailabilityRule(doctorId, ruleId, request));
    }

    @DeleteMapping("/{ruleId}")
    public ResponseEntity<Void> deleteAvailabilityRule(
            @PathVariable Long doctorId,
            @PathVariable Long ruleId
    ) {
        service.deleteAvailabilityRule(doctorId, ruleId);
        return ResponseEntity.noContent().build();
    }
}
