package com.coderaah.medtrack.patient.service;

import com.coderaah.medtrack.identity.domain.Person;
import com.coderaah.medtrack.patient.domain.*;
import com.coderaah.medtrack.patient.dto.AllergyRequest;
import com.coderaah.medtrack.patient.dto.AllergyUpdateRequest;
import com.coderaah.medtrack.patient.dto.AllergyResponse;
import com.coderaah.medtrack.patient.dto.AllergyStatusRequest;
import com.coderaah.medtrack.patient.exception.AllergyNotFoundException;
import com.coderaah.medtrack.patient.exception.PatientNotFoundException;
import com.coderaah.medtrack.patient.repository.PatientAllergyRepository;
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
public class AllergyServiceTest {

    @Mock
    PatientAllergyRepository allergyRepository;

    @Mock
    PatientProfileRepository patientRepository;

    @InjectMocks
    AllergyService allergyService;

    private final AllergyRequest request =
            new AllergyRequest("Kiwi", "Itchy mouth", AllergySeverity.MILD, AllergyStatus.ACTIVE);

    private final AllergyUpdateRequest updateRequest =
            new AllergyUpdateRequest("Peanut", "Rash", AllergySeverity.SEVERE);

    //(Create Allergy) Patient does not exist -> throw PatientNotFoundException
    @Test
    void createAllergy_patientNotFound() {
        when(patientRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(PatientNotFoundException.class, () -> allergyService.createAllergy(99L, request));
    }

    //Patient exist -> allergy is saved and returned
    @Test
    void createAllergy_success() {
        Person person = new Person("Set", "Yad", LocalDate.of(2000, 8, 7), "151");
        PatientProfile profile = new PatientProfile(person, "MRN-1", BloodType.O_POSITIVE, "Tk", "N12");
        PatientAllergy savedAllergy = new PatientAllergy(profile, "Kiwi", AllergySeverity.MILD, AllergyStatus.ACTIVE);

        when(patientRepository.findById(1L)).thenReturn(Optional.of(profile));
        when(allergyRepository.save(any())).thenReturn(savedAllergy);

        AllergyResponse response = allergyService.createAllergy(1L, request);

        assertEquals("Kiwi", response.allergen());
        assertEquals(AllergyStatus.ACTIVE, response.status());
    }

    // Status filter given -> only allergies with that status are returned
    @Test
    void getAllergies_withStatus_success() {
        Person person = new Person("Set", "Yad", LocalDate.of(2000, 8, 7), "151");
        PatientProfile profile = new PatientProfile(person, "MRN-1", BloodType.O_POSITIVE, "Tk", "N12");
        PatientAllergy allergy = new PatientAllergy(profile, "Kiwi", AllergySeverity.MILD, AllergyStatus.ACTIVE);

        when(patientRepository.existsById(1L)).thenReturn(true);
        when(allergyRepository.findByPatientIdAndStatus(1L, AllergyStatus.ACTIVE)).thenReturn(List.of(allergy));

        List<AllergyResponse> result = allergyService.getAllergies(1L, AllergyStatus.ACTIVE);

        assertEquals(1, result.size());
        assertEquals("Kiwi", result.get(0).allergen());
    }

    //No Status filter
    @Test
    void getAllergies_withoutStatus_success() {
        Person person = new Person("Set", "Yad", LocalDate.of(2000, 8, 7), "151");
        PatientProfile profile = new PatientProfile(person, "MRN-1", BloodType.O_POSITIVE, "Tk", "N12");
        PatientAllergy allergy = new PatientAllergy(profile, "Kiwi", AllergySeverity.MILD, AllergyStatus.ACTIVE);

        when(patientRepository.existsById(1L)).thenReturn(true);
        when(allergyRepository.findByPatientId(1L)).thenReturn(List.of(allergy));

        List<AllergyResponse> result = allergyService.getAllergies(1L, null);

        assertEquals(1, result.size());
        assertEquals("Kiwi", result.get(0).allergen());
    }

    //(Get Allergy) Patient does not exist -> throw PatientNotFoundException
    @Test
    void getAllergies_patientNotFound() {
        when(patientRepository.existsById(99L)).thenReturn(false);

        assertThrows(PatientNotFoundException.class, () -> allergyService.getAllergies(99L, null));
    }

    // (Update Allergy) Allergy not found for this patient -> throw AllergyNotFoundException
    @Test
    void updateAllergy_allergyNotFound() {
        when(allergyRepository.findByIdAndPatientId(5L, 1L)).thenReturn(Optional.empty());

        assertThrows(AllergyNotFoundException.class, () -> allergyService.updateAllergy(1L, 5L, updateRequest));
    }

    // (Update Allergy) Allergy found -> values are updated
    @Test
    void updateAllergy_success() {
        Person person = new Person("Set", "Yad", LocalDate.of(2000, 8, 7), "151");
        PatientProfile profile = new PatientProfile(person, "MRN-1", BloodType.O_POSITIVE, "Tk", "N12");
        PatientAllergy allergy = new PatientAllergy(profile, "Kiwi", AllergySeverity.MILD, AllergyStatus.ACTIVE);

        when(allergyRepository.findByIdAndPatientId(5L, 1L)).thenReturn(Optional.of(allergy));
        when(allergyRepository.save(any())).thenReturn(allergy);

        AllergyResponse response = allergyService.updateAllergy(1L, 5L, updateRequest);

        assertEquals("Peanut", response.allergen());
        assertEquals(AllergySeverity.SEVERE, response.severity());
        assertEquals(AllergyStatus.ACTIVE, response.status());
    }

    // (Change Status) Allergy not found for this patient -> throw AllergyNotFoundException
    @Test
    void changeStatus_allergyNotFound() {
        AllergyStatusRequest statusRequest = new AllergyStatusRequest(AllergyStatus.RESOLVED);

        when(allergyRepository.findByIdAndPatientId(5L, 1L)).thenReturn(Optional.empty());

        assertThrows(AllergyNotFoundException.class, () -> allergyService.changeStatus(1L, 5L, statusRequest));
    }

    // (Change Status) Allergy found -> only the status changes, allergy is kept
    @Test
    void changeStatus_success() {
        Person person = new Person("Set", "Yad", LocalDate.of(2000, 8, 7), "151");
        PatientProfile profile = new PatientProfile(person, "MRN-1", BloodType.O_POSITIVE, "Tk", "N12");
        PatientAllergy allergy = new PatientAllergy(profile, "Kiwi", AllergySeverity.MILD, AllergyStatus.ACTIVE);
        AllergyStatusRequest statusRequest = new AllergyStatusRequest(AllergyStatus.RESOLVED);

        when(allergyRepository.findByIdAndPatientId(5L, 1L)).thenReturn(Optional.of(allergy));
        when(allergyRepository.save(any())).thenReturn(allergy);

        AllergyResponse response = allergyService.changeStatus(1L, 5L, statusRequest);

        assertEquals(AllergyStatus.RESOLVED, response.status());
        assertEquals("Kiwi", response.allergen());
    }

}
