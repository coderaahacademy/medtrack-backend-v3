package com.coderaah.medtrack.doctor.repository;

import com.coderaah.medtrack.doctor.domain.DoctorAvailabilityRule;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
@Repository
public interface DoctorAvailabilityRuleRepository extends JpaRepository<DoctorAvailabilityRule, Long> {
    List<DoctorAvailabilityRule> findByDoctor_IdAndActiveTrue(Long doctorId);
    Optional<DoctorAvailabilityRule> findByIdAndDoctor_Id(Long id,Long doctorId);
    @Query("""
            select count(r) > 0 from DoctorAvailabilityRule r
            where r.doctor.id = :doctorId
              and r.dayOfWeek = :dayOfWeek
              and r.active = true
              and r.startTime < :endTime
              and r.endTime > :startTime
              and (:ignoreId is null or r.id <> :ignoreId)
            """)
    boolean existsOverlap(
            @Param("doctorId") Long doctorId,
            @Param("dayOfWeek") DayOfWeek dayOfWeek,
            @Param("startTime") LocalTime startTime,
            @Param("endTime") LocalTime endTime,
            @Param("ignoreId") Long ignoreId);
    Optional<DoctorAvailabilityRule> findByIdAndDoctor_IdAndActiveTrue(
            Long id,
            Long doctorId
    );
}
