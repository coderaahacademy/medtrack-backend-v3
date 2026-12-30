package com.coderaah.medtrack.doctor.repository;
import com.coderaah.medtrack.doctor.domain.DoctorRelationshipType;
import com.coderaah.medtrack.doctor.domain.PatientDoctorRelationship;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface PatientDoctorRelationshipRepository extends JpaRepository<PatientDoctorRelationship, Long> {
    List<PatientDoctorRelationship> findByPatientId(Long patientId);
    List<PatientDoctorRelationship> findByDoctorId(Long doctorId);

    boolean existsByPatientIdAndRelationshipTypeAndActiveTrue(
            Long patientId,
            DoctorRelationshipType RelationshipType
    );
}
