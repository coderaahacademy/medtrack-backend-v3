package com.coderaah.medtrack.pharmacy;

import com.coderaah.medtrack.pharmacy.domain.Pharmacy;
import com.coderaah.medtrack.pharmacy.exception.PharmacyNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.coderaah.medtrack.pharmacy.dto.PharmacyRequest;
import com.coderaah.medtrack.pharmacy.dto.PharmacyResponse;
import com.coderaah.medtrack.pharmacy.dto.PharmacyStatusRequest;
import com.coderaah.medtrack.pharmacy.repository.PharmacyRepository;
import com.coderaah.medtrack.pharmacy.service.PharmacyService;
import com.coderaah.medtrack.pharmacy.exception.PharmacyAlreadyExistsException;
import com.coderaah.medtrack.pharmacy.exception.PharmacyNotFoundException;

import java.util.List;
import java.util.Optional;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class PharmacyServiceTest {

    @Mock
    private PharmacyRepository pharmacyRepository;

    @InjectMocks
    private PharmacyService pharmacyService;

    private Pharmacy samplePharmacy;

    @BeforeEach
    void setUp() {
        samplePharmacy = new Pharmacy(
                "Mehr Pharmacy",
                "LIC-1001",
                "09123456789",
                "mehr@example.com",
                "Valiasr Street",
                "Tehran",
                "1234567890",
                "Iran",
                true
        );

        samplePharmacy.setId(1L);
    }

    @Test
    void shouldCreatePharmacy() {

        PharmacyRequest request = new PharmacyRequest(
                "Mehr Pharmacy",
                "LIC-1001",
                "09123456789",
                "mehr@example.com",
                "Valiasr Street",
                "Tehran",
                "1234567890",
                "Iran"
        );

        when(pharmacyRepository.existsByLicenseNumber("LIC-1001"))
                .thenReturn(false);

        when(pharmacyRepository.save(any(Pharmacy.class)))
                .thenReturn(samplePharmacy);

        PharmacyResponse pharmacyResponse = pharmacyService.createPharmacy(request);

        assertEquals("Mehr Pharmacy", pharmacyResponse.name());
        assertEquals("LIC-1001", pharmacyResponse.licenseNumber());
        assertTrue(pharmacyResponse.active());

        verify(pharmacyRepository, times(1)).save(any(Pharmacy.class));
    }

    @Test
    void shouldThrowExceptionWhenLicenseNumberIsAlreadyExists() {

        PharmacyRequest request = new PharmacyRequest(
                "Mehr Pharmacy", "LIC-1001", "09123456789",
                "mehr@example.com", "Valiasr Street", "Tehran",
                "1234567890", "Iran"
        );

        when(pharmacyRepository.existsByLicenseNumber("LIC-1001"))
        .thenReturn(true);

        assertThrows(PharmacyAlreadyExistsException.class,
                () -> pharmacyService.createPharmacy(request)
        );

        verify(pharmacyRepository, never()).save(any(Pharmacy.class));
    }

    @Test
    void shouldThrowExceptionWhenPharmacyDoesNotExist() {

        Long pharmacyId = 99L;

        when(pharmacyRepository.findById(pharmacyId))
        .thenReturn(java.util.Optional.empty());

        assertThrows(
                PharmacyNotFoundException.class,
                () -> pharmacyService.getPharmacyById(pharmacyId)
        );

        verify(pharmacyRepository, times(1)).findById(pharmacyId);
    }

    @Test
    void shouldUpdatePharmacy() {

        Long pharmacyId = 1L;

        PharmacyRequest request = new PharmacyRequest(
                "Updated Pharmacy", "LIC-2002", "09111111111",
                "updated@example.com", "Azadi Street", "Tehran",
                "1111111111", "Iran"
        );

        when(pharmacyRepository.findById(pharmacyId))
        .thenReturn(java.util.Optional.of(samplePharmacy));

        when(pharmacyRepository.existsByLicenseNumberAndIdNot("LIC-2002", pharmacyId))
                .thenReturn(false);

        when(pharmacyRepository.save(any(Pharmacy.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        PharmacyResponse response = pharmacyService.updatePharmacy(pharmacyId, request);

        assertEquals("Updated Pharmacy", response.name());
        assertEquals("LIC-2002", response.licenseNumber());
        assertEquals("updated@example.com", response.email());

        verify(pharmacyRepository, times(1)).save(any(Pharmacy.class));
    }

    @Test
    void shouldThrowExceptionWhenUpdatingWithAnotherPharmacysLicense(){

        Long pharmacyId = 1L;

        PharmacyRequest request = new PharmacyRequest(
                "Updated Pharmacy", "LIC-2002", "09111111111",
                "updated@example.com", "Azadi Street", "Tehran",
                "1111111111", "Iran"
        );

        when(pharmacyRepository.findById(pharmacyId))
                .thenReturn(Optional.of(samplePharmacy));

        when(pharmacyRepository.existsByLicenseNumberAndIdNot("LIC-2002", pharmacyId))
        .thenReturn(true);

        assertThrows(
                PharmacyAlreadyExistsException.class,
                () -> pharmacyService.updatePharmacy(pharmacyId, request)
        );

        verify(pharmacyRepository, never()).save(any(Pharmacy.class));
    }

    @Test
    void shouldGetAllPharmacies() {

        Pharmacy secondPharmacy = new Pharmacy(
                "Dey Pharmacy", "LIC-2002", "09213456789",
                "dey@example.com", "Valiasr Street", "Tehran",
                "1354567890", "Iran", true
        );

        secondPharmacy.setId(2L);

        when(pharmacyRepository.findAll())
        .thenReturn(Arrays.asList(samplePharmacy, secondPharmacy));

        List<PharmacyResponse> pharmacies = pharmacyService.getAllPharmacies();

        assertEquals(2, pharmacies.size());
        assertEquals("Mehr Pharmacy", pharmacies.get(0).name());
        assertEquals("Dey Pharmacy", pharmacies.get(1).name());

        verify(pharmacyRepository, times(1)).findAll();
    }

    @Test
    void shouldDeactivatePharmacy() {

        Long pharmacyId = 1L;

        PharmacyStatusRequest statusRequest =
                new PharmacyStatusRequest(false);

        when(pharmacyRepository.findById(pharmacyId))
                .thenReturn(Optional.of(samplePharmacy));

        when(pharmacyRepository.save(any(Pharmacy.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        PharmacyResponse response =
                pharmacyService.updatePharmacyStatus(pharmacyId, statusRequest);

        assertFalse(response.active());

        verify(pharmacyRepository, times(1))
                .save(any(Pharmacy.class));
    }

    @Test
    void shouldActivatePharmacy() {

        Long pharmacyId = 1L;

        PharmacyStatusRequest statusRequest =
                new PharmacyStatusRequest(true);

        when(pharmacyRepository.findById(pharmacyId))
                .thenReturn(Optional.of(samplePharmacy));

        when(pharmacyRepository.save(any(Pharmacy.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        PharmacyResponse response =
                pharmacyService.updatePharmacyStatus(pharmacyId, statusRequest);

        assertTrue(response.active());

        verify(pharmacyRepository, times(1))
                .save(any(Pharmacy.class));
    }


}
