package com.coderaah.medtrack.doctor.controller;

import com.coderaah.medtrack.common.exception.GlobalExceptionHandler;
import com.coderaah.medtrack.doctor.domain.DoctorProfile;
import com.coderaah.medtrack.doctor.domain.DoctorSpecialty;
import com.coderaah.medtrack.doctor.domain.Specialty;
import com.coderaah.medtrack.doctor.exception.*;
import com.coderaah.medtrack.doctor.service.DoctorSpecialtyService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
public class DoctorSpecialtyControllerTest {

    @Mock
    private DoctorSpecialtyService doctorSpecialtyService;

    @InjectMocks
    private DoctorSpecialtyController doctorSpecialtyController;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .standaloneSetup(doctorSpecialtyController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    // Test 1: Successfully assign a specialty to a doctor.
    @Test
    void shouldAssignSpecialtySuccessfully() throws Exception {

        // Arrange
        DoctorProfile doctor = mock(DoctorProfile.class);
        Specialty specialty = mock(Specialty.class);
        DoctorSpecialty assignment = mock(DoctorSpecialty.class);

        when(doctor.getId()).thenReturn(10L);
        when(specialty.getId()).thenReturn(3L);

        when(assignment.getId()).thenReturn(50L);
        when(assignment.getDoctor()).thenReturn(doctor);
        when(assignment.getSpecialty()).thenReturn(specialty);
        when(assignment.isPrimarySpecialty()).thenReturn(true);

        when(doctorSpecialtyService.assignDoctorSpecialty(10L, 3L, true))
                .thenReturn(assignment);

        // Act & Assert
        mockMvc.perform(post("/api/doctors/10/specialties")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                {
                    "specialtyId": 3,
                    "primarySpecialty": true
                }
                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(50))
                .andExpect(jsonPath("$.doctorId").value(10))
                .andExpect(jsonPath("$.specialtyId").value(3))
                .andExpect(jsonPath("$.primarySpecialty").value(true));

        // Verify
        verify(doctorSpecialtyService, times(1))
                .assignDoctorSpecialty(10L, 3L, true);
    }

    //------------------------------------------------------------------
    // Test 2: Successfully retrieve specialties of a doctor.
    @Test
    void shouldGetDoctorSpecialtiesSuccessfully() throws Exception {

        // Arrange
        DoctorProfile doctor = mock(DoctorProfile.class);
        Specialty specialty = mock(Specialty.class);
        DoctorSpecialty assignment = mock(DoctorSpecialty.class);

        when(doctor.getId()).thenReturn(10L);
        when(specialty.getId()).thenReturn(3L);

        when(assignment.getId()).thenReturn(50L);
        when(assignment.getDoctor()).thenReturn(doctor);
        when(assignment.getSpecialty()).thenReturn(specialty);
        when(assignment.isPrimarySpecialty()).thenReturn(true);

        when(doctorSpecialtyService.getDoctorSpecialties(10L))
                .thenReturn(List.of(assignment));

        // Act & Assert
        mockMvc.perform(get("/api/doctors/10/specialties"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(50))
                .andExpect(jsonPath("$[0].doctorId").value(10))
                .andExpect(jsonPath("$[0].specialtyId").value(3))
                .andExpect(jsonPath("$[0].primarySpecialty").value(true));

        // Verify
        verify(doctorSpecialtyService, times(1))
                .getDoctorSpecialties(10L);
    }

    //------------------------------------------------------------------
    // Test 3: Successfully remove a specialty assignment.
    @Test
    void shouldRemoveDoctorSpecialtySuccessfully() throws Exception {

        // Act & Assert
        mockMvc.perform(delete("/api/doctors/10/specialties/50"))
                .andExpect(status().isOk());

        // Verify
        verify(doctorSpecialtyService, times(1))
                .removeDoctorSpecialty(10L, 50L);
    }

    //------------------------------------------------------------------
    // Test 4: Missing specialty ID returns HTTP 400 Bad Request.
    @Test
    void shouldRejectMissingSpecialtyId() throws Exception {

        // Act & Assert
        mockMvc.perform(post("/api/doctors/10/specialties")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                {
                    "primarySpecialty": true
                }
                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.timestamp").exists())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.message").value("Validation failed"))
                .andExpect(jsonPath("$.details.specialtyId").exists());

        // Verify that the service was not called.
        verifyNoInteractions(doctorSpecialtyService);
    }

    //------------------------------------------------------------------
    // Test 5: Doctor not found returns HTTP 404 Not Found.
    @Test
    void shouldReturnNotFoundWhenDoctorDoesNotExist() throws Exception {

        // Arrange
        when(doctorSpecialtyService.assignDoctorSpecialty(10L, 3L, true))
                .thenThrow(new DoctorNotFoundException(10L));

        // Act & Assert
        mockMvc.perform(post("/api/doctors/10/specialties")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                {
                    "specialtyId": 3,
                    "primarySpecialty": true
                }
                """))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.timestamp").exists())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Not Found"))
                .andExpect(jsonPath("$.message")
                        .value("Doctor not found with id: 10"));
    }

    //------------------------------------------------------------------
    // Test 6: Duplicate specialty assignment returns HTTP 409 Conflict.
    @Test
    void shouldRejectDuplicateSpecialtyAssignment() throws Exception {

        // Arrange
        when(doctorSpecialtyService.assignDoctorSpecialty(10L, 3L, true))
                .thenThrow(new DuplicateDoctorSpecialtyException(
                        "This specialty has already been assigned to this doctor"));

        // Act & Assert
        mockMvc.perform(post("/api/doctors/10/specialties")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                {
                    "specialtyId": 3,
                    "primarySpecialty": true
                }
                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.timestamp").exists())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.error").value("Conflict"))
                .andExpect(jsonPath("$.message")
                        .value("This specialty has already been assigned to this doctor"));
    }

    //------------------------------------------------------------------
    // Test 7: Second primary specialty returns HTTP 409 Conflict.
    @Test
    void shouldRejectSecondPrimarySpecialty() throws Exception {

        // Arrange
        when(doctorSpecialtyService.assignDoctorSpecialty(10L, 3L, true))
                .thenThrow(new PrimarySpecialtyAlreadyExistsException(
                        "This doctor already has a primary specialty"));

        // Act & Assert
        mockMvc.perform(post("/api/doctors/10/specialties")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                {
                    "specialtyId": 3,
                    "primarySpecialty": true
                }
                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.timestamp").exists())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.error").value("Conflict"))
                .andExpect(jsonPath("$.message")
                        .value("This doctor already has a primary specialty"));
    }

    //------------------------------------------------------------------
    // Test 8: Missing assignment returns HTTP 404 Not Found.
    @Test
    void shouldReturnNotFoundWhenAssignmentDoesNotExist() throws Exception {

        // Arrange
        doThrow(new DoctorSpecialtyNotFoundException(50L))
                .when(doctorSpecialtyService)
                .removeDoctorSpecialty(10L, 50L);

        // Act & Assert
        mockMvc.perform(delete("/api/doctors/10/specialties/50"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.timestamp").exists())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Not Found"))
                .andExpect(jsonPath("$.message")
                        .value("Doctor specialty assignment not found with ID: 50"));
    }
}
