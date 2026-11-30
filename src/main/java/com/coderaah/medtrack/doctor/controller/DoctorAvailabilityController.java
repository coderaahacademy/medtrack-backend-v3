package com.coderaah.medtrack.doctor.controller;

import com.coderaah.medtrack.doctor.domain.DoctorAvailabilityRule;
import com.coderaah.medtrack.doctor.dto.AvailabilityRuleResponse;
import com.coderaah.medtrack.doctor.dto.CreateAvailabilityRuleRequest;
import com.coderaah.medtrack.doctor.service.DoctorAvailabilityService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/doctors/{doctorId}/availability")
public class DoctorAvailabilityController {
    private final DoctorAvailabilityService doctorAvailabilityService;
    public DoctorAvailabilityController(DoctorAvailabilityService doctorAvailabilityService) {
        this.doctorAvailabilityService = doctorAvailabilityService;
    }
    PostMapping
        public ResponseEntity<AvailabilityRuleResponse> createRule
                (@PathVariable("doctorId") Long doctorId,@Valid @RequestBody CreateAvailabilityRuleRequest request){
            return ResponseEntity.status(HttpStatus.CREATED)
                    .body(doctorAvailabilityService.createAvailabilityRule(doctorId,request));
        }
}
