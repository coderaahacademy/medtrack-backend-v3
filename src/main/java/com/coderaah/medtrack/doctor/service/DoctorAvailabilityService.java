package com.coderaah.medtrack.doctor.service;

import com.coderaah.medtrack.doctor.dto.AvailabilityRuleResponse;
import com.coderaah.medtrack.doctor.dto.CreateAvailabilityRuleRequest;
import com.coderaah.medtrack.doctor.dto.UpdateAvailabilityRuleRequest;

import java.util.List;

public interface DoctorAvailabilityService {
    public List<AvailabilityRuleResponse> getAllAvailabilityRules(Long doctorId);

    public AvailabilityRuleResponse createAvailabilityRule(Long doctorId, CreateAvailabilityRuleRequest request);

    public AvailabilityRuleResponse updateAvailabilityRule(Long doctorId, Long ruleId, UpdateAvailabilityRuleRequest request);

    public void deleteAvailabilityRule(Long doctorId, Long ruleId);
}
