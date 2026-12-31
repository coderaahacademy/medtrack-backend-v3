package com.coderaah.medtrack.patient.controller;

import com.coderaah.medtrack.common.exception.GlobalExceptionHandler;
import com.coderaah.medtrack.patient.domain.PatientConditionStatus;
import com.coderaah.medtrack.patient.dto.ConditionRequest;
import com.coderaah.medtrack.patient.dto.ConditionResponse;
import com.coderaah.medtrack.patient.dto.ConditionStatusRequest;
import com.coderaah.medtrack.patient.dto.ConditionUpdateRequest;
import com.coderaah.medtrack.patient.exception.ConditionNotFoundException;
import com.coderaah.medtrack.patient.exception.PatientNotFoundException;
import com.coderaah.medtrack.patient.service.ConditionService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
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

@WebMvcTest(ConditionController.class)
@Import(GlobalExceptionHandler.class)
class ConditionControllerTest {

    @Autowired
    MockMvc mockMvc;

    @Autowired
    ObjectMapper mapper;

    @MockitoBean
    ConditionService conditionService;

    private final ConditionRequest request = new ConditionRequest(
            "Hypertension", "I10", LocalDate.of(2025, 5, 20),
            PatientConditionStatus.ACTIVE, "Uses tablets");

    private final ConditionUpdateRequest updateRequest = new ConditionUpdateRequest(
            "Hypertension", "I10", LocalDate.of(2025, 5, 20), "Uses tablets");

    private final ConditionResponse response = new ConditionResponse(
            1L, "Hypertension", "I10", LocalDate.of(2025, 5, 20),
            PatientConditionStatus.ACTIVE, "Uses tablets");

    // All endpoints work -> correct status codes AND correct JSON
    @Test
    void endpoints_success() throws Exception {
        ConditionResponse resolved = new ConditionResponse(
                1L, "Hypertension", "I10", LocalDate.of(2025, 5, 20),
                PatientConditionStatus.RESOLVED, "Uses tablets");

        when(conditionService.createCondition(eq(1L), any())).thenReturn(response);
        when(conditionService.getConditions(1L, null)).thenReturn(List.of(response));
        when(conditionService.getConditions(1L, PatientConditionStatus.ACTIVE)).thenReturn(List.of(response));
        when(conditionService.updateCondition(eq(1L), eq(5L), any())).thenReturn(response);
        when(conditionService.changeStatus(eq(1L), eq(5L), any())).thenReturn(resolved);

        mockMvc.perform(post("/api/patients/1/conditions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.conditionName").value("Hypertension"))
                .andExpect(jsonPath("$.conditionCode").value("I10"))
                .andExpect(jsonPath("$.diagnosedAt").value("2025-05-20"))
                .andExpect(jsonPath("$.status").value("ACTIVE"));

        mockMvc.perform(get("/api/patients/1/conditions"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].conditionName").value("Hypertension"));

        mockMvc.perform(get("/api/patients/1/conditions").param("status", "ACTIVE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].status").value("ACTIVE"));

        mockMvc.perform(put("/api/patients/1/conditions/5")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(updateRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.conditionName").value("Hypertension"));

        mockMvc.perform(patch("/api/patients/1/conditions/5/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(new ConditionStatusRequest(PatientConditionStatus.RESOLVED))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("RESOLVED"));
    }

    // Invalid data -> 400, unknown patient or condition -> 404
    @Test
    void validationAndNotFound_failure() throws Exception {
        ConditionRequest invalid = new ConditionRequest("", null, null, null, null);
        when(conditionService.createCondition(eq(99L), any())).thenThrow(new PatientNotFoundException(99L));
        when(conditionService.updateCondition(eq(1L), eq(5L), any())).thenThrow(new ConditionNotFoundException(5L));

        mockMvc.perform(post("/api/patients/1/conditions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(invalid)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details.conditionName").value("Condition name is required"))
                .andExpect(jsonPath("$.details.status").value("Status is required"));

        mockMvc.perform(patch("/api/patients/1/conditions/5/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"WRONG\"}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/patients/99/conditions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(request)))
                .andExpect(status().isNotFound());

        mockMvc.perform(put("/api/patients/1/conditions/5")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(updateRequest)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Condition not found with id: 5"));
    }
}