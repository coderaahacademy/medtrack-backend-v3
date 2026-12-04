package com.coderaah.medtrack.doctor.service;


import com.coderaah.medtrack.doctor.domain.DoctorProfile;
import com.coderaah.medtrack.doctor.domain.DoctorSpecialty;
import com.coderaah.medtrack.doctor.domain.Specialty;
import com.coderaah.medtrack.doctor.repository.DoctorSpecialtyRepository;
import org.springframework.stereotype.Service;

@Service
public class DoctorSpecialtyService {
    // STEP 1:
    // Declare the repository that this service will use.
    private final DoctorSpecialtyRepository doctorSpecialtyRepository;

    // STEP 2:
    // Constructor Injection:
    // Spring provides the repository when creating this service.
    public DoctorSpecialtyService(
            DoctorSpecialtyRepository doctorSpecialtyRepository) {
        this.doctorSpecialtyRepository = doctorSpecialtyRepository;

    }
    // STEP 3:
    // Check whether the specialty is already assigned.
    public boolean isSpecialtyAlreadyAssigned(Long doctorId, Long specialtyId) {

        // Ask the repository whether this assignment exists.
        return doctorSpecialtyRepository.existsByDoctorIdAndSpecialtyId(doctorId, specialtyId);
    }

    // STEP 4:
    // Reject duplicate doctor-specialty assignments.
    public void validateDoctorSpecialtyAssignment(Long doctorId, Long specialtyId) {

        // If the assignment already exists, throw an exception.
        if(isSpecialtyAlreadyAssigned(doctorId, specialtyId)) {
            throw new IllegalArgumentException("This specialty has already been assigned to this doctor");
        }

        }
    // STEP 5:
    // Create and save a doctor-specialty assignment.
    public DoctorSpecialty assignDoctorSpecialty(DoctorProfile doctor, Specialty specialty, boolean primarySpecialty) {

        // check for duplicates before saving
        validateDoctorSpecialtyAssignment(doctor.getId(), specialty.getId());

        // create new doctorSpecialty object
        DoctorSpecialty doctorSpecialtyAssignment = new DoctorSpecialty(doctor, specialty, primarySpecialty);

        // Save the assignment in the database.
        return doctorSpecialtyRepository.save(doctorSpecialtyAssignment);
    }
    }


