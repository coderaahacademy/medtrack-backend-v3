package com.coderaah.medtrack.appointment.service;

import com.coderaah.medtrack.doctor.domain.DoctorAvailabilityRule;
import com.coderaah.medtrack.doctor.domain.DoctorProfile;
import com.coderaah.medtrack.doctor.domain.DoctorScheduleException;
import com.coderaah.medtrack.doctor.domain.ScheduleExceptionType;
import com.coderaah.medtrack.doctor.exception.DoctorNotFoundException;
import com.coderaah.medtrack.doctor.repository.DoctorAvailabilityRuleRepository;
import com.coderaah.medtrack.doctor.repository.DoctorProfileRepository;
import com.coderaah.medtrack.doctor.repository.DoctorScheduleExceptionRepository;
import org.springframework.stereotype.Service;

import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

@Service
public class DoctorAvailabilityServiceImpl
        implements DoctorAvailabilityService {

    private final DoctorProfileRepository doctorProfileRepository;
    private final DoctorAvailabilityRuleRepository availabilityRuleRepository;
    private final DoctorScheduleExceptionRepository doctorScheduleExceptionRepository;

    public DoctorAvailabilityServiceImpl(
            DoctorProfileRepository doctorProfileRepository,
            DoctorAvailabilityRuleRepository availabilityRuleRepository,
            DoctorScheduleExceptionRepository doctorScheduleExceptionRepository
    ) {
        this.doctorProfileRepository = doctorProfileRepository;
        this.availabilityRuleRepository = availabilityRuleRepository;
        this.doctorScheduleExceptionRepository = doctorScheduleExceptionRepository;
    }



    @Override
    public boolean isDoctorAvailable(
            Long doctorId,
            LocalDateTime start,
            LocalDateTime end
    ) {
        DoctorProfile doctor = doctorProfileRepository.findById(doctorId)
                .orElseThrow(() -> new DoctorNotFoundException(doctorId));

        if (!doctor.isActive()) {
            return false;
        }

        DayOfWeek day = start.getDayOfWeek();
        LocalTime requestedStart = start.toLocalTime();
        LocalTime requestedEnd = end.toLocalTime();

        List<DoctorAvailabilityRule> rules =
                availabilityRuleRepository.findByDoctor_IdAndDayOfWeekAndActiveTrue(
                        doctorId,
                        day
                );


        boolean withinWorkingHours = rules.stream()
                .anyMatch(rule ->
                        !requestedStart.isBefore(rule.getStartTime()) &&
                                !requestedEnd.isAfter(rule.getEndTime())
                );



        List<DoctorScheduleException> exceptions =
                doctorScheduleExceptionRepository.findByDoctor_IdAndStartsAtLessThanAndEndsAtGreaterThan(
                        doctorId,
                        end,
                        start
                );

        boolean hasUnavailableException = exceptions.stream()
                .anyMatch(exception ->
                        exception.getExceptionType() == ScheduleExceptionType.UNAVAILABLE
                );

        if (hasUnavailableException) {
            return false;
        }

        boolean hasAvailableOverride = exceptions.stream()
                .anyMatch(exception ->
                        exception.getExceptionType() == ScheduleExceptionType.AVAILABLE_OVERRIDE &&
                                !start.isBefore(exception.getStartsAt()) &&
                                !end.isAfter(exception.getEndsAt())
                );


        if (!withinWorkingHours && !hasAvailableOverride) {
            return false;
        }

        return true;

    }



}