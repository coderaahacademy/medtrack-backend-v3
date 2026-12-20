package com.coderaah.medtrack.prescription;

import com.coderaah.medtrack.prescription.controller.PrescriptionController;
import com.coderaah.medtrack.prescription.domain.PrescriptionStatus;
import com.coderaah.medtrack.prescription.dto.PrescriptionItemResponse;
import com.coderaah.medtrack.prescription.dto.PrescriptionResponse;
import com.coderaah.medtrack.prescription.dto.PrescriptionStatusHistoryResponse;
import com.coderaah.medtrack.prescription.service.PrescriptionService;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(PrescriptionController.class)
class PrescriptionControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private PrescriptionService prescriptionService;

    @Test
    void returnsPrescriptionWithItemsWhenItExists() throws Exception {
        var item = new PrescriptionItemResponse(
                3L, 7L, "Test dosage", "Test frequency", null, null, 2, null);
        var response = new PrescriptionResponse(
                1L, 10L, PrescriptionStatus.DRAFT, "Test notes",
                null, null, List.of(item));

        when(prescriptionService.getPrescription(1L)).thenReturn(Optional.of(response));

        mockMvc.perform(get("/api/prescriptions/{id}", 1L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.visitId").value(10))
                .andExpect(jsonPath("$.status").value("DRAFT"))
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].medicationId").value(7))
                .andExpect(jsonPath("$.items[0].quantityPrescribed").value(2));
    }

    @Test
    void returnsNotFoundWhenPrescriptionDoesNotExist() throws Exception {
        when(prescriptionService.getPrescription(99L)).thenReturn(Optional.empty());

        mockMvc.perform(get("/api/prescriptions/{id}", 99L))
                .andExpect(status().isNotFound());
    }

    @Test
    void returnsStatusHistoryForExistingPrescription() throws Exception {
        var transition = new PrescriptionStatusHistoryResponse(
                PrescriptionStatus.DRAFT,
                PrescriptionStatus.ISSUED,
                LocalDateTime.of(2026, 12, 20, 10, 0),
                "Issued during visit",
                7L);
        when(prescriptionService.getPrescriptionHistory(1L))
                .thenReturn(Optional.of(List.of(transition)));

        mockMvc.perform(get("/api/prescriptions/{id}/history", 1L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].previousStatus").value("DRAFT"))
                .andExpect(jsonPath("$[0].newStatus").value("ISSUED"))
                .andExpect(jsonPath("$[0].changedAt").exists())
                .andExpect(jsonPath("$[0].reason").value("Issued during visit"))
                .andExpect(jsonPath("$[0].changedByUserId").value(7));
    }

    @Test
    void returnsEmptyHistoryForExistingPrescriptionWithoutTransitions() throws Exception {
        when(prescriptionService.getPrescriptionHistory(1L)).thenReturn(Optional.of(List.of()));

        mockMvc.perform(get("/api/prescriptions/{id}/history", 1L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void returnsNotFoundForHistoryOfMissingPrescription() throws Exception {
        when(prescriptionService.getPrescriptionHistory(99L)).thenReturn(Optional.empty());

        mockMvc.perform(get("/api/prescriptions/{id}/history", 99L))
                .andExpect(status().isNotFound());
    }
}
