package com.coderaah.medtrack.doctor.service;

import com.coderaah.medtrack.doctor.dto.CreateScheduleExceptionRequest;
import com.coderaah.medtrack.doctor.dto.ScheduleExceptionResponse;

import java.util.List;

public interface DoctorScheduleExceptionService {
    ScheduleExceptionResponse createScheduleException(
            Long doctorId , CreateScheduleExceptionRequest request
    );
    List<ScheduleExceptionResponse> getAllScheduleExceptions(Long doctorId);
    void cancelScheduleException(Long doctorId, Long exceptionId);
}
