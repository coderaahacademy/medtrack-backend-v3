
package com.coderaah.medtrack.doctor;

import com.coderaah.medtrack.doctor.controller.DoctorController;
import com.coderaah.medtrack.doctor.dto.DoctorResponse;
import com.coderaah.medtrack.doctor.service.DoctorService;
import com.coderaah.medtrack.doctor.exception.DoctorNotFoundException;
import com.coderaah.medtrack.doctor.exception.DuplicateLicenseNumberException;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.util.List;

import static org.mockito.Mockito.*;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import static org.hamcrest.Matchers.*;

@WebMvcTest(DoctorController.class)
class DoctorControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private DoctorService doctorService;

    private DoctorResponse sampleResponse() {

        return new DoctorResponse(
                10L,
                1L,
                "Sara",
                "Ahmadi",
                LocalDate.of(1990, 5, 15),
                "09123456789",
                "LIC-123",
                "09123456789",
                "Asia/Tehran",
                true
        );
    }

    // CREATE DOCTOR

    @Test
    void shouldCreateDoctorAndReturn201() throws Exception {

        when(doctorService.createDoctor(any()))
                .thenReturn(sampleResponse());

        mockMvc.perform(post("/api/doctors")
                        .contentType("application/json")
                        .content("""
                                {
                                  "person": {
                                    "firstName": "Sara",
                                    "lastName": "Ahmadi",
                                    "birthDate": "1990-05-15",
                                    "phone": "09123456789"
                                  },
                                  "licenseNumber": "LIC-123",
                                  "professionalPhone": "09123456789",
                                  "timeZone": "Asia/Tehran"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(10))
                .andExpect(jsonPath("$.personId").value(1))
                .andExpect(jsonPath("$.firstName").value("Sara"))
                .andExpect(jsonPath("$.licenseNumber").value("LIC-123"))
                .andExpect(jsonPath("$.active").value(true));

        verify(doctorService).createDoctor(any());
    }

    // DTO VALIDATION

    @Test
    void shouldReturn400WhenLicenseNumberIsBlank() throws Exception {

        mockMvc.perform(post("/api/doctors")
                        .contentType("application/json")
                        .content("""
                                {
                                  "person": {
                                    "firstName": "Sara",
                                    "lastName": "Ahmadi",
                                    "birthDate": "1990-05-15",
                                    "phone": "09123456789"
                                  },
                                  "licenseNumber": "",
                                  "professionalPhone": "09123456789",
                                  "timeZone": "Asia/Tehran"
                                }
                                """))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(doctorService);
    }

    // GET DOCTOR BY ID

    @Test
    void shouldReturnDoctorById() throws Exception {

        when(doctorService.getDoctorById(10L))
                .thenReturn(sampleResponse());

        mockMvc.perform(get("/api/doctors/10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(10))
                .andExpect(jsonPath("$.firstName").value("Sara"))
                .andExpect(jsonPath("$.lastName").value("Ahmadi"))
                .andExpect(jsonPath("$.licenseNumber").value("LIC-123"));

        verify(doctorService).getDoctorById(10L);
    }

    @Test
    void shouldReturn404WhenDoctorDoesNotExist() throws Exception {

        when(doctorService.getDoctorById(99L))
                .thenThrow(new DoctorNotFoundException(99L));

        mockMvc.perform(get("/api/doctors/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message")
                        .value("Doctor not found with id: 99"));
    }

    // GET ALL DOCTORS

    @Test
    void shouldReturnAllDoctors() throws Exception {

        when(doctorService.getAllDoctors())
                .thenReturn(List.of(sampleResponse()));

        mockMvc.perform(get("/api/doctors"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(10))
                .andExpect(jsonPath("$[0].firstName").value("Sara"));
    }

    @Test
    void shouldReturnEmptyListWhenNoDoctorsExist() throws Exception {

        when(doctorService.getAllDoctors())
                .thenReturn(List.of());

        mockMvc.perform(get("/api/doctors"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    // UPDATE DOCTOR

    @Test
    void shouldUpdateDoctorAndReturn200() throws Exception {

        DoctorResponse updatedResponse = new DoctorResponse(
                10L,
                1L,
                "Sara",
                "Ahmadi",
                LocalDate.of(1990, 5, 15),
                "09123456789",
                "LIC-999",
                "09350000000",
                "Europe/Berlin",
                true
        );

        when(doctorService.updateDoctor(eq(10L), any()))
                .thenReturn(updatedResponse);

        mockMvc.perform(put("/api/doctors/10")
                        .contentType("application/json")
                        .content("""
                                {
                                  "licenseNumber": "LIC-999",
                                  "professionalPhone": "09350000000",
                                  "timeZone": "Europe/Berlin"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.licenseNumber").value("LIC-999"))
                .andExpect(jsonPath("$.professionalPhone")
                        .value("09350000000"))
                .andExpect(jsonPath("$.timeZone")
                        .value("Europe/Berlin"));

        verify(doctorService).updateDoctor(eq(10L), any());
    }

    @Test
    void shouldReturn409WhenLicenseNumberIsDuplicate() throws Exception {

        when(doctorService.updateDoctor(eq(10L), any()))
                .thenThrow(new DuplicateLicenseNumberException(
                        "This license number is already assigned to another doctor."
                ));

        mockMvc.perform(put("/api/doctors/10")
                        .contentType("application/json")
                        .content("""
                                {
                                  "licenseNumber": "LIC-456",
                                  "professionalPhone": "09350000000",
                                  "timeZone": "Asia/Tehran"
                                }
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }

    // UPDATE STATUS

    @Test
    void shouldDeactivateDoctorAndReturn200() throws Exception {

        DoctorResponse inactiveResponse = new DoctorResponse(
                10L,
                1L,
                "Sara",
                "Ahmadi",
                LocalDate.of(1990, 5, 15),
                "09123456789",
                "LIC-123",
                "09123456789",
                "Asia/Tehran",
                false
        );

        when(doctorService.updateDoctorStatus(eq(10L), any()))
                .thenReturn(inactiveResponse);

        mockMvc.perform(patch("/api/doctors/10/status")
                        .contentType("application/json")
                        .content("""
                                {
                                  "active": false
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(false));

        verify(doctorService).updateDoctorStatus(eq(10L), any());
    }

    @Test
    void shouldActivateDoctorAndReturn200() throws Exception {

        when(doctorService.updateDoctorStatus(eq(10L), any()))
                .thenReturn(sampleResponse());

        mockMvc.perform(patch("/api/doctors/10/status")
                        .contentType("application/json")
                        .content("""
                                {
                                  "active": true
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(true));
    }
}
