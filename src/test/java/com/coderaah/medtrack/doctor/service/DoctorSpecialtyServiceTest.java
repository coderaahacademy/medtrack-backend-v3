
package com.coderaah.medtrack.doctor.service;

import com.coderaah.medtrack.doctor.domain.DoctorProfile;
import com.coderaah.medtrack.doctor.domain.DoctorSpecialty;
import com.coderaah.medtrack.doctor.domain.Specialty;
import com.coderaah.medtrack.doctor.exception.*;
import com.coderaah.medtrack.doctor.repository.DoctorProfileRepository;
import com.coderaah.medtrack.doctor.repository.DoctorSpecialtyRepository;
import com.coderaah.medtrack.doctor.repository.SpecialtyRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import java.util.List;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.never;

@ExtendWith(MockitoExtension.class)
public class DoctorSpecialtyServiceTest {

    // STEP 1:
    // Create a fake DoctorSpecialtyRepository.
    // This allows us to test without connecting to a real database.
    @Mock
    private DoctorSpecialtyRepository doctorSpecialtyRepository;

    // Create a fake DoctorProfileRepository.
    // We use it to simulate finding a doctor.
    @Mock
    private DoctorProfileRepository doctorProfileRepository;

    // Create a fake SpecialtyRepository.
    // We use it to simulate finding a specialty.
    @Mock
    private SpecialtyRepository specialtyRepository;

    // Create a real DoctorSpecialtyService for testing.
    // Mockito automatically injects our three fake repositories into it.
    @InjectMocks
    private DoctorSpecialtyService doctorSpecialtyService;

//    -----------------------------------------------------------------

    // STEP 2: Our first unit test

    @Test
    public void shouldRejectDuplicateSpecialtyAssignment(){
        // STEP 1: Arrange
        // Assume doctor 1 already has specialty 2.
        Long doctorId = 1L;
        Long specialtyId = 2L;


        // Tell the fake repository that this assignment already exists.
        when(doctorSpecialtyRepository
                .existsByDoctorIdAndSpecialtyId(doctorId, specialtyId))
                .thenReturn(true);
        // STEP 2: Act & Assert
        // Verify that the service rejects a duplicate specialty assignment.
        assertThrows(DuplicateDoctorSpecialtyException.class, () -> {
            doctorSpecialtyService.validateDoctorSpecialtyAssignment(
                    doctorId, specialtyId
            );
        });
    }

    //-----------------------------------------------------------------
    // step3 : our second unit test
    @Test
    public void shouldRejectSecondPrimarySpecialty(){
        // step1: arrange
        // Assume doctor 1 already has a primary specialty.
        Long doctorId = 1L;
        boolean primarySpecialty = true;

        // STEP 2: Mock the repository response.
        // Pretend doctor 1 already has a primary specialty.
        when(doctorSpecialtyRepository.existsByDoctorIdAndPrimarySpecialtyTrue(doctorId))
                .thenReturn(true);

        // STEP 3: Act & Assert
        // Verify that the service rejects a second primary specialty.
        assertThrows(PrimarySpecialtyAlreadyExistsException.class, () -> {doctorSpecialtyService.validatePrimarySpecialty(doctorId, primarySpecialty);});
    }

    //    -------------------------------------------------------------------
    @Test
    public void shouldAssignSpecialtySuccessfully(){
        // STEP 1: Arrange
        // Prepare the IDs and primary specialty flag.
        Long doctorId = 1L;
        Long specialtyId = 2L;
        boolean primarySpecialty = true;

        // STEP 2: Create a fake doctor object.
        // This doctor represents the doctor we want to assign a specialty to.
        DoctorProfile doctor = new DoctorProfile();
        // Give the test doctor the same ID we are searching for.
        doctor.setId(doctorId);

        // STEP 3: Mock the repository response.
        // Pretend the database found this doctor.

        when(doctorProfileRepository.findByIdForUpdate(doctorId))
                .thenReturn(Optional.of(doctor));

        // STEP 4: Create a specialty object for testing.
        // This represents the specialty we want to assign.
        Specialty specialty = new Specialty();

        // Give the specialty the ID we are searching for.
        specialty.setId(specialtyId);

        // STEP 5: Mock the repository response.
        // Pretend the database found this specialty.
        when(specialtyRepository.findById(specialtyId))
                .thenReturn(Optional.of(specialty));
        // STEP 6: Mock the save operation.
        // Return the DoctorSpecialty object passed to save().
        // No real database is used.
        when(doctorSpecialtyRepository.save(any(DoctorSpecialty.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        // STEP 7: Act
        // Call the real service method to assign the specialty to the doctor.
        DoctorSpecialty result = doctorSpecialtyService.assignDoctorSpecialty(
                doctorId,
                specialtyId,
                primarySpecialty
        );

        // STEP 8: Assert
        // Verify that the assignment contains the correct doctor and specialty.
        assertEquals(doctorId, result.getDoctor().getId());
        assertEquals(specialtyId, result.getSpecialty().getId());

        // Verify that the specialty is marked as primary.
        assertEquals(primarySpecialty, result.isPrimarySpecialty());
    }

    //    ---------------------------------------------------------------------
    @Test
    void shouldRejectAssignmentWhenDoctorNotFound() {

        // STEP 1: Arrange
        // Use an ID for a doctor that does not exist.
        Long doctorId = 99L;
        Long specialtyId = 2L;
        boolean primarySpecialty = false;

        // STEP 2: Mock the repository response.
        // Pretend the doctor does not exist in the database.

        when(doctorProfileRepository.findByIdForUpdate(doctorId))
                .thenReturn(Optional.empty());

        // STEP 3: Act & Assert
        // Verify that the service rejects the assignment
        // when the doctor does not exist.
        assertThrows(DoctorNotFoundException.class, () -> {
            doctorSpecialtyService.assignDoctorSpecialty(
                    doctorId,
                    specialtyId,
                    primarySpecialty
            );
        });

    }

    //-------------------------------------------------------------
    @Test
    void shouldRejectAssignmentWhenSpecialtyNotFound() {

        // STEP 1: Arrange
        // The doctor exists, but the specialty does not.
        Long doctorId = 1L;
        Long specialtyId = 99L;
        boolean primarySpecialty = false;

        // STEP 2: Create a doctor object for testing.
        DoctorProfile doctor = new DoctorProfile();

        // Give the doctor the expected ID.
        doctor.setId(doctorId);

        // STEP 3: Mock the DoctorProfileRepository.
        // Pretend the doctor exists in the database.

        when(doctorProfileRepository.findByIdForUpdate(doctorId))
                .thenReturn(Optional.of(doctor));

        // STEP 4: Mock the SpecialtyRepository.
        // Pretend the specialty does NOT exist in the database.
        when(specialtyRepository.findById(specialtyId))
                .thenReturn(Optional.empty());

        // STEP 5: Act & Assert
        // Verify that the service throws an exception
        // because the requested specialty does not exist.
        assertThrows(SpecialtyNotFoundException.class, () -> {
            doctorSpecialtyService.assignDoctorSpecialty(
                    doctorId,
                    specialtyId,
                    primarySpecialty
            );
        });
    }
    //-------------------------------------------------------------------
    @Test
    void shouldGetAllDoctorSpecialties() {

        // STEP 1: Arrange
        // We want to retrieve all specialties assigned to doctor 1.
        Long doctorId = 1L;

        // STEP 2: Create a doctor object for testing.
        DoctorProfile doctor = new DoctorProfile();

        // Give the doctor the expected ID.
        doctor.setId(doctorId);

        // STEP 3: Mock the DoctorProfileRepository.
        // Pretend the doctor exists in the database.
        when(doctorProfileRepository.findById(doctorId))
                .thenReturn(Optional.of(doctor));

        // STEP 4: Create the first specialty.
        Specialty specialty1 = new Specialty();
        specialty1.setId(2L);

        // STEP 5: Create the second specialty.
        Specialty specialty2 = new Specialty();
        specialty2.setId(3L);

        // STEP 6: Create two doctor-specialty assignments.
        // The first specialty is primary.
        DoctorSpecialty assignment1 =
                new DoctorSpecialty(doctor, specialty1, true);

        // The second specialty is not primary.
        DoctorSpecialty assignment2 =
                new DoctorSpecialty(doctor, specialty2, false);

        // STEP 7: Mock the DoctorSpecialtyRepository.
        // Pretend the doctor has two specialty assignments.
        when(doctorSpecialtyRepository.findByDoctorId(doctorId))
                .thenReturn(List.of(assignment1, assignment2));

        // STEP 8: Act
        // Call the real service method to retrieve the specialties.
        List<DoctorSpecialty> result =
                doctorSpecialtyService.getDoctorSpecialties(doctorId);

        // STEP 9: Assert
        // Verify that the service returns exactly two assignments.
        assertEquals(2, result.size());

        // Verify that the correct specialties were returned.
        assertEquals(2L, result.get(0).getSpecialty().getId());
        assertEquals(3L, result.get(1).getSpecialty().getId());

        // Verify that the first specialty is primary.
        assertEquals(true, result.get(0).isPrimarySpecialty());

        // Verify that the second specialty is not primary.
        assertEquals(false, result.get(1).isPrimarySpecialty());
    }

    //--------------------------------------------------------------------
    @Test
    void shouldNotSaveDuplicateSpecialtyAssignment() {

        // STEP 1: Arrange
        // Prepare the doctor ID and specialty ID.
        Long doctorId = 1L;
        Long specialtyId = 2L;
        boolean primarySpecialty = false;

        // STEP 2: Create a doctor for testing.
        DoctorProfile doctor = new DoctorProfile();
        doctor.setId(doctorId);

        // Pretend the doctor exists in the database.

        when(doctorProfileRepository.findByIdForUpdate(doctorId))
                .thenReturn(Optional.of(doctor));

        // STEP 3: Create a specialty for testing.
        Specialty specialty = new Specialty();
        specialty.setId(specialtyId);

        // Pretend the specialty exists in the database.
        when(specialtyRepository.findById(specialtyId))
                .thenReturn(Optional.of(specialty));

        // STEP 4: Pretend this specialty is already assigned.
        when(doctorSpecialtyRepository
                .existsByDoctorIdAndSpecialtyId(doctorId, specialtyId))
                .thenReturn(true);

        // STEP 5: Act & Assert
        // Verify that the service rejects the duplicate assignment.
        assertThrows(DuplicateDoctorSpecialtyException.class, () -> {
            doctorSpecialtyService.assignDoctorSpecialty(
                    doctorId,
                    specialtyId,
                    primarySpecialty
            );
        });

        // STEP 6: Verify
        // Make sure the repository never saves a duplicate assignment.
        verify(doctorSpecialtyRepository, never())
                .save(any(DoctorSpecialty.class));
    }

    //------------------------------------------------------------------
    @Test
    void shouldNotSaveSecondPrimarySpecialty() {

        // STEP 1: Arrange
        // Prepare the doctor and specialty IDs.
        Long doctorId = 1L;
        Long specialtyId = 3L;
        boolean primarySpecialty = true;

        // STEP 2: Create a doctor for testing.
        DoctorProfile doctor = new DoctorProfile();
        doctor.setId(doctorId);

        // Pretend the doctor exists in the database.

        when(doctorProfileRepository.findByIdForUpdate(doctorId))
                .thenReturn(Optional.of(doctor));

        // STEP 3: Create a specialty for testing.
        Specialty specialty = new Specialty();
        specialty.setId(specialtyId);

        // Pretend the specialty exists in the database.
        when(specialtyRepository.findById(specialtyId))
                .thenReturn(Optional.of(specialty));

        // STEP 4: Pretend the doctor already has a primary specialty.
        when(doctorSpecialtyRepository
                .existsByDoctorIdAndPrimarySpecialtyTrue(doctorId))
                .thenReturn(true);

        // STEP 5: Act & Assert
        // Verify that the service rejects a second primary specialty.
        assertThrows(PrimarySpecialtyAlreadyExistsException.class, () -> {
            doctorSpecialtyService.assignDoctorSpecialty(
                    doctorId,
                    specialtyId,
                    primarySpecialty
            );
        });

        // STEP 6: Verify
        // Make sure the second primary specialty is never saved.
        verify(doctorSpecialtyRepository, never())
                .save(any(DoctorSpecialty.class));
    }

    //------------------------------------------------------
    //testing remove doctor specialty
    @Test
    void shouldRemoveDoctorSpecialty() {
        // STEP 1: Arrange => Create a doctor.
        DoctorProfile doctor = new DoctorProfile();
        doctor.setId(8L);

        // STEP 2: Create a specialty assignment.
        DoctorSpecialty assignment = new DoctorSpecialty();
        assignment.setId(10L);
        assignment.setDoctor(doctor);

        // STEP 3: Mock the repository response.
        when(doctorSpecialtyRepository.findById(10L))
                .thenReturn(Optional.of(assignment));

        // ACT: Call the service method.
        doctorSpecialtyService.removeDoctorSpecialty(8L, 10L);

        // assert: verify that assignment was deleted
        verify(doctorSpecialtyRepository).delete(assignment);
    }
    //----------------------------------------------------------------------------
    // test when the relationship does not exist
    @Test
    void shouldRejectRemovalWhenAssignmentNotFound() {

        when(doctorSpecialtyRepository.findById(99L))
                .thenReturn(Optional.empty());

        assertThrows(DoctorSpecialtyNotFoundException.class, () -> {
            doctorSpecialtyService.removeDoctorSpecialty(5L, 99L);
        });

        verify(doctorSpecialtyRepository, never())
                .delete(any(DoctorSpecialty.class));
    }
    //        ----------------------------------------------------
    //test rejection when specialty assignment belong to another doctor
    @Test
    void shouldRejectRemovalWhenSpecialtyBelongsToAnotherDoctor(){
        // arrange: create a doctor with id 5
        DoctorProfile doctor = new DoctorProfile();
        doctor.setId(5L);

        // Create assignment 10 belonging to doctor 5.
        DoctorSpecialty assignment = new DoctorSpecialty();
        assignment.setId(10L);
        assignment.setDoctor(doctor);

        // Mock the repository response.
        when(doctorSpecialtyRepository.findById(10L))
                .thenReturn(Optional.of(assignment));

        // ACT & ASSERT: Doctor 8 tries to remove doctor 5's assignment.
        assertThrows(DoctorSpecialtyNotFoundException.class, () -> {
            doctorSpecialtyService.removeDoctorSpecialty(8L, 10L);
        });

        // ASSERT: Verify that nothing was deleted.
        verify(doctorSpecialtyRepository, never())
                .delete(any(DoctorSpecialty.class));
    }
}