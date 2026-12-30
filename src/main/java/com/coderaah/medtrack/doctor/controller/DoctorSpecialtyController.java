package com.coderaah.medtrack.doctor.controller;
import org.springframework.web.bind.annotation.DeleteMapping;
import com.coderaah.medtrack.doctor.domain.DoctorSpecialty;
import com.coderaah.medtrack.doctor.dto.AssignDoctorSpecialtyRequest;
import com.coderaah.medtrack.doctor.dto.DoctorSpecialtyResponse;
import com.coderaah.medtrack.doctor.service.DoctorSpecialtyService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/doctors/{doctorId}/specialties")
public class DoctorSpecialtyController {
    private final DoctorSpecialtyService doctorSpecialtyService;

    public DoctorSpecialtyController(DoctorSpecialtyService doctorSpecialtyService) {
        this.doctorSpecialtyService = doctorSpecialtyService;
    }

    //receive a post request
    @PostMapping
    public DoctorSpecialtyResponse assignSpecialty(
            @PathVariable Long doctorId,
            @Valid @RequestBody AssignDoctorSpecialtyRequest request) {
        // STEP 1: Ask the service to assign the specialty.
        DoctorSpecialty assignment =
                doctorSpecialtyService.assignDoctorSpecialty(
                        doctorId,
                        request.getSpecialtyId(),
                        request.isPrimarySpecialty()
                );
        // STEP 2: Convert the saved entity to a response DTO.
        return new DoctorSpecialtyResponse(
                assignment.getId(),
                assignment.getDoctor().getId(),
                assignment.getSpecialty().getId(),
                assignment.isPrimarySpecialty()
        );

    }

//    --------------------------------------------------
    // get all specialties of a doctor
    @GetMapping
    public List<DoctorSpecialtyResponse> getDoctorSpecialties(
            @PathVariable Long doctorId) {

        // STEP 1: Get the doctor's specialty assignments.
        List<DoctorSpecialty> assignments =
                doctorSpecialtyService.getDoctorSpecialties(doctorId);

        // STEP 2: Convert each entity into a response DTO.
        return assignments.stream()
                .map(assignment -> new DoctorSpecialtyResponse(
                        assignment.getId(),
                        assignment.getDoctor().getId(),
                        assignment.getSpecialty().getId(),
                        assignment.isPrimarySpecialty()
                ))
                .toList();
    }

    //-------------------------------------------------------------------------
    // Remove an existing specialty assignment from a doctor.
    @DeleteMapping("/{assignmentId}")
    public void deleteDoctorSpecialty(
            @PathVariable Long assignmentId,
            @PathVariable Long doctorId) {
        // Ask the service to remove the assignment by its ID.
        doctorSpecialtyService.removeDoctorSpecialty(doctorId, assignmentId);
    }
}
