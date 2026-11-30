package com.coderaah.medtrack.doctor.service;

import com.coderaah.medtrack.doctor.domain.DoctorAvailabilityRule;
import com.coderaah.medtrack.doctor.domain.DoctorProfile;
import com.coderaah.medtrack.doctor.exception.DoctorNotFoundException;
import com.coderaah.medtrack.doctor.exception.InvalidScheduleException;
import com.coderaah.medtrack.doctor.repository.DoctorProfileRepo;
import com.coderaah.medtrack.doctor.repository.DoctorAvailabilityRuleRepo;
import com.coderaah.medtrack.doctor.dto.AvailabilityRuleResponse;
import com.coderaah.medtrack.doctor.dto.CreateAvailabilityRuleRequest;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.time.LocalTime;

@Service
public class DoctorAvailabilityService {
    private final DoctorAvailabilityRuleRepo DoctorAvailabilityRuleRepo;
    private final DoctorProfileRepo DoctorProfileRepo;

    public DoctorAvailabilityService(DoctorAvailabilityRuleRepo ruleRepo, DoctorProfileRepo profileRepo) {
        DoctorAvailabilityRuleRepo = ruleRepo;
        DoctorProfileRepo = profileRepo;
    }

    @Transactional
    public AvailabilityRuleResponse createAvailabilityRule(Long doctorId, CreateAvailabilityRuleRequest request) {
        DoctorProfile doctor = requireDoctor(doctorId);
        validTimeRange(request.startTime(), request.endTime());
        DoctorAvailabilityRule rule = new DoctorAvailabilityRule();
        rule.setDoctor(doctor);
        rule.setDayOfWeek(request.dayOfWeek());
        rule.setStartTime(request.startTime());
        rule.setEndTime(request.endTime());
        DoctorAvailabilityRule savedRule = DoctorAvailabilityRuleRepo.save(rule);
        return getResponse(savedRule);
    }

    private DoctorProfile requireDoctor(Long doctorId) {
        return DoctorProfileRepo.findById(doctorId).orElseThrow(() -> new DoctorNotFoundException(doctorId));
    }
    private AvailabilityRuleResponse getResponse(DoctorAvailabilityRule rule) {
        return new AvailabilityRuleResponse(rule.getId(),rule.getDoctor().getId(),rule.getDayOfWeek(),rule.getStartTime(),rule.getEndTime(),rule.isActive());
    }
    private void validTimeRange(LocalTime startTime, LocalTime endTime) {
        if(!startTime.isBefore(endTime)) {
            throw new InvalidScheduleException();
        }
        }
    private void checkNoOverlap(LocalTime startTime, LocalTime endTime , Long ruleId ){

    }
}
