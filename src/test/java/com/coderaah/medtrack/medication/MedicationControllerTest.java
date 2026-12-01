package com.coderaah.medtrack.medication;

import com.coderaah.medtrack.common.exception.GlobalExceptionHandler;
import com.coderaah.medtrack.medication.controller.MedicationController;
import com.coderaah.medtrack.medication.domain.DosageForm;
import com.coderaah.medtrack.medication.dto.MedicationRequest;
import com.coderaah.medtrack.medication.dto.MedicationResponse;
import com.coderaah.medtrack.medication.dto.MedicationStatusRequest;
import com.coderaah.medtrack.medication.exception.MedicationNotFoundException;
import com.coderaah.medtrack.medication.service.MedicationService;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(MedicationController.class)
@Import(GlobalExceptionHandler.class)
class MedicationControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private MedicationService medicationService;

    private final MedicationRequest validRequest = new MedicationRequest(
            "Amoxicillin", "Amoxil", "500", "mg", DosageForm.CAPSULE, "Pfizer"
    );

    private final MedicationResponse sampleResponse = new MedicationResponse(
            1L, "Amoxicillin", "Amoxil", "500", "mg", DosageForm.CAPSULE, "Pfizer",
            true, LocalDateTime.now(), LocalDateTime.now()
    );

    @Test
    void shouldSupportCreateRetrieveSearchFilterUpdateAndStatusEndpoints() throws Exception {
        MedicationResponse inactiveResponse = new MedicationResponse(
                1L, "Amoxicillin", "Amoxil", "500", "mg", DosageForm.CAPSULE, "Pfizer",
                false, LocalDateTime.now(), LocalDateTime.now()
        );

        when(medicationService.createMedication(any())).thenReturn(sampleResponse);
        when(medicationService.getMedicationById(1L)).thenReturn(sampleResponse);
        when(medicationService.getAllMedications(null, "amox")).thenReturn(List.of(sampleResponse));
        when(medicationService.getAllMedications(true, null)).thenReturn(List.of(sampleResponse));
        when(medicationService.updateMedication(eq(1L), any())).thenReturn(sampleResponse);
        when(medicationService.updateMedicationStatus(eq(1L), any())).thenReturn(inactiveResponse);

        mockMvc.perform(post("/api/medications")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validRequest)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.genericName").value("Amoxicillin"));

        mockMvc.perform(get("/api/medications/1"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/medications").param("search", "amox"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].genericName").value("Amoxicillin"));

        mockMvc.perform(get("/api/medications").param("active", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].active").value(true));

        mockMvc.perform(put("/api/medications/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validRequest)))
                .andExpect(status().isOk());

        mockMvc.perform(patch("/api/medications/1/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new MedicationStatusRequest(false))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(false));
    }

    @Test
    void shouldReturn400WhenRequiredFieldsInvalid() throws Exception {
        MedicationRequest invalidRequest = new MedicationRequest(
                "", null, "", "", null, null
        );

        mockMvc.perform(post("/api/medications")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidRequest)))
                .andExpect(status().isBadRequest());

        mockMvc.perform(patch("/api/medications/1/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new MedicationStatusRequest(null))))
                .andExpect(status().isBadRequest());
    }

    @Test
    void shouldReturn404WhenMedicationUnknown() throws Exception {
        when(medicationService.getMedicationById(99L))
                .thenThrow(new MedicationNotFoundException(99L));

        mockMvc.perform(get("/api/medications/99"))
                .andExpect(status().isNotFound());
    }
}
