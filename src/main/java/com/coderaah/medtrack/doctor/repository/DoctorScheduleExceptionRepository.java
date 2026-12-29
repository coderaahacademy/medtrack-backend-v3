package com.coderaah.medtrack.doctor.repository;

import com.coderaah.medtrack.doctor.domain.DoctorScheduleException;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;

public interface DoctorScheduleExceptionRepository
        extends JpaRepository<DoctorScheduleException, Long> {

    List<DoctorScheduleException> findByDoctor_IdAndStartsAtLessThanAndEndsAtGreaterThan(
            Long doctorId,
            LocalDateTime requestedEnd,
            LocalDateTime requestedStart
    );
}