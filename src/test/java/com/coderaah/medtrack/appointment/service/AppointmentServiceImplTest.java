package com.coderaah.medtrack.appointment.service;

import com.coderaah.medtrack.appointment.dto.AppointmentRequest;
import com.coderaah.medtrack.appointment.dto.AppointmentResponse;
import com.coderaah.medtrack.appointment.exception.DoctorUnavailableException;
import com.coderaah.medtrack.appointment.repository.AppointmentRepository;
import com.coderaah.medtrack.appointment.repository.AppointmentStatusHistoryRepository;
import com.coderaah.medtrack.doctor.repository.DoctorProfileRepository;
import com.coderaah.medtrack.patient.exception.PatientNotFoundException;
import com.coderaah.medtrack.patient.repository.PatientProfileRepository;
import com.coderaah.medtrack.patient.domain.PatientProfile;
import com.coderaah.medtrack.doctor.exception.DoctorNotFoundException;
import com.coderaah.medtrack.appointment.domain.Appointment;
import com.coderaah.medtrack.appointment.domain.AppointmentStatus;
import com.coderaah.medtrack.appointment.service.DoctorAvailabilityService;
import com.coderaah.medtrack.patient.domain.PatientProfile;
import com.coderaah.medtrack.doctor.domain.DoctorProfile;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

import java.time.LocalDateTime;



@ExtendWith(MockitoExtension.class)
class AppointmentServiceImplTest {

    @Mock
    private AppointmentRepository appointmentRepository;

    @Mock
    private PatientProfileRepository patientProfileRepository;

    @Mock
    private DoctorProfileRepository doctorProfileRepository;

    @Mock
    private DoctorAvailabilityService doctorAvailabilityService;

    @Mock
    private AppointmentStatusHistoryRepository historyRepository;

    @InjectMocks
    private AppointmentServiceImpl appointmentService;


    @Test
    void shouldThrowExceptionWhenStartTimeIsAfterEndTime() {

        AppointmentRequest request = new AppointmentRequest(
                1L,
                1L,
                LocalDateTime.now().plusHours(2),
                LocalDateTime.now().plusHours(1),
                null,
                null,
                null
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> appointmentService.createAppointment(request)
        );

        verifyNoInteractions(
                appointmentRepository,
                patientProfileRepository,
                doctorProfileRepository,
                historyRepository
        );
    }


    @Test
    void shouldThrowExceptionWhenStartTimeIsBeforeNow() {

        AppointmentRequest request = new AppointmentRequest(
                1L,
                1L,
                LocalDateTime.now().minusHours(1),
                LocalDateTime.now().plusHours(1),
                null,
                null,
                null
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> appointmentService.createAppointment(request)
        );

        verifyNoInteractions(
                appointmentRepository,
                patientProfileRepository,
                doctorProfileRepository,
                historyRepository
        );
    }


    @Test
    void shouldThrowExceptionWhenPatientIdIsNull() {

        AppointmentRequest request = new AppointmentRequest(
                null,
                1L,
                LocalDateTime.now().plusHours(1),
                LocalDateTime.now().plusHours(2),
                null,
                null,
                null
        );

        assertThrows(
                PatientNotFoundException.class,
                () -> appointmentService.createAppointment(request)
        );

        verifyNoInteractions(
                appointmentRepository,
                doctorProfileRepository,
                historyRepository
        );
    }


    @Test
    void shouldThrowExceptionWhenDoctorDoesNotExist() {

        // Arrange: Create a valid future appointment request
        LocalDateTime start = LocalDateTime.now().plusHours(1);
        LocalDateTime end = start.plusHours(1);

        AppointmentRequest request = new AppointmentRequest(
                1L,
                2L,
                start,
                end,
                null,
                null,
                null
        );

        // Mock: Patient exists
        PatientProfile patient = mock(PatientProfile.class);

        when(patientProfileRepository.findById(1L))
                .thenReturn(Optional.of(patient));

        // Mock: Doctor does not exist
        when(doctorProfileRepository.findById(2L))
                .thenReturn(Optional.empty());

        // Act & Assert
        assertThrows(
                DoctorNotFoundException.class,
                () -> appointmentService.createAppointment(request)
        );

        // Verify
        verify(appointmentRepository, never())
                .save(any());

        verifyNoInteractions(historyRepository);
    }


    @Test
    void shouldCreateAppointmentSuccessfully() {

        // Arrange: Prepare a valid future appointment
        LocalDateTime start = LocalDateTime.now().plusHours(1);
        LocalDateTime end = start.plusHours(1);

        AppointmentRequest request = new AppointmentRequest(
                1L,
                2L,
                start,
                end,
                null,
                null,
                null
        );

        // Create mock patient and doctor
        PatientProfile patient = mock(PatientProfile.class);
        DoctorProfile doctor = mock(DoctorProfile.class);

        when(patient.getId()).thenReturn(1L);
        when(doctor.getId()).thenReturn(2L);

        // Patient exists
        when(patientProfileRepository.findById(1L))
                .thenReturn(Optional.of(patient));

        // Doctor exists
        when(doctorProfileRepository.findById(2L))
                .thenReturn(Optional.of(doctor));

        // Doctor is available
        when(appointmentRepository.existsOverlappingAppointment(
                eq(2L),
                eq(start),
                eq(end),
                anyList()
        )).thenReturn(false);

        // Doctor is available during the requested time
        when(doctorAvailabilityService.isDoctorAvailable(
                2L,
                start,
                end
        )).thenReturn(true);

        // Save appointment
        when(appointmentRepository.save(any(Appointment.class)))
                .thenAnswer(invocation -> {
                    Appointment appointment = invocation.getArgument(0);
                    appointment.setId(100L);
                    return appointment;
                });

        // No status history exists
        when(historyRepository.findByAppointment_Id(100L))
                .thenReturn(List.of());

        // Act
        AppointmentResponse response =
                appointmentService.createAppointment(request);

        // Assert
        assertEquals(100L, response.id());
        assertEquals(1L, response.patientId());
        assertEquals(2L, response.doctorId());
        assertEquals(AppointmentStatus.SCHEDULED, response.status());

        // Verify appointment was saved exactly once
        verify(appointmentRepository, times(1))
                .save(any(Appointment.class));
    }


    @Test
    void shouldThrowExceptionWhenDoctorHasOverlappingAppointment() {

        // Arrange
        LocalDateTime start = LocalDateTime.now().plusHours(2);
        LocalDateTime end = start.plusHours(1);

        AppointmentRequest request = new AppointmentRequest(
                1L,
                2L,
                start,
                end,
                null,
                null,
                null
        );

        PatientProfile patient = mock(PatientProfile.class);
        DoctorProfile doctor = mock(DoctorProfile.class);

        when(doctor.getId()).thenReturn(2L);

        when(patientProfileRepository.findById(1L))
                .thenReturn(Optional.of(patient));

        when(doctorProfileRepository.findById(2L))
                .thenReturn(Optional.of(doctor));

        when(appointmentRepository.existsOverlappingAppointment(
                eq(2L),
                eq(start),
                eq(end),
                anyList()
        )).thenReturn(true);

        // Act & Assert
        assertThrows(
                DoctorUnavailableException.class,
                () -> appointmentService.createAppointment(request)
        );

        // Verify
        verify(appointmentRepository, never())
                .save(any(Appointment.class));
    }


}