package com.coderaah.medtrack.prescription;

import com.coderaah.medtrack.common.exception.GlobalExceptionHandler;
import com.coderaah.medtrack.prescription.controller.PrescriptionController;
import com.coderaah.medtrack.prescription.domain.PrescriptionStatus;
import com.coderaah.medtrack.prescription.dto.CreatePrescriptionRequest;
import com.coderaah.medtrack.prescription.dto.PrescriptionItemRequest;
import com.coderaah.medtrack.prescription.dto.PrescriptionItemResponse;
import com.coderaah.medtrack.prescription.dto.PrescriptionResponse;
import com.coderaah.medtrack.prescription.dto.PrescriptionStatusHistoryResponse;
import com.coderaah.medtrack.prescription.exception.InactiveMedicationException;
import com.coderaah.medtrack.prescription.exception.InvalidPrescriptionRequestException;
import com.coderaah.medtrack.prescription.exception.InvalidPrescriptionStateException;
import com.coderaah.medtrack.prescription.exception.PrescriptionItemNotFoundException;
import com.coderaah.medtrack.prescription.exception.PrescriptionNotFoundException;
import com.coderaah.medtrack.prescription.exception.PrescriptionVisitNotFoundException;
import com.coderaah.medtrack.prescription.service.PrescriptionService;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(PrescriptionController.class)
@Import(GlobalExceptionHandler.class)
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

        when(prescriptionService.getPrescription(1L)).thenReturn(response);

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
        when(prescriptionService.getPrescription(99L)).thenThrow(new PrescriptionNotFoundException(99L));

        mockMvc.perform(get("/api/prescriptions/{id}", 99L))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Not Found"))
                .andExpect(jsonPath("$.message").value("Prescription not found with id: 99"));
    }

    @Test
    void createsDraftWithoutNotesOrIssueTimestamp() throws Exception {
        var response = new PrescriptionResponse(
                1L, 10L, PrescriptionStatus.DRAFT, null, null, null, List.of());
        when(prescriptionService.createDraft(10L, new CreatePrescriptionRequest(null)))
                .thenReturn(response);

        mockMvc.perform(post("/api/visits/{visitId}/prescriptions", 10L))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/prescriptions/1"))
                .andExpect(jsonPath("$.status").value("DRAFT"))
                .andExpect(jsonPath("$.issuedAt").doesNotExist());
    }

    @Test
    void returnsNotFoundWhenCreatingDraftForUnknownVisit() throws Exception {
        when(prescriptionService.createDraft(99L, new CreatePrescriptionRequest(null)))
                .thenThrow(new PrescriptionVisitNotFoundException(99L));

        mockMvc.perform(post("/api/visits/{visitId}/prescriptions", 99L))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Visit not found with id: 99"));
    }

    @Test
    void addsUpdatesAndRemovesDraftItemsThroughTheItemEndpoints() throws Exception {
        var request = new PrescriptionItemRequest(7L, "Test dose", "Daily", null, null, 2, null);
        var response = new PrescriptionItemResponse(3L, 7L, "Test dose", "Daily", null, null, 2, null);
        when(prescriptionService.addItem(1L, request)).thenReturn(response);
        when(prescriptionService.updateItem(1L, 3L, request)).thenReturn(response);
        String body = """
                {"medicationId":7,"dosage":"Test dose","frequency":"Daily","quantityPrescribed":2}
                """;

        mockMvc.perform(post("/api/prescriptions/1/items").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(3));
        mockMvc.perform(put("/api/prescriptions/1/items/3").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.quantityPrescribed").value(2));
        mockMvc.perform(delete("/api/prescriptions/1/items/3"))
                .andExpect(status().isNoContent());

        verify(prescriptionService).removeItem(1L, 3L);
    }

    @Test
    void rejectsInvalidItemFields() throws Exception {
        String body = """
                {"dosage":" ","frequency":" ","quantityPrescribed":0,"durationDays":-1}
                """;

        mockMvc.perform(post("/api/prescriptions/1/items").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details.medicationId").exists())
                .andExpect(jsonPath("$.details.dosage").exists())
                .andExpect(jsonPath("$.details.frequency").exists())
                .andExpect(jsonPath("$.details.quantityPrescribed").exists())
                .andExpect(jsonPath("$.details.durationDays").exists());

        verifyNoInteractions(prescriptionService);
    }

    @Test
    void listsPrescriptionsForVisit() throws Exception {
        var response = new PrescriptionResponse(
                1L, 10L, PrescriptionStatus.DRAFT, null, null, null, List.of());
        when(prescriptionService.getVisitPrescriptions(10L)).thenReturn(List.of(response));

        mockMvc.perform(get("/api/visits/{visitId}/prescriptions", 10L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1));
    }

    @Test
    void listsPrescriptionsForPatient() throws Exception {
        var response = new PrescriptionResponse(
                2L, 20L, PrescriptionStatus.DRAFT, null, null, null, List.of());
        when(prescriptionService.getPatientPrescriptions(5L)).thenReturn(List.of(response));

        mockMvc.perform(get("/api/patients/{patientId}/prescriptions", 5L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].visitId").value(20));
    }

    @Test
    void returnsAnEmptyListWhenThePatientHasNoPrescriptions() throws Exception {
        when(prescriptionService.getPatientPrescriptions(5L)).thenReturn(List.of());

        mockMvc.perform(get("/api/patients/{patientId}/prescriptions", 5L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void issuesPrescriptionWithExpiryAndPrincipal() throws Exception {
        var expiry = LocalDate.now().plusDays(7);
        var response = new PrescriptionResponse(
                1L, 10L, PrescriptionStatus.ISSUED, null, LocalDateTime.now(), expiry, List.of());
        when(prescriptionService.issue(1L, expiry, "doctor@example.test")).thenReturn(response);

        mockMvc.perform(patch("/api/prescriptions/1/issue")
                        .principal(() -> "doctor@example.test")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"expiresAt":"%s"}
                                """.formatted(expiry)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ISSUED"))
                .andExpect(jsonPath("$.issuedAt").exists());
    }

    @Test
    void cancelsPrescriptionWithReason() throws Exception {
        var response = new PrescriptionResponse(
                1L, 10L, PrescriptionStatus.CANCELLED, null, null, null, List.of());
        when(prescriptionService.cancel(1L, "Test reason", null)).thenReturn(response);

        mockMvc.perform(patch("/api/prescriptions/1/cancel")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"reason":"Test reason"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));
    }

    @Test
    void rejectsBlankCancellationReason() throws Exception {
        mockMvc.perform(patch("/api/prescriptions/1/cancel")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"reason":" "}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details.reason").exists());

        verifyNoInteractions(prescriptionService);
    }

    @Test
    void returnsStatusHistoryForExistingPrescription() throws Exception {
        var transition = new PrescriptionStatusHistoryResponse(
                PrescriptionStatus.DRAFT,
                PrescriptionStatus.ISSUED,
                LocalDateTime.of(2026, 12, 20, 10, 0),
                "Issued during visit",
                7L);
        when(prescriptionService.getPrescriptionHistory(1L)).thenReturn(List.of(transition));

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
        when(prescriptionService.getPrescriptionHistory(1L)).thenReturn(List.of());

        mockMvc.perform(get("/api/prescriptions/{id}/history", 1L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void returnsNotFoundForHistoryOfMissingPrescription() throws Exception {
        when(prescriptionService.getPrescriptionHistory(99L)).thenThrow(new PrescriptionNotFoundException(99L));

        mockMvc.perform(get("/api/prescriptions/{id}/history", 99L))
                .andExpect(status().isNotFound());
    }

    @Test
    void returnsConflictForInvalidStateTransitions() throws Exception {
        when(prescriptionService.issue(1L, null, null))
                .thenThrow(new InvalidPrescriptionStateException("Prescription must be a draft"));
        when(prescriptionService.cancel(1L, "Test reason", null))
                .thenThrow(new InvalidPrescriptionStateException("Cannot cancel a prescription with status FULFILLED"));

        mockMvc.perform(patch("/api/prescriptions/1/issue"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("Conflict"))
                .andExpect(jsonPath("$.message").value("Prescription must be a draft"));
        mockMvc.perform(patch("/api/prescriptions/1/cancel")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"Test reason\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Cannot cancel a prescription with status FULFILLED"));
    }

    @Test
    void returnsBadRequestForExpiryBeforeIssueDate() throws Exception {
        var past = LocalDate.now().minusDays(1);
        when(prescriptionService.issue(1L, past, null))
                .thenThrow(new InvalidPrescriptionRequestException("Expiration date cannot precede issue date"));

        mockMvc.perform(patch("/api/prescriptions/1/issue")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"expiresAt\":\"%s\"}".formatted(past)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Expiration date cannot precede issue date"));
    }

    @Test
    void returnsBadRequestForInactiveMedicationAndNotFoundForMissingItem() throws Exception {
        var request = new PrescriptionItemRequest(7L, "Test dose", "Daily", null, null, 2, null);
        when(prescriptionService.addItem(1L, request)).thenThrow(new InactiveMedicationException(7L));
        when(prescriptionService.updateItem(1L, 3L, request)).thenThrow(new PrescriptionItemNotFoundException(3L));
        String body = "{\"medicationId\":7,\"dosage\":\"Test dose\",\"frequency\":\"Daily\",\"quantityPrescribed\":2}";

        mockMvc.perform(post("/api/prescriptions/1/items").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Medication is not active: 7"));
        mockMvc.perform(put("/api/prescriptions/1/items/3").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Prescription item not found with id: 3"));
    }

    @Test
    void rejectsOversizedNotesOnDraftCreation() throws Exception {
        String body = "{\"notes\":\"%s\"}".formatted("x".repeat(2001));

        mockMvc.perform(post("/api/visits/10/prescriptions").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details.notes").exists());

        verifyNoInteractions(prescriptionService);
    }
}
