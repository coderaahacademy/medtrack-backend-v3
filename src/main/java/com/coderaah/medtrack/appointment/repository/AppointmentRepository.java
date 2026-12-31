package com.coderaah.medtrack.appointment.repository;

import com.coderaah.medtrack.appointment.domain.Appointment;

import com.coderaah.medtrack.appointment.domain.AppointmentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface AppointmentRepository extends JpaRepository<Appointment, Long> {

    List<Appointment> findByDoctor_Id(Long doctorId);
    List<Appointment> findByPatient_Id(Long patientId);

    List<Appointment> findByDoctor_IdAndScheduledStartGreaterThanEqualAndScheduledStartLessThan(
            Long doctorId,
            LocalDateTime startOfDay,
            LocalDateTime startOfNextDay
    );


    @Query("""
    SELECT CASE WHEN COUNT(a) > 0 THEN true ELSE false END
    FROM Appointment a
    WHERE a.doctor.id = :doctorId
      AND a.status IN :statuses
      AND a.scheduledStart < :newEnd
      AND a.scheduledEnd > :newStart
    """)
    boolean existsOverlappingAppointment(
            @Param("doctorId") Long doctorId,
            @Param("newStart") LocalDateTime newStart,
            @Param("newEnd") LocalDateTime newEnd,
            @Param("statuses") List<AppointmentStatus> statuses
    );





}
