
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
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import static org.mockito.Mockito.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.when;


@ExtendWith(MockitoExtension.class)
public class PatientDoctorRelationshipServiceTest {

    //Mock repository
    @Mock
    private PatientDoctorRelationshipRepository relationshipRepository;

    @Mock
    private DoctorProfileRepository doctorProfileRepository;

    @Mock
    private PatientProfileRepository patientProfileRepository;

    //service under test
    @InjectMocks
    private PatientDoctorRelationshipService patientDoctorRelationshipService;


    // Test 1 : successfull assignment of a doctor to a patient
    @Test
    void shouldAssignDoctorToPatientSuccessfully() {
        // step1 : arrange
        Long patientId = 1L;
        Long doctorId = 2L;
        DoctorRelationshipType relationshipType =
                DoctorRelationshipType.FAMILY_DOCTOR;

        // create a patient object
        PatientProfile patient = new PatientProfile();
        // create a doctor object
        DoctorProfile doctor = new DoctorProfile();

        // simulate finding the patient
        when(patientProfileRepository.findByIdForUpdate(patientId))
                .thenReturn(Optional.of(patient));
// simulate finding the doctor
        when(doctorProfileRepository.findById(doctorId))
                .thenReturn(Optional.of(doctor));

        // when patient does not have an active family doctor
        when(relationshipRepository.existsByPatientIdAndRelationshipTypeAndActiveTrue(patientId, relationshipType))
                .thenReturn(false);

        // simulate saving the relationship
        when(relationshipRepository.save(
                any(PatientDoctorRelationship.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        // 2 act: execute the service method
        PatientDoctorRelationship result =
                patientDoctorRelationshipService.assignDoctorToPatient(
                        patientId,
                        doctorId,
                        relationshipType
                );

        // 3: Assert : verify the result
        assertNotNull(result);
        assertSame(patient, result.getPatient());
        assertSame(doctor, result.getDoctor());
        assertEquals(relationshipType,result.getRelationshipType());
        assertTrue(result.isActive());
        assertNotNull(result.getStartedAt());
        assertNull(result.getEndedAt());


        // verify that save was called exactly once
        verify(relationshipRepository, times(1))
                .save(result);
    }

    //    ------------------------------------------------------------------
    //test 2 : patient not found
    @Test
    void shouldThrowExceptionWhenPatientNotFound(){
        //arrange
        Long patientId = 1L;
        Long doctorId = 2L;
        DoctorRelationshipType relationshipType =
                DoctorRelationshipType.FAMILY_DOCTOR;

        // simulate patient not found
        when(patientProfileRepository.findByIdForUpdate(patientId))
                .thenReturn(Optional.empty());

        //2. act & assert
        PatientNotFoundException exception = assertThrows(
                PatientNotFoundException.class,
                () -> patientDoctorRelationshipService.assignDoctorToPatient(
                        patientId,
                        doctorId,
                        relationshipType
                )
        );
        // verify exception message
        assertEquals("Patient not found with id: " + patientId, exception.getMessage());

        // verify that no relationship was saved
        verify(relationshipRepository, never())
                .save(any(PatientDoctorRelationship.class));
    }

    //    ----------------------------------------------------------------
    //test 3 : doctor not found
    @Test
    void shouldThrowExceptionWhenDoctorNotFound(){
        //arrange
        Long patientId = 1L;
        Long doctorId = 2L;
        DoctorRelationshipType relationshipType =
                DoctorRelationshipType.FAMILY_DOCTOR;

        PatientProfile patient = new PatientProfile();

        // simulate patient found
        when(patientProfileRepository.findByIdForUpdate(patientId))
                .thenReturn(Optional.of(patient));

        // simulate doctor not found
        when(doctorProfileRepository.findById(doctorId))
                .thenReturn(Optional.empty());

        //2. act & assert
        DoctorNotFoundException exception = assertThrows(
                DoctorNotFoundException.class,
                () -> patientDoctorRelationshipService.assignDoctorToPatient(
                        patientId,
                        doctorId,
                        relationshipType
                )
        );
        // verify exception message
        assertEquals("Doctor not found with id: " + doctorId, exception.getMessage());

        // Verify that no relationship was saved
        verify(relationshipRepository, never())
                .save(any(PatientDoctorRelationship.class));
    }

    //    -----------------------------------------------------------------
//    test4 : patient already has a family doctor
    @Test
    void shouldRejectSecondActiveFamilyDoctor(){
        //1 arrange
        Long patientId = 1L;
        Long doctorId = 2L;
        DoctorRelationshipType relationshipType =
                DoctorRelationshipType.FAMILY_DOCTOR;

        PatientProfile patient = new PatientProfile();
        DoctorProfile doctor = new DoctorProfile();

        // Simulate patient found
        when(patientProfileRepository.findByIdForUpdate(patientId))
                .thenReturn(Optional.of(patient));

        // Simulate doctor found
        when(doctorProfileRepository.findById(doctorId))
                .thenReturn(Optional.of(doctor));
        // Patient already has an active family doctor
        when(relationshipRepository
                .existsByPatientIdAndRelationshipTypeAndActiveTrue(
                        patientId, relationshipType))
                .thenReturn(true);

        //2. act & assert
        FamilyDoctorAlreadyExistsException exception = assertThrows(
                FamilyDoctorAlreadyExistsException.class,
                () -> patientDoctorRelationshipService.assignDoctorToPatient(
                        patientId,
                        doctorId,
                        relationshipType
                )
        );
        // verify exception message
        assertEquals("Patient already has an active family doctor", exception.getMessage());

        //verify that no relationship was saved
        verify(relationshipRepository, never())
                .save(any(PatientDoctorRelationship.class));
    }

    //    ----------------------------------------------------
    //test 5: allow Specialist assignment
    @Test
    void shouldAllowSpecialistAssignment(){
        Long patientId = 1L;
        Long doctorId = 2L;

        DoctorRelationshipType relationshipType =
                DoctorRelationshipType.SPECIALIST;

        PatientProfile patient = new PatientProfile();
        DoctorProfile doctor = new DoctorProfile();

        // Simulate patient found
        when(patientProfileRepository.findByIdForUpdate(patientId))
                .thenReturn(Optional.of(patient));

        // Simulate doctor found
        when(doctorProfileRepository.findById(doctorId))
                .thenReturn(Optional.of(doctor));

        // Simulate saving the relationship
        when(relationshipRepository.save(
                any(PatientDoctorRelationship.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        // 2. Act
        PatientDoctorRelationship result =
                patientDoctorRelationshipService.assignDoctorToPatient(
                        patientId,
                        doctorId,
                        relationshipType
                );

        // 3. Assert
        assertNotNull(result);
        assertSame(patient, result.getPatient());
        assertSame(doctor, result.getDoctor());
        assertEquals(relationshipType, result.getRelationshipType());
        assertTrue(result.isActive());
        // Verify that the family doctor check was skipped
        verify(relationshipRepository, never())
                .existsByPatientIdAndRelationshipTypeAndActiveTrue(
                        anyLong(),
                        any(DoctorRelationshipType.class)
                );

        // Verify that the relationship was saved
        verify(relationshipRepository, times(1))
                .save(result);

    }

    //    -----------------------------------------------------------
//    test 6:  Null Relationship Type
    @Test
    void shouldThrowExceptionWhenRelationshipTypeIsNull() {

        // 1. Arrange
        Long patientId = 1L;
        Long doctorId = 2L;
        DoctorRelationshipType relationshipType = null;

        // 2. Act & Assert
        InvalidPatientDoctorRelationshipRequestException exception = assertThrows(
                InvalidPatientDoctorRelationshipRequestException.class,
                () -> patientDoctorRelationshipService
                        .assignDoctorToPatient(
                                patientId,
                                doctorId,
                                relationshipType
                        )
        );

        // Verify the exception message
        assertEquals(
                "Relationship type is required",
                exception.getMessage()
        );

        // Verify that no relationship was saved
        verify(relationshipRepository, never())
                .save(any(PatientDoctorRelationship.class));
    }

    //----------------------------------------------------------------
//    test 7: Null Patient Id
    @Test
    void shouldThrowExceptionWhenPatientIdIsNull() {

        // 1. Arrange
        Long patientId = null;
        Long doctorId = 2L;

        DoctorRelationshipType relationshipType =
                DoctorRelationshipType.FAMILY_DOCTOR;

        // 2. Act & Assert
        InvalidPatientDoctorRelationshipRequestException exception = assertThrows(
                InvalidPatientDoctorRelationshipRequestException.class,
                () -> patientDoctorRelationshipService
                        .assignDoctorToPatient(
                                patientId,
                                doctorId,
                                relationshipType
                        )
        );

        // Verify the exception message
        assertEquals(
                "Patient ID is required",
                exception.getMessage()
        );

        // Verify that no relationship was saved
        verify(relationshipRepository, never())
                .save(any(PatientDoctorRelationship.class));
    }

    //---------------------------------------------------------------------------
//    test 8: Null Doctor ID
    @Test
    void shouldThrowExceptionWhenDoctorIdIsNull() {

        // 1. Arrange
        Long patientId = 1L;
        Long doctorId = null;

        DoctorRelationshipType relationshipType =
                DoctorRelationshipType.FAMILY_DOCTOR;

        // 2. Act & Assert
        InvalidPatientDoctorRelationshipRequestException exception = assertThrows(
                InvalidPatientDoctorRelationshipRequestException.class,
                () -> patientDoctorRelationshipService
                        .assignDoctorToPatient(
                                patientId,
                                doctorId,
                                relationshipType
                        )
        );

        // Verify the exception message
        assertEquals(
                "Doctor ID is required",
                exception.getMessage()
        );

        // Verify that no relationship was saved
        verify(relationshipRepository, never())
                .save(any(PatientDoctorRelationship.class));
    }

    //---------------------------------------------------------------------------------
    //tests related to retrieving all doctors of a patient
    // test 1: return all doctors of a patient successfully
    @Test
    void shouldReturnDoctorsOfPatient(){
        // step1: arrange
        Long patientId = 1L;
        PatientDoctorRelationship relationship1 = new PatientDoctorRelationship();
        PatientDoctorRelationship relationship2 = new PatientDoctorRelationship();
        // create a list including the two objects
        List<PatientDoctorRelationship> expectedRelationships = List.of(relationship1, relationship2);

        when(patientProfileRepository.existsById(patientId))
                .thenReturn(true); // we test that the patient exists
        when(relationshipRepository.findByPatientId(patientId))
                .thenReturn(expectedRelationships);

        // step2: act
        List<PatientDoctorRelationship> result = patientDoctorRelationshipService.getDoctorsOfPatient(patientId);

        // step3: assert
        assertNotNull(result);
        assertEquals(2, result.size());
        assertSame(relationship1, result.get(0));
        assertSame(relationship2, result.get(1));

        verify(patientProfileRepository,times(1))
                .existsById(patientId);
        verify(relationshipRepository,times(1))
                .findByPatientId(patientId);

    }
    // test 2: should return an empty list
    @Test
    void shouldReturnEmptyListWhenPatientHasNoDoctors(){
        // step1: arrange
        Long patientId = 1L;
        when(patientProfileRepository.existsById(patientId))
                .thenReturn(true); // we test that the patient exists
        when(relationshipRepository.findByPatientId(patientId))
                .thenReturn(List.of());

        // step2: act
        List<PatientDoctorRelationship> result =
                patientDoctorRelationshipService.getDoctorsOfPatient(patientId);

        // step3: assert
        assertNotNull(result);
        assertTrue(result.isEmpty());

        verify(patientProfileRepository,times(1))
                .existsById(patientId);
        verify(relationshipRepository,times(1))
                .findByPatientId(patientId);
    }

    // test 3: patient does not exist in the database
    @Test
    void shouldThroeExceptionWhenPatientDoesNotExist(){
        //arrange
        Long patientId = 1L;
        when(patientProfileRepository.existsById(patientId))
                .thenReturn(false);

        //act & assert
        PatientNotFoundException exception = assertThrows(
                PatientNotFoundException.class,
                () -> patientDoctorRelationshipService.getDoctorsOfPatient(patientId)
        );
        assertEquals("Patient not found with id: " + patientId, exception.getMessage());

        verify(patientProfileRepository, times(1))
                .existsById(patientId);
        verify(relationshipRepository, never())
                .findByPatientId(patientId);
    }

    //test 4: patient ID is Null
    @Test
    void shouldThrowExceptionWhenGettingDoctorWithNullPatientId(){
        //arrange
        Long patientId = null;

        //act & assert
        InvalidPatientDoctorRelationshipRequestException exception = assertThrows(
                InvalidPatientDoctorRelationshipRequestException.class,
                ()-> patientDoctorRelationshipService.getDoctorsOfPatient(patientId)
        );
        assertEquals("Patient ID is required", exception.getMessage());

        verifyNoInteractions(patientProfileRepository, relationshipRepository);
    }

    //    -----------------------------------------------------------------------------------
    //tests related to retrieving patients of a doctor
// Test 1: Successfully retrieve all patients of a doctor
    @Test
    void shouldReturnPatientsOfDoctor() {

        // Arrange
        Long doctorId = 1L;

        PatientDoctorRelationship relationship1 =
                new PatientDoctorRelationship();

        PatientDoctorRelationship relationship2 =
                new PatientDoctorRelationship();

        List<PatientDoctorRelationship> expectedRelationships =
                List.of(relationship1, relationship2);

        when(doctorProfileRepository.existsById(doctorId))
                .thenReturn(true);

        when(relationshipRepository.findByDoctorId(doctorId))
                .thenReturn(expectedRelationships);

        // Act
        List<PatientDoctorRelationship> result =
                patientDoctorRelationshipService
                        .getPatientsOfDoctor(doctorId);

        // Assert
        assertNotNull(result);
        assertEquals(2, result.size());
        assertSame(relationship1, result.get(0));
        assertSame(relationship2, result.get(1));

        // Verify
        verify(doctorProfileRepository, times(1))
                .existsById(doctorId);

        verify(relationshipRepository, times(1))
                .findByDoctorId(doctorId);
    }


    // Test 2: Doctor exists but has no patients
    @Test
    void shouldReturnEmptyListWhenDoctorHasNoPatients() {

        // Arrange
        Long doctorId = 1L;

        when(doctorProfileRepository.existsById(doctorId))
                .thenReturn(true);

        when(relationshipRepository.findByDoctorId(doctorId))
                .thenReturn(List.of());

        // Act
        List<PatientDoctorRelationship> result =
                patientDoctorRelationshipService
                        .getPatientsOfDoctor(doctorId);

        // Assert
        assertNotNull(result);
        assertTrue(result.isEmpty());

        // Verify
        verify(doctorProfileRepository, times(1))
                .existsById(doctorId);

        verify(relationshipRepository, times(1))
                .findByDoctorId(doctorId);
    }


    // Test 3: Doctor does not exist
    @Test
    void shouldThrowExceptionWhenGettingPatientsOfNonexistentDoctor() {

        // Arrange
        Long doctorId = 1L;

        when(doctorProfileRepository.existsById(doctorId))
                .thenReturn(false);

        // Act & Assert
        DoctorNotFoundException exception = assertThrows(
                DoctorNotFoundException.class,
                () -> patientDoctorRelationshipService
                        .getPatientsOfDoctor(doctorId)
        );

        assertEquals("Doctor not found with id: " + doctorId, exception.getMessage());

        // Verify
        verify(doctorProfileRepository, times(1))
                .existsById(doctorId);

        verify(relationshipRepository, never())
                .findByDoctorId(doctorId);
    }


    // Test 4: Doctor ID is null
    @Test
    void shouldThrowExceptionWhenGettingPatientsWithNullDoctorId() {

        // Arrange
        Long doctorId = null;

        // Act & Assert
        InvalidPatientDoctorRelationshipRequestException exception = assertThrows(
                InvalidPatientDoctorRelationshipRequestException.class,
                () -> patientDoctorRelationshipService
                        .getPatientsOfDoctor(doctorId)
        );

        assertEquals("Doctor ID is required", exception.getMessage());

        // Verify
        verifyNoInteractions(
                doctorProfileRepository,
                relationshipRepository
        );
    }

    //------------------------------------------------------------------
    // tests ending the patient-doctor relationship
    @Test
    void shouldSuccessfullyEndRelationship() {

        // Arrange
        Long relationshipId = 1L;
        PatientDoctorRelationship relationship = new PatientDoctorRelationship();
        relationship.setActive(true);

        when(relationshipRepository.findById(relationshipId))
                .thenReturn(Optional.of(relationship));

        when(relationshipRepository.save(relationship))
                .thenReturn(relationship);

        // act
        PatientDoctorRelationship result = patientDoctorRelationshipService.endPatientDoctorRelationship(relationshipId);


        //assert
        assertNotNull(result);
        assertSame(relationship, result);
        assertFalse(result.isActive());
        assertNotNull(result.getEndedAt());

        // verify
        verify(relationshipRepository, times(1))
                .findById(relationshipId);
        verify(relationshipRepository, times(1))
                .save(relationship);
        verify(relationshipRepository, never())
                .delete(any(PatientDoctorRelationship.class));

        verify(relationshipRepository, never())
                .deleteById(anyLong());

    }

    // test2: there is no relationship
    @Test
    void shouldThrowExceptionWhenEndingNonexistingRelationship(){
        // arrange
        Long relationshipId = 1L;
        when(relationshipRepository.findById(relationshipId))
                .thenReturn(Optional.empty());

        // act & assert
        PatientDoctorRelationshipNotFoundException exception = assertThrows(
                PatientDoctorRelationshipNotFoundException.class,
                () -> patientDoctorRelationshipService.endPatientDoctorRelationship(relationshipId)
        );
        assertEquals("Patient-doctor relationship not found with id: " + relationshipId, exception.getMessage());

        // Verify
        verify(relationshipRepository, times(1))
                .findById(relationshipId);

        verify(relationshipRepository, never())
                .save(any(PatientDoctorRelationship.class));
    }

    // test3: relationship ID is Null
    @Test
    void shouldThrowExceptionWhenEndingRelationshipWithNullId() {
        // Arrange
        Long relationshipId = null;
        // Act & Assert
        InvalidPatientDoctorRelationshipRequestException exception = assertThrows(
                InvalidPatientDoctorRelationshipRequestException.class,
                () -> patientDoctorRelationshipService
                        .endPatientDoctorRelationship(relationshipId)
        );

        assertEquals("Relationship ID is required",
                exception.getMessage());

        // Verify
        verifyNoInteractions(relationshipRepository);
    }

    // test4: relationship has already ended
    @Test
    void shouldThrowExceptionWhenRelationshipIsAlreadyEnded(){
        //aarange
        Long relationshipId = 1L;
        PatientDoctorRelationship relationship = new PatientDoctorRelationship();

        LocalDateTime previouslyEndedAt = LocalDateTime.now().minusDays(1);

        relationship.setActive(false);
        relationship.setEndedAt(previouslyEndedAt);

        when(relationshipRepository.findById(relationshipId))
                .thenReturn(Optional.of(relationship));

        //act & assert
        RelationshipAlreadyEndedException exception = assertThrows(
                RelationshipAlreadyEndedException.class,
                () -> patientDoctorRelationshipService.endPatientDoctorRelationship(relationshipId)
        );
        assertEquals("Relationship is already ended", exception.getMessage());

        assertFalse(relationship.isActive());
        assertEquals(previouslyEndedAt, relationship.getEndedAt());

        // Verify
        verify(relationshipRepository, times(1))
                .findById(relationshipId);

        verify(relationshipRepository, never())
                .save(any(PatientDoctorRelationship.class));

    }
}