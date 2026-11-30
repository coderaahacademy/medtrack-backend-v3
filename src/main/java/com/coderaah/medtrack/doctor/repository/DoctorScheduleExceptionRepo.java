package com.coderaah.medtrack.doctor.repository;

import com.coderaah.medtrack.doctor.domain.DoctorScheduleException;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
@Repository
public interface DoctorScheduleExceptionRepo extends JpaRepository<DoctorScheduleException, Long> {
    List<DoctorScheduleException> findByDoctor_Id(Long doctorId);
}
