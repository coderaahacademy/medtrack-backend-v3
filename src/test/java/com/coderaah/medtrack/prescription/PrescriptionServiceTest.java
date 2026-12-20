package com.coderaah.medtrack.prescription;

import com.coderaah.medtrack.medication.domain.Medication;
import com.coderaah.medtrack.prescription.domain.Prescription;
import com.coderaah.medtrack.prescription.domain.PrescriptionItem;
import com.coderaah.medtrack.prescription.domain.PrescriptionStatus;
import com.coderaah.medtrack.prescription.dto.PrescriptionItemResponse;
import com.coderaah.medtrack.prescription.dto.PrescriptionResponse;
import com.coderaah.medtrack.prescription.repository.PrescriptionItemRepository;
import com.coderaah.medtrack.prescription.repository.PrescriptionRepository;
import com.coderaah.medtrack.prescription.service.PrescriptionService;
import com.coderaah.medtrack.visit.domain.Visit;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PrescriptionServiceTest {

    @Mock
    private PrescriptionRepository prescriptionRepository;

    @Mock
    private PrescriptionItemRepository itemRepository;

    @InjectMocks
    private PrescriptionService prescriptionService;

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
    void returnsEmptyWithoutLoadingItemsWhenPrescriptionDoesNotExist() {
        when(prescriptionRepository.findById(99L)).thenReturn(Optional.empty());

        assertTrue(prescriptionService.getPrescription(99L).isEmpty());
        verifyNoInteractions(itemRepository);
    }
}
