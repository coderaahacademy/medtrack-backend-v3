package com.coderaah.medtrack.doctor.controller;
import com.coderaah.medtrack.doctor.domain.PatientDoctorRelationship;
import com.coderaah.medtrack.doctor.dto.AssignDoctorToPatientRequest;
import com.coderaah.medtrack.doctor.dto.PatientDoctorRelationshipResponse;
import com.coderaah.medtrack.doctor.service.PatientDoctorRelationshipService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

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
}
