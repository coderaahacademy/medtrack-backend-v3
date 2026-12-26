package com.coderaah.medtrack.patient.controller;

import com.coderaah.medtrack.common.exception.GlobalExceptionHandler;
import com.coderaah.medtrack.patient.domain.AllergySeverity;
import com.coderaah.medtrack.patient.domain.AllergyStatus;
import com.coderaah.medtrack.patient.dto.AllergyRequest;
import com.coderaah.medtrack.patient.dto.AllergyUpdateRequest;
import com.coderaah.medtrack.patient.dto.AllergyResponse;
import com.coderaah.medtrack.patient.dto.AllergyStatusRequest;
import com.coderaah.medtrack.patient.exception.AllergyNotFoundException;
import com.coderaah.medtrack.patient.exception.PatientNotFoundException;
import com.coderaah.medtrack.patient.service.AllergyService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AllergyController.class)
@Import(GlobalExceptionHandler.class)
class AllergyControllerTest {

    @Autowired
    MockMvc mockMvc;

    @Autowired
    ObjectMapper mapper;

    @MockitoBean
    AllergyService allergyService;

    private final AllergyRequest request =
            new AllergyRequest("Kiwi", "Itchy mouth", AllergySeverity.MILD, AllergyStatus.ACTIVE);

    private final AllergyUpdateRequest updateRequest =
            new AllergyUpdateRequest("Kiwi", "Itchy mouth", AllergySeverity.MILD);

    private final AllergyResponse response = new AllergyResponse(
            1L, "Kiwi", "Itchy mouth", AllergySeverity.MILD, AllergyStatus.ACTIVE,
            LocalDateTime.of(2026, 12, 1, 10, 0));

    // All endpoints work -> correct status codes AND correct JSON
    @Test
    void endpoints_success() throws Exception {
        AllergyResponse resolved = new AllergyResponse(
                1L, "Kiwi", "Itchy mouth", AllergySeverity.MILD, AllergyStatus.RESOLVED,
                LocalDateTime.of(2026, 12, 1, 10, 0));

        when(allergyService.createAllergy(eq(1L), any())).thenReturn(response);
        when(allergyService.getAllergies(1L, null)).thenReturn(List.of(response));
        when(allergyService.getAllergies(1L, AllergyStatus.ACTIVE)).thenReturn(List.of(response));
        when(allergyService.updateAllergy(eq(1L), eq(5L), any())).thenReturn(response);
        when(allergyService.changeStatus(eq(1L), eq(5L), any())).thenReturn(resolved);

        mockMvc.perform(post("/api/patients/1/allergies")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.allergen").value("Kiwi"))
                .andExpect(jsonPath("$.status").value("ACTIVE"));

        mockMvc.perform(get("/api/patients/1/allergies"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].allergen").value("Kiwi"));

        mockMvc.perform(get("/api/patients/1/allergies").param("status", "ACTIVE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].status").value("ACTIVE"));

        mockMvc.perform(put("/api/patients/1/allergies/5")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(updateRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.allergen").value("Kiwi"));

        mockMvc.perform(patch("/api/patients/1/allergies/5/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(new AllergyStatusRequest(AllergyStatus.RESOLVED))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("RESOLVED"));
    }

    // Invalid data -> 400, unknown patient or allergy -> 404
    @Test
    void validationAndNotFound_failure() throws Exception {
        AllergyRequest invalid = new AllergyRequest("", null, null, null);
        when(allergyService.createAllergy(eq(99L), any())).thenThrow(new PatientNotFoundException(99L));
        when(allergyService.updateAllergy(eq(1L), eq(5L), any())).thenThrow(new AllergyNotFoundException(5L));

        mockMvc.perform(post("/api/patients/1/allergies")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(invalid)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details.allergen").value("Allergen is required"));

        mockMvc.perform(patch("/api/patients/1/allergies/5/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"WRONG\"}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/patients/99/allergies")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(request)))
                .andExpect(status().isNotFound());

        mockMvc.perform(put("/api/patients/1/allergies/5")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(updateRequest)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Allergy not found with id: 5"));
    }
}