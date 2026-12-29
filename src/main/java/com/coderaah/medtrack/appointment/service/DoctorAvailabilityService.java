package com.coderaah.medtrack.appointment.service;

import java.time.LocalDateTime;

public interface DoctorAvailabilityService {

    boolean isDoctorAvailable(
            Long doctorId,
            LocalDateTime start,
            LocalDateTime end
    );
}