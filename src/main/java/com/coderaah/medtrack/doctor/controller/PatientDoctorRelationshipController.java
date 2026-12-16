package com.coderaah.medtrack.doctor.controller;
import com.coderaah.medtrack.doctor.domain.PatientDoctorRelationship;
import com.coderaah.medtrack.doctor.dto.AssignDoctorToPatientRequest;
import com.coderaah.medtrack.doctor.dto.PatientDoctorRelationshipResponse;
import com.coderaah.medtrack.doctor.service.PatientDoctorRelationshipService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
public class PatientDoctorRelationshipController {
    private final PatientDoctorRelationshipService relationshipService;

    public PatientDoctorRelationshipController(PatientDoctorRelationshipService relationshipService) {
        this.relationshipService = relationshipService;
    }
   // assign a doctor to a patient
    @PostMapping("/patients/{patientId}/doctors")
    public PatientDoctorRelationshipResponse assignDoctorToPatient(
            @PathVariable Long patientId,
            @Valid @RequestBody AssignDoctorToPatientRequest request
    ) {
        // Step 1: Call the service to create and save the relationship
        PatientDoctorRelationship relationship =
                relationshipService.assignDoctorToPatient(
                        patientId,
                        request.getDoctorId(),
                        request.getRelationshipType()
                );

        //step 2: Convert the domain object into a response DTO
        //step 3: Return the response to the client
        return new PatientDoctorRelationshipResponse(
                relationship.getId(),
                relationship.getPatient().getId(),
                relationship.getDoctor().getId(),
                relationship.getRelationshipType(),
                relationship.isActive(),
                relationship.getStartedAt(),
                relationship.getEndedAt()
        );
    }
    //-----------------------------------------------------------------
    // second method: retrieve doctors of a patient
    @GetMapping("/patients/{patientId}/doctors")
    public List<PatientDoctorRelationshipResponse> getDoctorsOfPatient(@PathVariable Long patientId){
        // call the Service to retrieve patient-doctor relationships
        List<PatientDoctorRelationship> relationships = relationshipService.getDoctorsOfPatient(patientId);

        // convert entity to response DTOs
        return relationships.stream()
                .map(relationship -> new PatientDoctorRelationshipResponse(
                        relationship.getId(),
                        relationship.getPatient().getId(),
                        relationship.getDoctor().getId(),
                        relationship.getRelationshipType(),
                        relationship.isActive(),
                        relationship.getStartedAt(),
                        relationship.getEndedAt()
                ))
                .toList();
    }

    //-------------------------------------------------------------------
    // third method: retrieve all patients of a doctor
    @GetMapping("/doctors/{doctorId}/patients")
    public List<PatientDoctorRelationshipResponse> getPatientsOfDoctor(@PathVariable Long doctorId){
        // call the Service to retrieve doctor-patient relationships
        List<PatientDoctorRelationship> relationships = relationshipService.getPatientsOfDoctor(doctorId);
        // Convert entities to response DTOs
        return relationships.stream()
                .map(relationship -> new PatientDoctorRelationshipResponse(
                        relationship.getId(),
                        relationship.getPatient().getId(),
                        relationship.getDoctor().getId(),
                        relationship.getRelationshipType(),
                        relationship.isActive(),
                        relationship.getStartedAt(),
                        relationship.getEndedAt()
                ))
                .toList();

    }
    //-------------------------------------------------------------------------
    // fourth method: end the relationship between patient and doctor
    @PatchMapping("/patient-doctor-relationships/{id}/end")
    public PatientDoctorRelationshipResponse endRelationship(@PathVariable Long id){
        // call the service to end the relationship
        PatientDoctorRelationship relationship = relationshipService.endPatientDoctorRelationship(id);

        // convert entity to response DTO
        return new PatientDoctorRelationshipResponse(
                relationship.getId(),
                relationship.getPatient().getId(),
                relationship.getDoctor().getId(),
                relationship.getRelationshipType(),
                relationship.isActive(),
                relationship.getStartedAt(),
                relationship.getEndedAt()

        );
    }
}
