package com.coderaah.medtrack.doctor.controller;

import com.coderaah.medtrack.common.exception.GlobalExceptionHandler;
import com.coderaah.medtrack.doctor.domain.DoctorProfile;
import com.coderaah.medtrack.doctor.domain.DoctorRelationshipType;
import com.coderaah.medtrack.doctor.domain.PatientDoctorRelationship;
import com.coderaah.medtrack.doctor.exception.*;
import com.coderaah.medtrack.doctor.service.PatientDoctorRelationshipService;
import com.coderaah.medtrack.patient.domain.PatientProfile;
import com.coderaah.medtrack.patient.exception.PatientNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
public class PatientDoctorRelationshipControllerTest {

    @Mock
    private PatientDoctorRelationshipService relationshipService;

    @InjectMocks
    private PatientDoctorRelationshipController relationshipController;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .standaloneSetup(relationshipController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    // Test 1: Successfully assign a doctor to a patient.
    @Test
    void shouldAssignDoctorToPatientSuccessfully() throws Exception {

        // Arrange
        PatientProfile patient = mock(PatientProfile.class);
        DoctorProfile doctor = mock(DoctorProfile.class);
        PatientDoctorRelationship relationship =
                mock(PatientDoctorRelationship.class);

        when(patient.getId()).thenReturn(1L);
        when(doctor.getId()).thenReturn(2L);

        when(relationship.getId()).thenReturn(50L);
        when(relationship.getPatient()).thenReturn(patient);
        when(relationship.getDoctor()).thenReturn(doctor);
        when(relationship.getRelationshipType())
                .thenReturn(DoctorRelationshipType.FAMILY_DOCTOR);
        when(relationship.isActive()).thenReturn(true);
        when(relationship.getStartedAt())
                .thenReturn(LocalDateTime.of(2026, 1, 1, 10, 0));

        when(relationshipService.assignDoctorToPatient(
                1L, 2L, DoctorRelationshipType.FAMILY_DOCTOR))
                .thenReturn(relationship);

        // Act & Assert
        mockMvc.perform(post("/api/patients/1/doctors")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                {
                    "doctorId": 2,
                    "relationshipType": "FAMILY_DOCTOR"
                }
                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(50))
                .andExpect(jsonPath("$.patientId").value(1))
                .andExpect(jsonPath("$.doctorId").value(2))
                .andExpect(jsonPath("$.relationshipType")
                        .value("FAMILY_DOCTOR"))
                .andExpect(jsonPath("$.active").value(true))
                .andExpect(jsonPath("$.startedAt").exists())
                .andExpect(jsonPath("$.endedAt").doesNotExist());

        // Verify
        verify(relationshipService, times(1))
                .assignDoctorToPatient(
                        1L, 2L, DoctorRelationshipType.FAMILY_DOCTOR);
    }

    //------------------------------------------------------------------
    // Test 2: Successfully retrieve doctors of a patient.
    @Test
    void shouldGetDoctorsOfPatientSuccessfully() throws Exception {

        // Arrange
        PatientProfile patient = mock(PatientProfile.class);
        DoctorProfile doctor = mock(DoctorProfile.class);
        PatientDoctorRelationship relationship =
                mock(PatientDoctorRelationship.class);

        when(patient.getId()).thenReturn(1L);
        when(doctor.getId()).thenReturn(2L);

        when(relationship.getId()).thenReturn(50L);
        when(relationship.getPatient()).thenReturn(patient);
        when(relationship.getDoctor()).thenReturn(doctor);
        when(relationship.getRelationshipType())
                .thenReturn(DoctorRelationshipType.SPECIALIST);
        when(relationship.isActive()).thenReturn(true);

        when(relationshipService.getDoctorsOfPatient(1L))
                .thenReturn(List.of(relationship));

        // Act & Assert
        mockMvc.perform(get("/api/patients/1/doctors"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(50))
                .andExpect(jsonPath("$[0].patientId").value(1))
                .andExpect(jsonPath("$[0].doctorId").value(2))
                .andExpect(jsonPath("$[0].relationshipType")
                        .value("SPECIALIST"))
                .andExpect(jsonPath("$[0].active").value(true));

        // Verify
        verify(relationshipService, times(1))
                .getDoctorsOfPatient(1L);
    }

    //------------------------------------------------------------------
    // Test 3: Successfully retrieve patients of a doctor.
    @Test
    void shouldGetPatientsOfDoctorSuccessfully() throws Exception {

        // Arrange
        PatientProfile patient = mock(PatientProfile.class);
        DoctorProfile doctor = mock(DoctorProfile.class);
        PatientDoctorRelationship relationship =
                mock(PatientDoctorRelationship.class);

        when(patient.getId()).thenReturn(1L);
        when(doctor.getId()).thenReturn(2L);

        when(relationship.getId()).thenReturn(50L);
        when(relationship.getPatient()).thenReturn(patient);
        when(relationship.getDoctor()).thenReturn(doctor);
        when(relationship.getRelationshipType())
                .thenReturn(DoctorRelationshipType.CONSULTANT);
        when(relationship.isActive()).thenReturn(true);

        when(relationshipService.getPatientsOfDoctor(2L))
                .thenReturn(List.of(relationship));

        // Act & Assert
        mockMvc.perform(get("/api/doctors/2/patients"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(50))
                .andExpect(jsonPath("$[0].patientId").value(1))
                .andExpect(jsonPath("$[0].doctorId").value(2))
                .andExpect(jsonPath("$[0].relationshipType")
                        .value("CONSULTANT"))
                .andExpect(jsonPath("$[0].active").value(true));

        // Verify
        verify(relationshipService, times(1))
                .getPatientsOfDoctor(2L);
    }

    //------------------------------------------------------------------
    // Test 4: Successfully end a patient-doctor relationship.
    @Test
    void shouldEndRelationshipSuccessfully() throws Exception {

        // Arrange
        PatientProfile patient = mock(PatientProfile.class);
        DoctorProfile doctor = mock(DoctorProfile.class);
        PatientDoctorRelationship relationship =
                mock(PatientDoctorRelationship.class);

        when(patient.getId()).thenReturn(1L);
        when(doctor.getId()).thenReturn(2L);

        when(relationship.getId()).thenReturn(50L);
        when(relationship.getPatient()).thenReturn(patient);
        when(relationship.getDoctor()).thenReturn(doctor);
        when(relationship.getRelationshipType())
                .thenReturn(DoctorRelationshipType.FAMILY_DOCTOR);
        when(relationship.isActive()).thenReturn(false);

        when(relationship.getStartedAt())
                .thenReturn(LocalDateTime.of(2026, 1, 1, 10, 0));

        when(relationship.getEndedAt())
                .thenReturn(LocalDateTime.of(2026, 1, 2, 10, 0));

        when(relationshipService.endPatientDoctorRelationship(50L))
                .thenReturn(relationship);

        // Act & Assert
        mockMvc.perform(
                        patch("/api/patient-doctor-relationships/50/end"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(50))
                .andExpect(jsonPath("$.patientId").value(1))
                .andExpect(jsonPath("$.doctorId").value(2))
                .andExpect(jsonPath("$.relationshipType")
                        .value("FAMILY_DOCTOR"))
                .andExpect(jsonPath("$.active").value(false))
                .andExpect(jsonPath("$.startedAt").exists())
                .andExpect(jsonPath("$.endedAt").exists());

        // Verify
        verify(relationshipService, times(1))
                .endPatientDoctorRelationship(50L);
    }

    //------------------------------------------------------------------
    // Test 5: Missing doctor ID returns HTTP 400 Bad Request.
    @Test
    void shouldRejectMissingDoctorId() throws Exception {

        // Act & Assert
        mockMvc.perform(post("/api/patients/1/doctors")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                {
                    "relationshipType": "FAMILY_DOCTOR"
                }
                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.timestamp").exists())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.message").value("Validation failed"))
                .andExpect(jsonPath("$.details.doctorId").exists());

        // Verify that the service was not called.
        verifyNoInteractions(relationshipService);
    }

    //------------------------------------------------------------------
    // Test 6: Missing relationship type returns HTTP 400 Bad Request.
    @Test
    void shouldRejectMissingRelationshipType() throws Exception {

        // Act & Assert
        mockMvc.perform(post("/api/patients/1/doctors")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                {
                    "doctorId": 2
                }
                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.timestamp").exists())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.message").value("Validation failed"))
                .andExpect(jsonPath("$.details.relationshipType").exists());

        // Verify that the service was not called.
        verifyNoInteractions(relationshipService);
    }

    //------------------------------------------------------------------
    // Test 7: Patient not found returns HTTP 404 Not Found.
    @Test
    void shouldReturnNotFoundWhenPatientDoesNotExist() throws Exception {

        // Arrange
        when(relationshipService.getDoctorsOfPatient(1L))
                .thenThrow(new PatientNotFoundException(1L));

        // Act & Assert
        mockMvc.perform(get("/api/patients/1/doctors"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.timestamp").exists())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Not Found"))
                .andExpect(jsonPath("$.message")
                        .value("Patient not found with id: 1"));
    }

    //------------------------------------------------------------------
    // Test 8: Doctor not found returns HTTP 404 Not Found.
    @Test
    void shouldReturnNotFoundWhenDoctorDoesNotExist() throws Exception {

        // Arrange
        when(relationshipService.getPatientsOfDoctor(2L))
                .thenThrow(new DoctorNotFoundException(2L));

        // Act & Assert
        mockMvc.perform(get("/api/doctors/2/patients"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.timestamp").exists())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Not Found"))
                .andExpect(jsonPath("$.message")
                        .value("Doctor not found with id: 2"));
    }

    //------------------------------------------------------------------
    // Test 9: Second active family doctor returns HTTP 409 Conflict.
    @Test
    void shouldRejectSecondActiveFamilyDoctor() throws Exception {

        // Arrange
        when(relationshipService.assignDoctorToPatient(
                1L, 2L, DoctorRelationshipType.FAMILY_DOCTOR))
                .thenThrow(new FamilyDoctorAlreadyExistsException(
                        "Patient already has an active family doctor"));

        // Act & Assert
        mockMvc.perform(post("/api/patients/1/doctors")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                {
                    "doctorId": 2,
                    "relationshipType": "FAMILY_DOCTOR"
                }
                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.timestamp").exists())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.error").value("Conflict"))
                .andExpect(jsonPath("$.message")
                        .value("Patient already has an active family doctor"));
    }

    //------------------------------------------------------------------
    // Test 10: An already ended relationship returns HTTP 409 Conflict.
    @Test
    void shouldRejectEndingAlreadyEndedRelationship() throws Exception {

        // Arrange
        when(relationshipService.endPatientDoctorRelationship(50L))
                .thenThrow(new RelationshipAlreadyEndedException(
                        "Relationship is already ended"));

        // Act & Assert
        mockMvc.perform(
                        patch("/api/patient-doctor-relationships/50/end"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.timestamp").exists())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.error").value("Conflict"))
                .andExpect(jsonPath("$.message")
                        .value("Relationship is already ended"));
    }
}