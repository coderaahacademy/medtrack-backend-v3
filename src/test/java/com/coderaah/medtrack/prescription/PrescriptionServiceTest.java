package com.coderaah.medtrack.prescription;

import com.coderaah.medtrack.medication.domain.Medication;
import com.coderaah.medtrack.medication.exception.MedicationNotFoundException;
import com.coderaah.medtrack.medication.repository.MedicationRepository;
import com.coderaah.medtrack.prescription.domain.Prescription;
import com.coderaah.medtrack.prescription.domain.PrescriptionItem;
import com.coderaah.medtrack.prescription.domain.PrescriptionStatus;
import com.coderaah.medtrack.prescription.dto.CreatePrescriptionRequest;
import com.coderaah.medtrack.prescription.dto.PrescriptionItemRequest;
import com.coderaah.medtrack.prescription.dto.PrescriptionItemResponse;
import com.coderaah.medtrack.prescription.dto.PrescriptionResponse;
import com.coderaah.medtrack.prescription.repository.PrescriptionItemRepository;
import com.coderaah.medtrack.prescription.repository.PrescriptionRepository;
import com.coderaah.medtrack.prescription.service.PrescriptionService;
import com.coderaah.medtrack.visit.domain.Visit;
import com.coderaah.medtrack.visit.repository.VisitRepository;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PrescriptionServiceTest {

    @Mock
    private PrescriptionRepository prescriptionRepository;

    @Mock
    private PrescriptionItemRepository itemRepository;

    @Mock
    private VisitRepository visitRepository;

    @Mock
    private MedicationRepository medicationRepository;

    @InjectMocks
    private PrescriptionService prescriptionService;

    @Test
    void savesDraftWithVisitAndWithoutIssueTimestamp() {
        var visit = new Visit();
        visit.setId(10L);
        when(visitRepository.findById(10L)).thenReturn(Optional.of(visit));
        when(prescriptionRepository.save(any(Prescription.class))).thenAnswer(invocation -> {
            Prescription draft = invocation.getArgument(0);
            assertEquals(visit, draft.getVisit());
            assertEquals(PrescriptionStatus.DRAFT, draft.getStatus());
            assertNull(draft.getIssuedAt());
            draft.setId(1L);
            return draft;
        });

        var result = prescriptionService.createDraft(10L, new CreatePrescriptionRequest("Test notes"));

        assertEquals(new PrescriptionResponse(1L, 10L, PrescriptionStatus.DRAFT,
                "Test notes", null, null, List.of()), result);
    }

    @Test
    void rejectsDraftCreationForUnknownVisit() {
        when(visitRepository.findById(99L)).thenReturn(Optional.empty());

        var error = assertThrows(ResponseStatusException.class,
                () -> prescriptionService.createDraft(99L, new CreatePrescriptionRequest(null)));

        assertEquals(HttpStatus.NOT_FOUND, error.getStatusCode());
        verifyNoInteractions(prescriptionRepository);
    }

    @Test
    void addsAndUpdatesActiveMedicationInDraft() {
        var prescription = new Prescription(new Visit(), PrescriptionStatus.DRAFT, null);
        var medication = new Medication();
        medication.setId(7L);
        var request = new PrescriptionItemRequest(7L, "New dose", "Daily", "Oral", 5, 2, "Instructions");
        var existingItem = new PrescriptionItem(prescription, medication, "Old dose", "Weekly", 1);
        existingItem.setId(3L);

        when(prescriptionRepository.findForUpdateById(1L)).thenReturn(Optional.of(prescription));
        when(medicationRepository.findById(7L)).thenReturn(Optional.of(medication));
        when(itemRepository.findByIdAndPrescription_Id(3L, 1L)).thenReturn(Optional.of(existingItem));
        when(itemRepository.save(any(PrescriptionItem.class))).thenAnswer(invocation -> {
            PrescriptionItem item = invocation.getArgument(0);
            assertEquals(prescription, item.getPrescription());
            item.setId(4L);
            return item;
        });

        assertEquals(new PrescriptionItemResponse(4L, 7L, "New dose", "Daily", "Oral", 5, 2, "Instructions"),
                prescriptionService.addItem(1L, request));
        assertEquals(new PrescriptionItemResponse(3L, 7L, "New dose", "Daily", "Oral", 5, 2, "Instructions"),
                prescriptionService.updateItem(1L, 3L, request));
    }

    @Test
    void removesOnlyItemsOwnedByTheDraft() {
        var prescription = new Prescription(new Visit(), PrescriptionStatus.DRAFT, null);
        var item = new PrescriptionItem();
        when(prescriptionRepository.findForUpdateById(1L)).thenReturn(Optional.of(prescription));
        when(itemRepository.findByIdAndPrescription_Id(3L, 1L)).thenReturn(Optional.of(item));

        prescriptionService.removeItem(1L, 3L);
        verify(itemRepository).delete(item);

        var error = assertThrows(ResponseStatusException.class, () -> prescriptionService.removeItem(1L, 4L));
        assertEquals(HttpStatus.NOT_FOUND, error.getStatusCode());
    }

    @Test
    void rejectsMissingAndInactiveMedications() {
        var prescription = new Prescription(new Visit(), PrescriptionStatus.DRAFT, null);
        var inactiveMedication = new Medication();
        inactiveMedication.setActive(false);
        var request = new PrescriptionItemRequest(7L, "Test dose", "Daily", null, null, 2, null);

        when(prescriptionRepository.findForUpdateById(1L)).thenReturn(Optional.of(prescription));
        when(medicationRepository.findById(7L)).thenReturn(Optional.empty(), Optional.of(inactiveMedication));

        assertThrows(MedicationNotFoundException.class, () -> prescriptionService.addItem(1L, request));
        var error = assertThrows(ResponseStatusException.class, () -> prescriptionService.addItem(1L, request));
        assertEquals(HttpStatus.BAD_REQUEST, error.getStatusCode());
        verifyNoInteractions(itemRepository);
    }

    @Test
    void rejectsAllItemEditsAfterIssue() {
        var prescription = new Prescription(new Visit(), PrescriptionStatus.ISSUED, LocalDateTime.now());
        when(prescriptionRepository.findForUpdateById(1L)).thenReturn(Optional.of(prescription));
        var request = new PrescriptionItemRequest(7L, "Test dose", "Daily", null, null, 2, null);

        assertEquals(HttpStatus.CONFLICT, assertThrows(ResponseStatusException.class,
                () -> prescriptionService.addItem(1L, request)).getStatusCode());
        assertEquals(HttpStatus.CONFLICT, assertThrows(ResponseStatusException.class,
                () -> prescriptionService.updateItem(1L, 3L, request)).getStatusCode());
        assertEquals(HttpStatus.CONFLICT, assertThrows(ResponseStatusException.class,
                () -> prescriptionService.removeItem(1L, 3L)).getStatusCode());
        verifyNoInteractions(itemRepository, medicationRepository);
    }

    @Test
    void mapsPrescriptionAndItemsToResponse() {
        var issuedAt = LocalDateTime.of(2026, 12, 20, 10, 0);
        var expiresAt = LocalDate.of(2026, 12, 27);
        var prescription = mock(Prescription.class);
        var visit = mock(Visit.class);
        var item = mock(PrescriptionItem.class);
        var medication = mock(Medication.class);

        when(prescriptionRepository.findById(1L)).thenReturn(Optional.of(prescription));
        when(prescription.getId()).thenReturn(1L);
        when(prescription.getVisit()).thenReturn(visit);
        when(visit.getId()).thenReturn(10L);
        when(prescription.getStatus()).thenReturn(PrescriptionStatus.ISSUED);
        when(prescription.getNotes()).thenReturn("Test notes");
        when(prescription.getIssuedAt()).thenReturn(issuedAt);
        when(prescription.getExpiresAt()).thenReturn(expiresAt);

        when(itemRepository.findAllByPrescription_Id(1L)).thenReturn(List.of(item));
        when(item.getId()).thenReturn(3L);
        when(item.getMedication()).thenReturn(medication);
        when(medication.getId()).thenReturn(7L);
        when(item.getDosage()).thenReturn("Test dosage");
        when(item.getFrequency()).thenReturn("Test frequency");
        when(item.getRoute()).thenReturn("Test route");
        when(item.getDurationDays()).thenReturn(4);
        when(item.getQuantityPrescribed()).thenReturn(2);
        when(item.getInstructions()).thenReturn("Test instructions");

        var expectedItem = new PrescriptionItemResponse(
                3L, 7L, "Test dosage", "Test frequency", "Test route",
                4, 2, "Test instructions");
        var expected = new PrescriptionResponse(
                1L, 10L, PrescriptionStatus.ISSUED, "Test notes",
                issuedAt, expiresAt, List.of(expectedItem));

        assertEquals(Optional.of(expected), prescriptionService.getPrescription(1L));
    }

    @Test
    void groupsItemsByPrescriptionWhenListingPatientPrescriptions() {
        var visit = new Visit();
        visit.setId(10L);
        var first = new Prescription(visit, PrescriptionStatus.DRAFT, null);
        first.setId(1L);
        var second = new Prescription(visit, PrescriptionStatus.DRAFT, null);
        second.setId(2L);
        var medication = new Medication();
        medication.setId(7L);
        var item = new PrescriptionItem(second, medication, "Test dosage", "Test frequency", 2);

        when(prescriptionRepository.findAllByVisit_Patient_Id(5L)).thenReturn(List.of(first, second));
        when(itemRepository.findAllByPrescription_IdIn(List.of(1L, 2L))).thenReturn(List.of(item));

        var responses = prescriptionService.getPatientPrescriptions(5L);

        assertEquals(2, responses.size());
        assertTrue(responses.getFirst().items().isEmpty());
        assertEquals(7L, responses.getLast().items().getFirst().medicationId());
    }

    @Test
    void returnsAnEmptyVisitListWithoutQueryingItems() {
        when(prescriptionRepository.findAllByVisit_Id(10L)).thenReturn(List.of());

        assertTrue(prescriptionService.getVisitPrescriptions(10L).isEmpty());
        verifyNoInteractions(itemRepository);
    }

    @Test
    void returnsEmptyWithoutLoadingItemsWhenPrescriptionDoesNotExist() {
        when(prescriptionRepository.findById(99L)).thenReturn(Optional.empty());

        assertTrue(prescriptionService.getPrescription(99L).isEmpty());
        verifyNoInteractions(itemRepository);
    }
}
