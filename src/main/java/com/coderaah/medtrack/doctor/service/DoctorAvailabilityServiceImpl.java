package com.coderaah.medtrack.doctor.service;

import com.coderaah.medtrack.doctor.domain.DoctorAvailabilityRule;
import com.coderaah.medtrack.doctor.domain.DoctorProfile;
import com.coderaah.medtrack.doctor.dto.UpdateAvailabilityRuleRequest;
import com.coderaah.medtrack.doctor.exception.AvailabilityRuleNotFoundException;
import com.coderaah.medtrack.doctor.exception.DoctorNotFoundException;
import com.coderaah.medtrack.doctor.exception.InvalidScheduleException;
import com.coderaah.medtrack.doctor.exception.ScheduleConflictException;
import com.coderaah.medtrack.doctor.repository.DoctorAvailabilityRuleRepository;
import com.coderaah.medtrack.doctor.dto.AvailabilityRuleResponse;
import com.coderaah.medtrack.doctor.dto.CreateAvailabilityRuleRequest;
import com.coderaah.medtrack.doctor.repository.DoctorProfileRepository;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.stereotype.Service;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.List;

@Service
public class DoctorAvailabilityServiceImpl implements DoctorAvailabilityService {
    private final DoctorAvailabilityRuleRepository ruleRepo;
    private final DoctorProfileRepository doctorProfileRepo;

    public DoctorAvailabilityServiceImpl(DoctorAvailabilityRuleRepository ruleRepo, DoctorProfileRepository doctorProfileRepo) {
        this.ruleRepo = ruleRepo;
        this.doctorProfileRepo = doctorProfileRepo;
    }

    // -----------------------------------------
    // GET AVAILABILITY RULES OF A DOCTOR
    // -----------------------------------------
    @Override
    @Transactional(readOnly = true)
    public List<AvailabilityRuleResponse> getAllAvailabilityRules(Long doctorId) {
        requireDoctor(doctorId);
        List<DoctorAvailabilityRule> rules = ruleRepo.findByDoctor_IdAndActiveTrue(doctorId);
        return rules.stream()
                .map(this::getResponse)
                .toList();
    }

    // -----------------------------------------
    // CREATE RULE
    // -----------------------------------------
    @Override
    @Transactional
    public AvailabilityRuleResponse createAvailabilityRule(Long doctorId, CreateAvailabilityRuleRequest request) {
        DoctorProfile doctor = requireDoctor(doctorId);
        validateTimeRange(request.startTime(), request.endTime());
        checkNoOverlap(doctorId, request.dayOfWeek(), request.startTime(), request.endTime(), null);
        DoctorAvailabilityRule rule = new DoctorAvailabilityRule(doctor, request.dayOfWeek(), request.startTime(), request.endTime());
        return getResponse(ruleRepo.save(rule));
    }

    // -----------------------------------------
    // UPDATE RULE
    // -----------------------------------------
    @Override
    @Transactional
    public AvailabilityRuleResponse updateAvailabilityRule(Long doctorId, Long ruleId, UpdateAvailabilityRuleRequest request) {
        DoctorAvailabilityRule rule = ruleRepo.findByIdAndDoctor_IdAndActiveTrue(ruleId, doctorId)
                .orElseThrow(() -> new AvailabilityRuleNotFoundException(ruleId));
        validateTimeRange(request.startTime(), request.endTime());
        checkNoOverlap(doctorId, request.dayOfWeek(), request.startTime(), request.endTime(), ruleId);
        rule.setDayOfWeek(request.dayOfWeek());
        rule.setStartTime(request.startTime());
        rule.setEndTime(request.endTime());
        return getResponse(ruleRepo.save(rule));
    }

    // -----------------------------------------
    // DELETE RULE
    // -----------------------------------------
    @Override
    @Transactional
    public void deleteAvailabilityRule(Long doctorId, Long ruleId) {
        DoctorAvailabilityRule rule = ruleRepo.findByIdAndDoctor_Id(ruleId, doctorId)
                .orElseThrow(() -> new AvailabilityRuleNotFoundException(ruleId));
        rule.setActive(false);
        ruleRepo.save(rule);
    }

    // -----------------------------------------
    // PRIVATE HELPER METHODS
    // -----------------------------------------
    private DoctorProfile requireDoctor(Long doctorId) {
        return doctorProfileRepo.findById(doctorId)
                .orElseThrow(() -> new DoctorNotFoundException(doctorId));
    }

    private AvailabilityRuleResponse getResponse(DoctorAvailabilityRule rule) {
        return new AvailabilityRuleResponse(rule.getId(), rule.getDoctor().getId(), rule.getDayOfWeek(), rule.getStartTime(), rule.getEndTime(), rule.isActive());
    }

    private void validateTimeRange(LocalTime startTime, LocalTime endTime) {
        if (!startTime.isBefore(endTime)) {
            throw new InvalidScheduleException();
        }
    }

    private void checkNoOverlap(Long doctorId, DayOfWeek day, LocalTime startTime, LocalTime endTime, Long ruleId) {
        if (ruleRepo.existsOverlap(doctorId, day, startTime, endTime, ruleId)) {
            throw new ScheduleConflictException();
        }
    }
}
