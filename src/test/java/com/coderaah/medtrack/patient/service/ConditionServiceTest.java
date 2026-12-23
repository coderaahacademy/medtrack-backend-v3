package com.coderaah.medtrack.patient.service;

import com.coderaah.medtrack.identity.domain.Person;
import com.coderaah.medtrack.patient.domain.BloodType;
import com.coderaah.medtrack.patient.domain.PatientCondition;
import com.coderaah.medtrack.patient.domain.PatientConditionStatus;
import com.coderaah.medtrack.patient.domain.PatientProfile;
import com.coderaah.medtrack.patient.dto.ConditionRequest;
import com.coderaah.medtrack.patient.dto.ConditionResponse;
import com.coderaah.medtrack.patient.dto.ConditionStatusRequest;
import com.coderaah.medtrack.patient.dto.ConditionUpdateRequest;
import com.coderaah.medtrack.patient.exception.ConditionNotFoundException;
import com.coderaah.medtrack.patient.exception.PatientNotFoundException;
import com.coderaah.medtrack.patient.repository.PatientConditionRepository;
import com.coderaah.medtrack.patient.repository.PatientProfileRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class ConditionServiceTest {

    @Mock
    PatientConditionRepository conditionRepository;

    @Mock
    PatientProfileRepository patientRepository;

    @InjectMocks
    ConditionService conditionService;

    private final ConditionRequest request = new ConditionRequest(
            "Hypertension", "I10", LocalDate.of(2025, 5, 20),
            PatientConditionStatus.ACTIVE, "Uses tablets");

    private final ConditionUpdateRequest updateRequest = new ConditionUpdateRequest(
            "Asthma", "J45", LocalDate.of(2021, 3, 1), "No longer needed");

    private PatientProfile profile() {
        Person person = new Person("Mike", "Pal", LocalDate.of(2000, 8, 7), "151");
        return new PatientProfile(person, "MRN-1", BloodType.O_POSITIVE, "Tk", "N12");
    }

    // (Create Condition) Patient does not exist -> throw PatientNotFoundException
    @Test
    void createCondition_patientNotFound() {
        when(patientRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(PatientNotFoundException.class, () -> conditionService.createCondition(99L, request));
    }

    // (Create Condition) Patient exists -> condition is saved and returned
    @Test
    void createCondition_success() {
        PatientCondition saved = new PatientCondition(profile(), "Hypertension", PatientConditionStatus.ACTIVE);

        when(patientRepository.findById(1L)).thenReturn(Optional.of(profile()));
        when(conditionRepository.save(any())).thenReturn(saved);

        ConditionResponse response = conditionService.createCondition(1L, request);

        assertEquals("Hypertension", response.conditionName());
        assertEquals(PatientConditionStatus.ACTIVE, response.status());
    }

    // (Get Conditions) Status filter given -> only conditions with that status are returned
    @Test
    void getConditions_withStatus_success() {
        PatientCondition condition = new PatientCondition(profile(), "Hypertension", PatientConditionStatus.ACTIVE);

        when(patientRepository.existsById(1L)).thenReturn(true);
        when(conditionRepository.findByPatientIdAndStatus(1L, PatientConditionStatus.ACTIVE))
                .thenReturn(List.of(condition));

        List<ConditionResponse> result = conditionService.getConditions(1L, PatientConditionStatus.ACTIVE);

        assertEquals(1, result.size());
        assertEquals("Hypertension", result.get(0).conditionName());
    }

    // (Get Conditions) No status filter -> all conditions are returned
    @Test
    void getConditions_withoutStatus_success() {
        PatientCondition condition = new PatientCondition(profile(), "Hypertension", PatientConditionStatus.RESOLVED);

        when(patientRepository.existsById(1L)).thenReturn(true);
        when(conditionRepository.findByPatientId(1L)).thenReturn(List.of(condition));

        List<ConditionResponse> result = conditionService.getConditions(1L, null);

        assertEquals(1, result.size());
        assertEquals(PatientConditionStatus.RESOLVED, result.get(0).status());
    }

    // (Get Conditions) Patient does not exist -> throw PatientNotFoundException
    @Test
    void getConditions_patientNotFound() {
        when(patientRepository.existsById(99L)).thenReturn(false);

        assertThrows(PatientNotFoundException.class, () -> conditionService.getConditions(99L, null));
    }

    // (Update Condition) Condition not found for this patient -> throw ConditionNotFoundException
    @Test
    void updateCondition_conditionNotFound() {
        when(conditionRepository.findByIdAndPatientId(5L, 1L)).thenReturn(Optional.empty());

        assertThrows(ConditionNotFoundException.class, () -> conditionService.updateCondition(1L, 5L, updateRequest));
    }

    // (Update Condition) Condition found -> values are updated
    @Test
    void updateCondition_success() {
        PatientCondition condition = new PatientCondition(profile(), "Hypertension", PatientConditionStatus.ACTIVE);


        when(conditionRepository.findByIdAndPatientId(5L, 1L)).thenReturn(Optional.of(condition));
        when(conditionRepository.save(any())).thenReturn(condition);

        ConditionResponse response = conditionService.updateCondition(1L, 5L, updateRequest);

        assertEquals("Asthma", response.conditionName());
        assertEquals("J45", response.conditionCode());
        assertEquals(PatientConditionStatus.ACTIVE, response.status());
    }

    // (Change Status) Condition not found for this patient -> throw ConditionNotFoundException
    @Test
    void changeStatus_conditionNotFound() {
        ConditionStatusRequest statusRequest = new ConditionStatusRequest(PatientConditionStatus.RESOLVED);

        when(conditionRepository.findByIdAndPatientId(5L, 1L)).thenReturn(Optional.empty());

        assertThrows(ConditionNotFoundException.class, () -> conditionService.changeStatus(1L, 5L, statusRequest));
    }

    // (Change Status) Condition found -> only the status changes, condition is kept
    @Test
    void changeStatus_success() {
        PatientCondition condition = new PatientCondition(profile(), "Hypertension", PatientConditionStatus.ACTIVE);
        ConditionStatusRequest statusRequest = new ConditionStatusRequest(PatientConditionStatus.RESOLVED);

        when(conditionRepository.findByIdAndPatientId(5L, 1L)).thenReturn(Optional.of(condition));
        when(conditionRepository.save(any())).thenReturn(condition);

        ConditionResponse response = conditionService.changeStatus(1L, 5L, statusRequest);

        assertEquals(PatientConditionStatus.RESOLVED, response.status());
        assertEquals("Hypertension", response.conditionName());
    }
}