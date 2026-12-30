package com.coderaah.medtrack.doctor.repository;

import com.coderaah.medtrack.doctor.domain.DoctorSpecialty;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;


// Repository is responsible for accessing the database.
public interface DoctorSpecialtyRepository extends JpaRepository<DoctorSpecialty, Long> {
    // Check whether a doctor already has this specialty.
    // Returns true if the assignment exists.
    // Returns false if it does not exist.
    boolean existsByDoctorIdAndSpecialtyId(long doctorId, long specialtyId);

    // Find all specialties assigned to a specific doctor.
    List<DoctorSpecialty> findByDoctorId(Long doctorId);

    // Check if the doctor already has a primary specialty.
    boolean existsByDoctorIdAndPrimarySpecialtyTrue(Long doctorId);
}
