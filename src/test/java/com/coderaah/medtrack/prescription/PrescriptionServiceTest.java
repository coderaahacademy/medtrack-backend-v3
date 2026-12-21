package com.coderaah.medtrack.prescription;

import com.coderaah.medtrack.identity.domain.UserAccount;
import com.coderaah.medtrack.identity.repository.UserAccountRepository;
import com.coderaah.medtrack.medication.domain.Medication;
import com.coderaah.medtrack.medication.exception.MedicationNotFoundException;
import com.coderaah.medtrack.medication.repository.MedicationRepository;
import com.coderaah.medtrack.prescription.domain.Prescription;
import com.coderaah.medtrack.prescription.domain.PrescriptionItem;
import com.coderaah.medtrack.prescription.domain.PrescriptionStatus;
import com.coderaah.medtrack.prescription.domain.PrescriptionStatusHistory;
import com.coderaah.medtrack.prescription.dto.CreatePrescriptionRequest;
import com.coderaah.medtrack.prescription.dto.PrescriptionItemRequest;
import com.coderaah.medtrack.prescription.dto.PrescriptionItemResponse;
import com.coderaah.medtrack.prescription.dto.PrescriptionResponse;
import com.coderaah.medtrack.prescription.exception.InactiveMedicationException;
import com.coderaah.medtrack.prescription.exception.InvalidPrescriptionRequestException;
import com.coderaah.medtrack.prescription.exception.InvalidPrescriptionStateException;
import com.coderaah.medtrack.prescription.exception.PrescriptionItemNotFoundException;
import com.coderaah.medtrack.prescription.exception.PrescriptionNotFoundException;
import com.coderaah.medtrack.prescription.exception.PrescriptionVisitNotFoundException;
import com.coderaah.medtrack.prescription.repository.PrescriptionItemRepository;
import com.coderaah.medtrack.prescription.repository.PrescriptionRepository;
import com.coderaah.medtrack.prescription.repository.PrescriptionStatusHistoryRepository;
import com.coderaah.medtrack.prescription.service.PrescriptionService;
import com.coderaah.medtrack.visit.domain.Visit;
import com.coderaah.medtrack.visit.repository.VisitRepository;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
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

    @Mock
    private UserAccountRepository userAccountRepository;

    @Mock
    private PrescriptionStatusHistoryRepository historyRepository;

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

        assertThrows(PrescriptionVisitNotFoundException.class,
                () -> prescriptionService.createDraft(99L, new CreatePrescriptionRequest(null)));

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

        assertThrows(PrescriptionItemNotFoundException.class, () -> prescriptionService.removeItem(1L, 4L));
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
        assertThrows(InactiveMedicationException.class, () -> prescriptionService.addItem(1L, request));
        verifyNoInteractions(itemRepository);
    }

    @Test
    void rejectsAllItemEditsAfterIssue() {
        var prescription = new Prescription(new Visit(), PrescriptionStatus.ISSUED, LocalDateTime.now());
        when(prescriptionRepository.findForUpdateById(1L)).thenReturn(Optional.of(prescription));
        var request = new PrescriptionItemRequest(7L, "Test dose", "Daily", null, null, 2, null);

        assertThrows(InvalidPrescriptionStateException.class, () -> prescriptionService.addItem(1L, request));
        assertThrows(InvalidPrescriptionStateException.class,
                () -> prescriptionService.updateItem(1L, 3L, request));
        assertThrows(InvalidPrescriptionStateException.class, () -> prescriptionService.removeItem(1L, 3L));
        verifyNoInteractions(itemRepository, medicationRepository);
    }

    @Test
    void issuesDraftWithItemsAndRecordsActorAndTimestamp() {
        var prescription = new Prescription(new Visit(), PrescriptionStatus.DRAFT, null);
        var medication = new Medication();
        var item = new PrescriptionItem(prescription, medication, "Test dose", "Daily", 2);
        var actor = new UserAccount();
        var expiry = LocalDate.now().plusDays(1);
        when(prescriptionRepository.findForUpdateById(1L)).thenReturn(Optional.of(prescription));
        when(itemRepository.findAllByPrescription_Id(1L)).thenReturn(List.of(item));
        when(userAccountRepository.findByEmail("doctor@example.test")).thenReturn(Optional.of(actor));

        var response = prescriptionService.issue(1L, expiry, "doctor@example.test");

        assertEquals(PrescriptionStatus.ISSUED, response.status());
        assertNotNull(response.issuedAt());
        assertEquals(expiry, response.expiresAt());
        assertEquals(1, response.items().size());
        var history = savedHistory();
        assertEquals(prescription, history.getPrescription());
        assertEquals(PrescriptionStatus.DRAFT, history.getOldStatus());
        assertEquals(PrescriptionStatus.ISSUED, history.getNewStatus());
        assertEquals(response.issuedAt(), history.getChangedAt());
        assertEquals(actor, history.getChangedByUser());
    }

    @Test
    void rejectsIssuingEmptyDraft() {
        var prescription = new Prescription(new Visit(), PrescriptionStatus.DRAFT, null);
        when(prescriptionRepository.findForUpdateById(1L)).thenReturn(Optional.of(prescription));
        when(itemRepository.findAllByPrescription_Id(1L)).thenReturn(List.of());

        assertThrows(InvalidPrescriptionStateException.class, () -> prescriptionService.issue(1L, null, null));

        assertNull(prescription.getIssuedAt());
        verifyNoInteractions(historyRepository);
    }

    @Test
    void rejectsExpiryBeforeIssueDate() {
        var prescription = new Prescription(new Visit(), PrescriptionStatus.DRAFT, null);
        when(prescriptionRepository.findForUpdateById(1L)).thenReturn(Optional.of(prescription));
        when(itemRepository.findAllByPrescription_Id(1L)).thenReturn(List.of(new PrescriptionItem()));

        assertThrows(InvalidPrescriptionRequestException.class,
                () -> prescriptionService.issue(1L, LocalDate.now().minusDays(1), null));

        assertEquals(PrescriptionStatus.DRAFT, prescription.getStatus());
        verifyNoInteractions(historyRepository);
    }

    @ParameterizedTest
    @EnumSource(value = PrescriptionStatus.class, names = "DRAFT", mode = EnumSource.Mode.EXCLUDE)
    void rejectsIssuingAnyNonDraftStatus(PrescriptionStatus status) {
        var prescription = new Prescription(new Visit(), status, null);
        when(prescriptionRepository.findForUpdateById(1L)).thenReturn(Optional.of(prescription));

        assertThrows(InvalidPrescriptionStateException.class, () -> prescriptionService.issue(1L, null, null));

        verifyNoInteractions(itemRepository, historyRepository);
    }

    @ParameterizedTest
    @EnumSource(value = PrescriptionStatus.class, names = {"DRAFT", "ISSUED"})
    void cancelsDraftOrIssuedPrescriptionAndRecordsReason(PrescriptionStatus status) {
        var prescription = new Prescription(new Visit(), status, null);
        when(prescriptionRepository.findForUpdateById(1L)).thenReturn(Optional.of(prescription));

        var response = prescriptionService.cancel(1L, "Test reason", null);

        assertEquals(PrescriptionStatus.CANCELLED, response.status());
        assertNotNull(prescription.getCancelledAt());
        assertEquals("Test reason", prescription.getCancellationReason());
        var history = savedHistory();
        assertEquals(status, history.getOldStatus());
        assertEquals(PrescriptionStatus.CANCELLED, history.getNewStatus());
        assertEquals(prescription.getCancelledAt(), history.getChangedAt());
        assertEquals("Test reason", history.getReason());
        assertNull(history.getChangedByUser());
    }

    @ParameterizedTest
    @EnumSource(value = PrescriptionStatus.class, names = {"DRAFT", "ISSUED"}, mode = EnumSource.Mode.EXCLUDE)
    void rejectsCancellationFromOtherStatuses(PrescriptionStatus status) {
        var prescription = new Prescription(new Visit(), status, null);
        when(prescriptionRepository.findForUpdateById(1L)).thenReturn(Optional.of(prescription));

        assertThrows(InvalidPrescriptionStateException.class,
                () -> prescriptionService.cancel(1L, "Test reason", null));

        assertNull(prescription.getCancelledAt());
        verifyNoInteractions(historyRepository);
    }

    @Test
    void recordsExpiryTransitionWhenIssuedPrescriptionIsReadAfterExpiryDate() {
        var expiresAt = LocalDate.now().minusDays(1);
        var prescription = new Prescription(new Visit(), PrescriptionStatus.ISSUED,
                LocalDateTime.now().minusDays(2), expiresAt, null);
        prescription.setId(1L);
        when(prescriptionRepository.findById(1L)).thenReturn(Optional.of(prescription));
        when(prescriptionRepository.findForUpdateById(1L)).thenReturn(Optional.of(prescription));

        assertEquals(PrescriptionStatus.EXPIRED, prescriptionService.getPrescription(1L).status());

        var history = savedHistory();
        assertEquals(PrescriptionStatus.ISSUED, history.getOldStatus());
        assertEquals(PrescriptionStatus.EXPIRED, history.getNewStatus());
        assertEquals(expiresAt.plusDays(1).atStartOfDay(), history.getChangedAt());
        assertEquals("Prescription expired", history.getReason());
        assertNull(history.getChangedByUser());
    }

    @Test
    void recordsExpiryOnlyOnceAcrossRepeatedReads() {
        var prescription = new Prescription(new Visit(), PrescriptionStatus.ISSUED,
                LocalDateTime.now().minusDays(2), LocalDate.now().minusDays(1), null);
        prescription.setId(1L);
        when(prescriptionRepository.findById(1L)).thenReturn(Optional.of(prescription));
        when(prescriptionRepository.findForUpdateById(1L)).thenReturn(Optional.of(prescription));

        prescriptionService.getPrescription(1L);
        prescriptionService.getPrescription(1L);

        verify(historyRepository, times(1)).save(any(PrescriptionStatusHistory.class));
    }

    @Test
    void doesNotExpireIssuedPrescriptionOnItsExpirationDate() {
        var prescription = new Prescription(new Visit(), PrescriptionStatus.ISSUED,
                LocalDateTime.now().minusDays(2), LocalDate.now(), null);
        prescription.setId(1L);
        when(prescriptionRepository.findById(1L)).thenReturn(Optional.of(prescription));

        assertEquals(PrescriptionStatus.ISSUED, prescriptionService.getPrescription(1L).status());
        verifyNoInteractions(historyRepository);
    }

    @Test
    void expiresOverduePrescriptionsWhenListingAndRecordsHistoryWhenRequested() {
        var prescription = new Prescription(new Visit(), PrescriptionStatus.ISSUED,
                LocalDateTime.now().minusDays(2), LocalDate.now().minusDays(1), null);
        prescription.setId(1L);
        when(prescriptionRepository.findAllByVisit_Id(10L)).thenReturn(List.of(prescription));
        when(prescriptionRepository.findById(1L)).thenReturn(Optional.of(prescription));
        when(prescriptionRepository.findForUpdateById(1L)).thenReturn(Optional.of(prescription));
        when(itemRepository.findAllByPrescription_IdIn(List.of(1L))).thenReturn(List.of());

        assertEquals(PrescriptionStatus.EXPIRED,
                prescriptionService.getVisitPrescriptions(10L).getFirst().status());
        prescriptionService.getPrescriptionHistory(1L);

        verify(historyRepository, times(1)).save(any(PrescriptionStatusHistory.class));
    }

    @Test
    void rejectsCancellingAnExpiredPrescriptionButKeepsTheExpiryTransition() {
        var prescription = new Prescription(new Visit(), PrescriptionStatus.ISSUED,
                LocalDateTime.now().minusDays(2), LocalDate.now().minusDays(1), null);
        prescription.setId(1L);
        when(prescriptionRepository.findForUpdateById(1L)).thenReturn(Optional.of(prescription));

        assertThrows(InvalidPrescriptionStateException.class,
                () -> prescriptionService.cancel(1L, "Test reason", null));

        assertEquals(PrescriptionStatus.EXPIRED, prescription.getStatus());
        assertNull(prescription.getCancelledAt());
        assertEquals(PrescriptionStatus.EXPIRED, savedHistory().getNewStatus());
    }

    @Test
    void allowsEditingAnItemWhoseMedicationWasDeactivatedLater() {
        var prescription = new Prescription(new Visit(), PrescriptionStatus.DRAFT, null);
        var deactivated = new Medication();
        deactivated.setId(7L);
        deactivated.setActive(false);
        var item = new PrescriptionItem(prescription, deactivated, "Old dose", "Weekly", 1);
        item.setId(3L);
        var request = new PrescriptionItemRequest(7L, "New dose", "Daily", null, null, 2, null);
        when(prescriptionRepository.findForUpdateById(1L)).thenReturn(Optional.of(prescription));
        when(itemRepository.findByIdAndPrescription_Id(3L, 1L)).thenReturn(Optional.of(item));

        assertEquals("New dose", prescriptionService.updateItem(1L, 3L, request).dosage());
        verifyNoInteractions(medicationRepository);
    }

    @Test
    void rejectsSwitchingAnItemToAnInactiveMedication() {
        var prescription = new Prescription(new Visit(), PrescriptionStatus.DRAFT, null);
        var current = new Medication();
        current.setId(7L);
        var inactive = new Medication();
        inactive.setId(8L);
        inactive.setActive(false);
        var item = new PrescriptionItem(prescription, current, "Old dose", "Weekly", 1);
        var request = new PrescriptionItemRequest(8L, "New dose", "Daily", null, null, 2, null);
        when(prescriptionRepository.findForUpdateById(1L)).thenReturn(Optional.of(prescription));
        when(itemRepository.findByIdAndPrescription_Id(3L, 1L)).thenReturn(Optional.of(item));
        when(medicationRepository.findById(8L)).thenReturn(Optional.of(inactive));

        assertThrows(InactiveMedicationException.class, () -> prescriptionService.updateItem(1L, 3L, request));
        assertEquals("Old dose", item.getDosage());
    }

    @Test
    void rejectsItemOwnedByAnotherPrescriptionOnUpdate() {
        var prescription = new Prescription(new Visit(), PrescriptionStatus.DRAFT, null);
        var request = new PrescriptionItemRequest(7L, "Test dose", "Daily", null, null, 2, null);
        when(prescriptionRepository.findForUpdateById(1L)).thenReturn(Optional.of(prescription));
        when(itemRepository.findByIdAndPrescription_Id(3L, 1L)).thenReturn(Optional.empty());

        assertThrows(PrescriptionItemNotFoundException.class,
                () -> prescriptionService.updateItem(1L, 3L, request));
    }

    private PrescriptionStatusHistory savedHistory() {
        var captor = ArgumentCaptor.forClass(PrescriptionStatusHistory.class);
        verify(historyRepository).save(captor.capture());
        return captor.getValue();
    }

    @Test
    void mapsPrescriptionAndItemsToResponse() {
        var issuedAt = LocalDateTime.of(2026, 12, 20, 10, 0);
        var expiresAt = LocalDate.now().plusDays(7);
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

        assertEquals(expected, prescriptionService.getPrescription(1L));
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
    void rejectsReadingMissingPrescriptionWithoutLoadingItems() {
        when(prescriptionRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(PrescriptionNotFoundException.class, () -> prescriptionService.getPrescription(99L));
        verifyNoInteractions(itemRepository);
    }
}
