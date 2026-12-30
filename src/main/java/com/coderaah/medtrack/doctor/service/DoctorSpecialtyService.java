package com.coderaah.medtrack.doctor.service;

import com.coderaah.medtrack.doctor.domain.DoctorProfile;
import com.coderaah.medtrack.doctor.domain.DoctorSpecialty;
import com.coderaah.medtrack.doctor.domain.Specialty;
import com.coderaah.medtrack.doctor.exception.*;
import com.coderaah.medtrack.doctor.repository.DoctorProfileRepository;
import com.coderaah.medtrack.doctor.repository.DoctorSpecialtyRepository;
import org.springframework.stereotype.Service;
import com.coderaah.medtrack.doctor.repository.SpecialtyRepository;
import java.util.List;
import org.springframework.transaction.annotation.Transactional;


@Service
public class DoctorSpecialtyService {
    // STEP 1:
    // Declare the repository that this service will use.
    private final DoctorSpecialtyRepository doctorSpecialtyRepository;
    // Repository used to find and verify doctors in the database.
    private final DoctorProfileRepository doctorProfileRepository;
    // Repository used to find and verify specialties in the database.
    private final SpecialtyRepository specialtyRepository;


    // Constructor Injection:
    // Spring provides the repository when creating this service.
    public DoctorSpecialtyService(
            DoctorSpecialtyRepository doctorSpecialtyRepository,
            DoctorProfileRepository doctorProfileRepository,
            SpecialtyRepository specialtyRepository) {
        this.doctorSpecialtyRepository = doctorSpecialtyRepository;
        this.doctorProfileRepository = doctorProfileRepository;
        this.specialtyRepository = specialtyRepository;

    }

    public DoctorProfile findDoctorById(Long doctorId){
        // Find the doctor by ID in the database.
        // If the doctor does not exist, throw an exception.
        return doctorProfileRepository.findById(doctorId)
                .orElseThrow(() -> new DoctorNotFoundException(doctorId));
    }

    public Specialty findSpecialtyById(Long specialtyId){
        // Search for the specialty by its ID.
        // Throw an exception if the specialty does not exist.
        return specialtyRepository.findById(specialtyId)
                .orElseThrow(() -> new SpecialtyNotFoundException(specialtyId));
    }

    // Check whether the specialty is already assigned.
    public boolean isSpecialtyAlreadyAssigned(Long doctorId, Long specialtyId) {

        // Ask the repository whether this assignment exists.
        return doctorSpecialtyRepository.existsByDoctorIdAndSpecialtyId(doctorId, specialtyId);
    }


    // Reject duplicate doctor-specialty assignments.
    public void validateDoctorSpecialtyAssignment(Long doctorId, Long specialtyId) {

        // If the assignment already exists, throw an exception.
        if(isSpecialtyAlreadyAssigned(doctorId, specialtyId)) {
            throw new DuplicateDoctorSpecialtyException("This specialty has already been assigned to this doctor");
        }

        }
         // Prevent a doctor from having multiple primary specialties.
        public void validatePrimarySpecialty(Long doctorId, boolean primarySpecialty) {

        if(primarySpecialty &&
                doctorSpecialtyRepository.existsByDoctorIdAndPrimarySpecialtyTrue(doctorId)) {
              throw new PrimarySpecialtyAlreadyExistsException("This doctor already has a primary specialty");
           }

        }

    // Create and save a doctor-specialty assignment.
    @Transactional
    public DoctorSpecialty assignDoctorSpecialty(
            Long doctorId,
            Long specialtyId,
            boolean primarySpecialty) {

        // Find the doctor using the provided ID.
        // Lock the doctor row before checking and saving the assignment.
        DoctorProfile doctor = doctorProfileRepository.findByIdForUpdate(doctorId)
                .orElseThrow(() -> new DoctorNotFoundException(doctorId));

        // Find the specialty using the provided ID.
        Specialty specialty = findSpecialtyById(specialtyId);

        // check for duplicates before saving
        validateDoctorSpecialtyAssignment(doctor.getId(), specialty.getId());
        // check if doctor has primary specialty
        validatePrimarySpecialty(doctorId, primarySpecialty);

        // create new doctorSpecialty object
        DoctorSpecialty doctorSpecialtyAssignment = new DoctorSpecialty(doctor, specialty, primarySpecialty);

        // Save the assignment in the database.
        return doctorSpecialtyRepository.save(doctorSpecialtyAssignment);
    }

//---------------------------------------------------------------
    // now get all specialties of a doctor
    public List<DoctorSpecialty> getDoctorSpecialties(Long doctorId){
        // first check if the doctor exists
        findDoctorById(doctorId);
        //Ask the service to retrieve the doctor's specialties.
        return doctorSpecialtyRepository.findByDoctorId(doctorId);
    }

    //---------------------------------------------------------
    // remove a specialty from doctor assignments
    public void removeDoctorSpecialty( Long doctorId, Long assignmentId) {
        // STEP 1: Find the assignment by its ID.
        // Throw an exception if the assignment does not exist.
        DoctorSpecialty assignment = doctorSpecialtyRepository.findById(assignmentId)
                .orElseThrow(() -> new DoctorSpecialtyNotFoundException( assignmentId));

        // STEP 2: Verify that the assignment belongs to this doctor.
        if(!assignment.getDoctor().getId().equals(doctorId)){
            throw new DoctorSpecialtyNotFoundException(assignmentId);
        }

        // STEP 3: Delete the doctor-specialty assignment.
        // This removes the relationship, not the doctor or specialty.
        doctorSpecialtyRepository.delete(assignment);


    }
    }


