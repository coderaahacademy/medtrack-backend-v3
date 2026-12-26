package com.coderaah.medtrack.doctor.service;
import com.coderaah.medtrack.doctor.domain.DoctorProfile;
import com.coderaah.medtrack.doctor.domain.DoctorRelationshipType;
import com.coderaah.medtrack.doctor.domain.PatientDoctorRelationship;
import com.coderaah.medtrack.doctor.exception.*;
import com.coderaah.medtrack.doctor.repository.DoctorProfileRepository;
import com.coderaah.medtrack.doctor.repository.PatientDoctorRelationshipRepository;
import com.coderaah.medtrack.patient.domain.PatientProfile;
import com.coderaah.medtrack.patient.exception.PatientNotFoundException;
import com.coderaah.medtrack.patient.repository.PatientProfileRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class PatientDoctorRelationshipService {
    private final PatientDoctorRelationshipRepository relationshipRepository;
    private final DoctorProfileRepository doctorProfileRepository;
    private final PatientProfileRepository patientProfileRepository;

    public PatientDoctorRelationshipService(PatientDoctorRelationshipRepository relationshipRepository,
                                            DoctorProfileRepository doctorProfileRepository,
                                            PatientProfileRepository patientProfileRepository) {
        this.relationshipRepository = relationshipRepository;
        this.doctorProfileRepository = doctorProfileRepository;
        this.patientProfileRepository = patientProfileRepository;
    }

    // first method
    @Transactional
    public PatientDoctorRelationship assignDoctorToPatient(
            Long patientId,
            Long doctorId,
            DoctorRelationshipType relationshipType) {

        //validate relationship type
        if(relationshipType == null){
            throw new InvalidPatientDoctorRelationshipRequestException("Relationship type is required");
        }
        // validate patientId
        if(patientId == null){
            throw new InvalidPatientDoctorRelationshipRequestException("Patient ID is required");
        }

        // validate doctorId
        if(doctorId == null){
            throw new InvalidPatientDoctorRelationshipRequestException("Doctor ID is required");
        }
        //step1: check patient existence
        // Lock the patient row beofre checking and saving the relationship
        PatientProfile patient = patientProfileRepository.findByIdForUpdate(patientId)
                .orElseThrow(() -> new PatientNotFoundException(patientId));
        // step2: check doctor existence
        DoctorProfile doctor = doctorProfileRepository.findById(doctorId)
                .orElseThrow(()-> new DoctorNotFoundException(doctorId));

        // step3: check if the relation between patient and doctor is family type
        if(relationshipType == DoctorRelationshipType.FAMILY_DOCTOR){
            boolean hasFamilyDoctor = relationshipRepository.existsByPatientIdAndRelationshipTypeAndActiveTrue(
                    patientId,
                    DoctorRelationshipType.FAMILY_DOCTOR
            );

            // Step 4: Prevent assigning a second active family doctor
            if (hasFamilyDoctor) {
                throw new FamilyDoctorAlreadyExistsException(
                        "Patient already has an active family doctor"
                );
            }
        }
        // step5: Create a new relationship
        PatientDoctorRelationship relationship =
                new PatientDoctorRelationship(
                        patient,
                        doctor,
                        relationshipType,
                        LocalDateTime.now()
                        );
        // step 6: Save the relationship
        return relationshipRepository.save(relationship);
    }

    // -------------------------------------------------------------------------
    // second method : retrieve all doctors of a patient
    public List<PatientDoctorRelationship> getDoctorsOfPatient(Long patientId){

        // first validate the patientId
        if(patientId == null){
            throw new InvalidPatientDoctorRelationshipRequestException("Patient ID is required");
        }

        // second check if the patient exists
        if(!patientProfileRepository.existsById(patientId)){
            throw new PatientNotFoundException(patientId);
        }
        // third :retrieve patient-doctor relationship
        return relationshipRepository.findByPatientId(patientId);
    }

    //--------------------------------------------------------------------------
    // third method: retrieve all patients of a doctor
    public List<PatientDoctorRelationship> getPatientsOfDoctor(Long doctorId){
        // first validate the doctorId
        if(doctorId == null){
            throw new InvalidPatientDoctorRelationshipRequestException("Doctor ID is required");
        }
        // second check if the doctor exists
        if(!doctorProfileRepository.existsById(doctorId)){
            throw new DoctorNotFoundException(doctorId);
        }
        // third :retrieve doctor-patient relationship
        return relationshipRepository.findByDoctorId(doctorId);
    }

    //-------------------------------------------------------------------------------
    // fourth method: end patient-doctor relationship
    public PatientDoctorRelationship endPatientDoctorRelationship(Long relationshipId){
        // validate relationship ID
        if(relationshipId == null){
            throw new InvalidPatientDoctorRelationshipRequestException("Relationship ID is required");
        }
        // check if the relationship exists
        PatientDoctorRelationship relationship = relationshipRepository.findById(relationshipId)
                .orElseThrow(() -> new PatientDoctorRelationshipNotFoundException(relationshipId));
        // check if the relationship is active
        if(!relationship.isActive()){
            throw new RelationshipAlreadyEndedException("Relationship is already ended");
        }
        // end the relationship
        relationship.setActive(false);
        //record the end date and time
        relationship.setEndedAt(LocalDateTime.now());
        // save and return the updated relationship
        return relationshipRepository.save(relationship);
    }
}
