package com.coderaah.medtrack.doctor.service;


import com.coderaah.medtrack.doctor.domain.DoctorProfile;
import com.coderaah.medtrack.doctor.domain.DoctorScheduleException;
import com.coderaah.medtrack.doctor.dto.CreateScheduleExceptionRequest;
import com.coderaah.medtrack.doctor.dto.ScheduleExceptionResponse;
import com.coderaah.medtrack.doctor.exception.DoctorNotFoundException;
import com.coderaah.medtrack.doctor.exception.InvalidScheduleException;
import com.coderaah.medtrack.doctor.exception.ScheduleExceptionAlreadyStartedException;
import com.coderaah.medtrack.doctor.exception.ScheduleExceptionNotFoundException;
import com.coderaah.medtrack.doctor.repository.DoctorProfileRepository;
import com.coderaah.medtrack.doctor.repository.DoctorScheduleExceptionRepository;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;


@Service
public class DoctorScheduleExceptionServiceImpl implements DoctorScheduleExceptionService {
    private final DoctorProfileRepository doctorProfileRepo;
    private final DoctorScheduleExceptionRepository exceptionRepo;

    public DoctorScheduleExceptionServiceImpl(DoctorProfileRepository doctorProfileRepo, DoctorScheduleExceptionRepository exceptionRepo) {
        this.doctorProfileRepo = doctorProfileRepo;
        this.exceptionRepo = exceptionRepo;
    }

    // -----------------------------------------
    // GET SCHEDULE EXCEPTIONS OF A DOCTOR
    // -----------------------------------------
    @Override
    @Transactional(readOnly = true)
    public List<ScheduleExceptionResponse> getAllScheduleExceptions(Long doctorId) {
        requireDoctor(doctorId);
        List<DoctorScheduleException> exceptions = exceptionRepo.findByDoctor_Id(doctorId);
        return exceptions.stream()
                .map(this::getResponse)
                .toList();
    }

    // -----------------------------------------
    // CREATE SCHEDULE EXCEPTION
    // -----------------------------------------
    @Override
    @Transactional
    public ScheduleExceptionResponse createScheduleException(Long doctorId, CreateScheduleExceptionRequest request) {
        DoctorProfile doctor = requireDoctor(doctorId);
        validateTimeRange(request.startsAt(), request.endsAt());
        DoctorScheduleException scheduleException = new DoctorScheduleException(
                doctor,
                request.startsAt(),
                request.endsAt(),
                request.exceptionType(),
                request.reasonType(),
                request.reason()
        );
        DoctorScheduleException saved = exceptionRepo.save(scheduleException);
        return getResponse(saved);
    }

    // -----------------------------------------
    // CANCEL SCHEDULE EXCEPTION
    // -----------------------------------------
    @Override
    @Transactional
    public void cancelScheduleException(Long doctorId, Long exceptionId) {
        DoctorScheduleException scheduleException = exceptionRepo
                .findByIdAndDoctor_Id(exceptionId, doctorId)
                .orElseThrow(() -> new ScheduleExceptionNotFoundException(exceptionId));
        if (!scheduleException.getStartsAt().isAfter(LocalDateTime.now())) {
            throw new ScheduleExceptionAlreadyStartedException(exceptionId);
        }
        exceptionRepo.delete(scheduleException);
    }

    // -----------------------------------------
    // PRIVATE METHODS
    // -----------------------------------------
    private DoctorProfile requireDoctor(Long doctorId) {
        return doctorProfileRepo.findById(doctorId)
                .orElseThrow(() -> new DoctorNotFoundException(doctorId));
    }

    private ScheduleExceptionResponse getResponse(DoctorScheduleException exception) {
        return new ScheduleExceptionResponse(
                exception.getId(),
                exception.getDoctor().getId(),
                exception.getStartsAt(),
                exception.getEndsAt(),
                exception.getExceptionType(),
                exception.getReasonType(),
                exception.getReason());
    }

    private void validateTimeRange(LocalDateTime startsAt, LocalDateTime endsAt) {
        if (!startsAt.isBefore(endsAt)) {
            throw new InvalidScheduleException();
        }
    }
}
