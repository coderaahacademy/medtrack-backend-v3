package com.coderaah.medtrack.doctor.repository;

import com.coderaah.medtrack.doctor.domain.DoctorAvailabilityRule;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
@Repository
public interface DoctorAvailabilityRuleRepo extends JpaRepository<DoctorAvailabilityRule, Long> {
    List<DoctorAvailabilityRule> findByDoctor_IdAndActiveTrue(Long doctorId);
    Optional<DoctorAvailabilityRule> findByIdAndDoctor_Id(Long id,Long doctorId);
    @Query("select ")
    boolean existsByDoctor_IdAndActiveTrue(Long doctorId);
}
