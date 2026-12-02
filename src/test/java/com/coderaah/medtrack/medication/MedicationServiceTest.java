package com.coderaah.medtrack.medication;

import com.coderaah.medtrack.medication.domain.DosageForm;
import com.coderaah.medtrack.medication.domain.Medication;
import com.coderaah.medtrack.medication.repository.MedicationRepository;
import com.coderaah.medtrack.medication.service.MedicationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import com.coderaah.medtrack.medication.dto.MedicationRequest;
import com.coderaah.medtrack.medication.dto.MedicationResponse;
import com.coderaah.medtrack.medication.dto.MedicationStatusRequest;
import com.coderaah.medtrack.medication.exception.MedicationNotFoundException;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;


@ExtendWith(MockitoExtension.class)
    class MedicationServiceImplTest{
        @Mock private MedicationRepository medicationRepository;
        @InjectMocks private MedicationService medicationService;
        private Medication sampleMedication;

        @BeforeEach
        void setUp(){
            sampleMedication = new Medication("Amoxicillin","Amoxil","500" ,"mg" , DosageForm.CAPSULE, "Pfizer");
            sampleMedication.setId(1L);
        }
    @Test
    void shouldCreateMedication() {
        MedicationRequest request = new MedicationRequest(
                "Amoxicillin", "Amoxil", "500", "mg", DosageForm.CAPSULE, "Pfizer"
        );
        when(medicationRepository.save(any(Medication.class))).thenReturn(sampleMedication);

        MedicationResponse response = medicationService.createMedication(request);

        assertEquals("Amoxicillin", response.genericName());
        assertTrue(response.active());
    }

    @Test
    void shouldSearchMedications() {
        when(medicationRepository.findByGenericNameContainingIgnoreCaseOrBrandNameContainingIgnoreCase("amox", "amox"))
                .thenReturn(List.of(sampleMedication));

        List<MedicationResponse> results = medicationService.getAllMedications(null, "amox");

        assertEquals(1, results.size());
        assertEquals("Amoxicillin", results.getFirst().genericName());
    }

    @Test
    void shouldFilterActiveMedications() {
        when(medicationRepository.findByActive(true)).thenReturn(List.of(sampleMedication));

        List<MedicationResponse> results = medicationService.getAllMedications(true, null);

        assertEquals(1, results.size());
        assertTrue(results.getFirst().active());
    }

    @Test
    void shouldUpdateMedication() {
        MedicationRequest updateRequest = new MedicationRequest(
                "Amoxicillin", "Amoxil", "875", "mg", DosageForm.TABLET, "Pfizer"
        );
        when(medicationRepository.findById(1L)).thenReturn(Optional.of(sampleMedication));
        when(medicationRepository.save(any(Medication.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        MedicationResponse updated = medicationService.updateMedication(1L, updateRequest);

        assertEquals("875", updated.strength());
        assertEquals(DosageForm.TABLET, updated.dosageForm());
    }

    @Test
    void shouldDeactivateMedicationWithoutDeletingAndRemainRetrievable() {
        MedicationStatusRequest statusRequest = new MedicationStatusRequest(false);
        when(medicationRepository.findById(1L)).thenReturn(Optional.of(sampleMedication));
        when(medicationRepository.save(any(Medication.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        MedicationResponse deactivated = medicationService.updateMedicationStatus(1L, statusRequest);

        assertFalse(deactivated.active());
        verify(medicationRepository, never()).delete(any(Medication.class));

        MedicationResponse retrieved = medicationService.getMedicationById(1L);
        assertEquals(1L, retrieved.id());
        assertFalse(retrieved.active());
    }

    @Test
    void shouldThrowExceptionWhenMedicationNotFound() {
        when(medicationRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(MedicationNotFoundException.class, () -> medicationService.getMedicationById(99L));
    }







}

