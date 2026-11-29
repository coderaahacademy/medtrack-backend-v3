
package com.coderaah.medtrack.doctor;

import com.coderaah.medtrack.doctor.domain.DoctorProfile;
import com.coderaah.medtrack.doctor.dto.DoctorCreateRequest;
import com.coderaah.medtrack.doctor.dto.DoctorResponse;
import com.coderaah.medtrack.doctor.dto.DoctorStatusRequest;
import com.coderaah.medtrack.doctor.dto.PersonRequest;
import com.coderaah.medtrack.doctor.dto.DoctorUpdateRequest;
import com.coderaah.medtrack.doctor.exception.DoctorAlreadyExistsException;
import com.coderaah.medtrack.doctor.exception.DoctorNotFoundException;
import com.coderaah.medtrack.doctor.exception.DuplicateLicenseNumberException;
import com.coderaah.medtrack.doctor.exception.InvalidDoctorRequestException;
import com.coderaah.medtrack.doctor.exception.PersonNotFoundException;
import com.coderaah.medtrack.doctor.repository.DoctorProfileRepository;
import com.coderaah.medtrack.doctor.service.DoctorServiceImpl;
import com.coderaah.medtrack.identity.domain.Person;
import com.coderaah.medtrack.identity.repository.PersonRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DoctorServiceImplTest {

    @Mock
    private DoctorProfileRepository doctorProfileRepository;

    @Mock
    private PersonRepository personRepository;

    @InjectMocks
    private DoctorServiceImpl doctorService;

    private Person person;
    private DoctorProfile doctor;

    @BeforeEach
    void setUp() {

        person = new Person(
                "Sara",
                "Ahmadi",
                LocalDate.of(1990, 5, 15),
                "09123456789"
        );

        person.setId(1L);

        doctor = new DoctorProfile(
                person,
                "LIC-123",
                "09123456789",
                "Asia/Tehran",
                true
        );

        doctor.setId(10L);
    }

    // CREATE DOCTOR WITH A NEW PERSON

    @Test
    void shouldCreateDoctorWithNewPerson() {

        PersonRequest personRequest = new PersonRequest(
                "Sara",
                "Ahmadi",
                LocalDate.of(1990, 5, 15),
                "09123456789"
        );

        DoctorCreateRequest request = new DoctorCreateRequest(
                null,
                personRequest,
                "LIC-123",
                "09123456789",
                "Asia/Tehran"
        );

        when(doctorProfileRepository.existsByLicenseNumber("LIC-123"))
                .thenReturn(false);

        when(personRepository.save(any(Person.class)))
                .thenAnswer(invocation -> {
                    Person savedPerson = invocation.getArgument(0);
                    savedPerson.setId(1L);
                    return savedPerson;
                });

        when(doctorProfileRepository.existsByPersonId(1L))
                .thenReturn(false);

        when(doctorProfileRepository.save(any(DoctorProfile.class)))
                .thenAnswer(invocation -> {
                    DoctorProfile savedDoctor = invocation.getArgument(0);
                    savedDoctor.setId(10L);
                    return savedDoctor;
                });

        DoctorResponse response = doctorService.createDoctor(request);

        assertNotNull(response);
        assertEquals(10L, response.id());
        assertEquals(1L, response.personId());
        assertEquals("Sara", response.firstName());
        assertEquals("Ahmadi", response.lastName());
        assertEquals("LIC-123", response.licenseNumber());
        assertTrue(response.active());

        verify(personRepository).save(any(Person.class));
        verify(doctorProfileRepository).save(any(DoctorProfile.class));
    }

    // CREATE DOCTOR WITH AN EXISTING PERSON

    @Test
    void shouldCreateDoctorWithExistingPerson() {

        DoctorCreateRequest request = new DoctorCreateRequest(
                1L,
                null,
                "LIC-123",
                "09123456789",
                "Asia/Tehran"
        );

        when(doctorProfileRepository.existsByLicenseNumber("LIC-123"))
                .thenReturn(false);

        when(personRepository.findById(1L))
                .thenReturn(Optional.of(person));

        when(doctorProfileRepository.existsByPersonId(1L))
                .thenReturn(false);

        when(doctorProfileRepository.save(any(DoctorProfile.class)))
                .thenAnswer(invocation -> {
                    DoctorProfile savedDoctor = invocation.getArgument(0);
                    savedDoctor.setId(10L);
                    return savedDoctor;
                });

        DoctorResponse response = doctorService.createDoctor(request);

        assertNotNull(response);
        assertEquals(1L, response.personId());
        assertEquals("LIC-123", response.licenseNumber());

        verify(personRepository, never()).save(any(Person.class));
        verify(personRepository).findById(1L);
        verify(doctorProfileRepository).save(any(DoctorProfile.class));
    }

    // DUPLICATE LICENSE NUMBER

    @Test
    void shouldThrowExceptionWhenLicenseNumberAlreadyExists() {

        DoctorCreateRequest request = new DoctorCreateRequest(
                null,
                new PersonRequest(
                        "Sara",
                        "Ahmadi",
                        LocalDate.of(1990, 5, 15),
                        "09123456789"
                ),
                "LIC-123",
                null,
                null
        );

        when(doctorProfileRepository.existsByLicenseNumber("LIC-123"))
                .thenReturn(true);

        assertThrows(
                DuplicateLicenseNumberException.class,
                () -> doctorService.createDoctor(request)
        );

        verify(personRepository, never()).save(any(Person.class));
        verify(doctorProfileRepository, never()).save(any(DoctorProfile.class));
    }

    // PERSON NOT FOUND

    @Test
    void shouldThrowExceptionWhenPersonDoesNotExist() {

        DoctorCreateRequest request = new DoctorCreateRequest(
                99L,
                null,
                "LIC-123",
                null,
                null
        );

        when(doctorProfileRepository.existsByLicenseNumber("LIC-123"))
                .thenReturn(false);

        when(personRepository.findById(99L))
                .thenReturn(Optional.empty());

        assertThrows(
                PersonNotFoundException.class,
                () -> doctorService.createDoctor(request)
        );

        verify(doctorProfileRepository, never()).save(any(DoctorProfile.class));
    }

    // PERSON ALREADY HAS A DOCTOR PROFILE

    @Test
    void shouldThrowExceptionWhenPersonAlreadyHasDoctorProfile() {

        DoctorCreateRequest request = new DoctorCreateRequest(
                1L,
                null,
                "LIC-123",
                null,
                null
        );

        when(doctorProfileRepository.existsByLicenseNumber("LIC-123"))
                .thenReturn(false);

        when(personRepository.findById(1L))
                .thenReturn(Optional.of(person));

        when(doctorProfileRepository.existsByPersonId(1L))
                .thenReturn(true);

        assertThrows(
                DoctorAlreadyExistsException.class,
                () -> doctorService.createDoctor(request)
        );

        verify(doctorProfileRepository, never()).save(any(DoctorProfile.class));
    }

    // INVALID PERSON INPUT

    @Test
    void shouldThrowExceptionWhenBothPersonIdAndPersonDetailsAreProvided() {

        DoctorCreateRequest request = new DoctorCreateRequest(
                1L,
                new PersonRequest(
                        "Sara",
                        "Ahmadi",
                        LocalDate.of(1990, 5, 15),
                        "09123456789"
                ),
                "LIC-123",
                null,
                null
        );

        assertThrows(
                InvalidDoctorRequestException.class,
                () -> doctorService.createDoctor(request)
        );

        verifyNoInteractions(personRepository);
    }

    @Test
    void shouldThrowExceptionWhenNeitherPersonIdNorPersonDetailsAreProvided() {

        DoctorCreateRequest request = new DoctorCreateRequest(
                null,
                null,
                "LIC-123",
                null,
                null
        );

        assertThrows(
                InvalidDoctorRequestException.class,
                () -> doctorService.createDoctor(request)
        );

        verifyNoInteractions(personRepository);
    }

    // GET DOCTOR BY ID

    @Test
    void shouldReturnDoctorWhenIdExists() {

        when(doctorProfileRepository.findById(10L))
                .thenReturn(Optional.of(doctor));

        DoctorResponse response = doctorService.getDoctorById(10L);

        assertNotNull(response);
        assertEquals(10L, response.id());
        assertEquals(1L, response.personId());
        assertEquals("Sara", response.firstName());
        assertEquals("Ahmadi", response.lastName());
    }

    @Test
    void shouldThrowExceptionWhenDoctorIdDoesNotExist() {

        when(doctorProfileRepository.findById(99L))
                .thenReturn(Optional.empty());

        assertThrows(
                DoctorNotFoundException.class,
                () -> doctorService.getDoctorById(99L)
        );
    }

    // GET ALL DOCTORS

    @Test
    void shouldReturnAllDoctors() {

        DoctorProfile secondDoctor = new DoctorProfile(
                person,
                "LIC-456",
                "09350000000",
                "Asia/Tehran",
                true
        );

        secondDoctor.setId(11L);

        when(doctorProfileRepository.findAll())
                .thenReturn(List.of(doctor, secondDoctor));

        List<DoctorResponse> responses = doctorService.getAllDoctors();

        assertEquals(2, responses.size());
        assertEquals(10L, responses.get(0).id());
        assertEquals(11L, responses.get(1).id());
    }

    @Test
    void shouldReturnEmptyListWhenNoDoctorsExist() {

        when(doctorProfileRepository.findAll())
                .thenReturn(List.of());

        List<DoctorResponse> responses = doctorService.getAllDoctors();

        assertNotNull(responses);
        assertTrue(responses.isEmpty());
    }

    // UPDATE DOCTOR

    @Test
    void shouldUpdateDoctorProfile() {

        DoctorUpdateRequest request = new DoctorUpdateRequest(
                "LIC-999",
                "09350000000",
                "Europe/Berlin"
        );

        when(doctorProfileRepository.findById(10L))
                .thenReturn(Optional.of(doctor));

        when(doctorProfileRepository.existsByLicenseNumberAndIdNot(
                "LIC-999", 10L
        )).thenReturn(false);

        when(doctorProfileRepository.save(any(DoctorProfile.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        DoctorResponse response = doctorService.updateDoctor(10L, request);

        assertEquals("LIC-999", response.licenseNumber());
        assertEquals("09350000000", response.professionalPhone());
        assertEquals("Europe/Berlin", response.timeZone());

        // Person's data must remain unchanged
        assertEquals("Sara", response.firstName());
        assertEquals("Ahmadi", response.lastName());

        verify(doctorProfileRepository).save(doctor);
    }

    @Test
    void shouldThrowExceptionWhenUpdatingWithDuplicateLicenseNumber() {

        DoctorUpdateRequest request = new DoctorUpdateRequest(
                "LIC-456",
                "09350000000",
                "Asia/Tehran"
        );

        when(doctorProfileRepository.findById(10L))
                .thenReturn(Optional.of(doctor));

        when(doctorProfileRepository.existsByLicenseNumberAndIdNot(
                "LIC-456", 10L
        )).thenReturn(true);

        assertThrows(
                DuplicateLicenseNumberException.class,
                () -> doctorService.updateDoctor(10L, request)
        );

        verify(doctorProfileRepository, never()).save(any(DoctorProfile.class));
    }

    @Test
    void shouldAllowDoctorToKeepHisOwnLicenseNumber() {

        DoctorUpdateRequest request = new DoctorUpdateRequest(
                "LIC-123",
                "09123456789",
                "Asia/Tehran"
        );

        when(doctorProfileRepository.findById(10L))
                .thenReturn(Optional.of(doctor));

        when(doctorProfileRepository.existsByLicenseNumberAndIdNot(
                "LIC-123", 10L
        )).thenReturn(false);

        when(doctorProfileRepository.save(any(DoctorProfile.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        DoctorResponse response = doctorService.updateDoctor(10L, request);

        assertEquals("LIC-123", response.licenseNumber());

        verify(doctorProfileRepository).save(doctor);
    }

    @Test
    void shouldThrowExceptionWhenUpdatingNonExistingDoctor() {

        DoctorUpdateRequest request = new DoctorUpdateRequest(
                "LIC-999",
                null,
                null
        );

        when(doctorProfileRepository.findById(99L))
                .thenReturn(Optional.empty());

        assertThrows(
                DoctorNotFoundException.class,
                () -> doctorService.updateDoctor(99L, request)
        );

        verify(doctorProfileRepository, never()).save(any(DoctorProfile.class));
    }

    // ACTIVATE / DEACTIVATE DOCTOR

    @Test
    void shouldDeactivateDoctorWithoutDeletingPerson() {

        DoctorStatusRequest request = new DoctorStatusRequest(false);

        when(doctorProfileRepository.findById(10L))
                .thenReturn(Optional.of(doctor));

        when(doctorProfileRepository.save(any(DoctorProfile.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        DoctorResponse response = doctorService.updateDoctorStatus(10L, request);

        assertFalse(response.active());

        assertSame(person, doctor.getPerson());

        verify(doctorProfileRepository).save(doctor);
        verify(personRepository, never()).delete(any(Person.class));
    }

    @Test
    void shouldActivateDoctor() {

        doctor.setActive(false);

        DoctorStatusRequest request = new DoctorStatusRequest(true);

        when(doctorProfileRepository.findById(10L))
                .thenReturn(Optional.of(doctor));

        when(doctorProfileRepository.save(any(DoctorProfile.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        DoctorResponse response = doctorService.updateDoctorStatus(10L, request);

        assertTrue(response.active());

        verify(doctorProfileRepository).save(doctor);
    }

    @Test
    void shouldThrowExceptionWhenChangingStatusOfNonExistingDoctor() {

        DoctorStatusRequest request = new DoctorStatusRequest(false);

        when(doctorProfileRepository.findById(99L))
                .thenReturn(Optional.empty());

        assertThrows(
                DoctorNotFoundException.class,
                () -> doctorService.updateDoctorStatus(99L, request)
        );

        verify(doctorProfileRepository, never()).save(any(DoctorProfile.class));
    }
}
