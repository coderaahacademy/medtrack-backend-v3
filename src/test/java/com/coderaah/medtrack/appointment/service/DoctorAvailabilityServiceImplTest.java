package com.coderaah.medtrack.appointment.service;

import com.coderaah.medtrack.doctor.domain.DoctorAvailabilityRule;
import com.coderaah.medtrack.doctor.domain.DoctorProfile;
import com.coderaah.medtrack.doctor.domain.ScheduleExceptionReason;
import com.coderaah.medtrack.doctor.domain.ScheduleExceptionType;
import com.coderaah.medtrack.doctor.exception.DoctorNotFoundException;
import com.coderaah.medtrack.doctor.repository.DoctorAvailabilityRuleRepository;
import com.coderaah.medtrack.doctor.repository.DoctorProfileRepository;
import com.coderaah.medtrack.doctor.repository.DoctorScheduleExceptionRepository;
import com.coderaah.medtrack.doctor.domain.DoctorScheduleException;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DoctorAvailabilityServiceImplTest {

    @Mock
    private DoctorProfileRepository doctorProfileRepository;

    @Mock
    private DoctorAvailabilityRuleRepository availabilityRuleRepository;

    @Mock
    private DoctorScheduleExceptionRepository doctorScheduleExceptionRepository;

    @InjectMocks
    private DoctorAvailabilityServiceImpl doctorAvailabilityService;


    @Test
    void shouldReturnFalseWhenDoctorIsInactive() {

        // Arrange
        Long doctorId = 1L;

        DoctorProfile doctor = mock(DoctorProfile.class);

        when(doctorProfileRepository.findById(doctorId))
                .thenReturn(Optional.of(doctor));

        when(doctor.isActive()).thenReturn(false);

        // Act
        boolean result = doctorAvailabilityService.isDoctorAvailable(
                doctorId,
                LocalDateTime.now().plusDays(1).withHour(10),
                LocalDateTime.now().plusDays(1).withHour(11)
        );

        // Assert
        assertFalse(result);

        verifyNoInteractions(
                availabilityRuleRepository,
                doctorScheduleExceptionRepository
        );
    }

    @Test
    void shouldThrowExceptionWhenDoctorDoesNotExist() {

        // Arrange
        Long doctorId = 99L;

        when(doctorProfileRepository.findById(doctorId))
                .thenReturn(Optional.empty());

        LocalDateTime start = LocalDateTime.now().plusDays(1);
        LocalDateTime end = start.plusHours(1);

        // Act & Assert
        assertThrows(
                DoctorNotFoundException.class,
                () -> doctorAvailabilityService.isDoctorAvailable(
                        doctorId, start, end
                )
        );

        verifyNoInteractions(
                availabilityRuleRepository,
                doctorScheduleExceptionRepository
        );
    }


    @Test
    void shouldReturnTrueWhenAppointmentIsWithinWorkingHours() {

        // Arrange

        Long doctorId = 1L;

        DoctorProfile doctor = mock(DoctorProfile.class);

        when(doctorProfileRepository.findById(doctorId))
                .thenReturn(Optional.of(doctor));

        when(doctor.isActive()).thenReturn(true);

        LocalDateTime start = LocalDateTime.now()
                .plusDays(1)
                .withHour(10)
                .withMinute(0)
                .withSecond(0)
                .withNano(0);

        LocalDateTime end = start.plusHours(1);

        DoctorAvailabilityRule rule = new DoctorAvailabilityRule(
                doctor,
                start.getDayOfWeek(),
                LocalTime.of(9, 0),
                LocalTime.of(17, 0)
        );

        when(availabilityRuleRepository
                .findByDoctor_IdAndDayOfWeekAndActiveTrue(
                        doctorId,
                        start.getDayOfWeek()
                ))
                .thenReturn(List.of(rule));

        when(doctorScheduleExceptionRepository
                .findByDoctor_IdAndStartsAtLessThanAndEndsAtGreaterThan(
                        doctorId,
                        end,
                        start
                ))
                .thenReturn(List.of());

        // Act

        boolean result = doctorAvailabilityService.isDoctorAvailable(
                doctorId,
                start,
                end
        );

        // Assert

        assertTrue(result);
    }

    @Test
    void shouldReturnFalseWhenAppointmentIsOutsideWorkingHours() {

        // Arrange
        Long doctorId = 1L;

        DoctorProfile doctor = mock(DoctorProfile.class);

        when(doctorProfileRepository.findById(doctorId))
                .thenReturn(Optional.of(doctor));

        when(doctor.isActive()).thenReturn(true);

        LocalDateTime start = LocalDateTime.now()
                .plusDays(1)
                .withHour(18)
                .withMinute(0)
                .withSecond(0)
                .withNano(0);

        LocalDateTime end = start.plusHours(1);

        DoctorAvailabilityRule rule = new DoctorAvailabilityRule(
                doctor,
                start.getDayOfWeek(),
                LocalTime.of(9, 0),
                LocalTime.of(17, 0)
        );

        when(availabilityRuleRepository
                .findByDoctor_IdAndDayOfWeekAndActiveTrue(
                        doctorId,
                        start.getDayOfWeek()
                ))
                .thenReturn(List.of(rule));

        when(doctorScheduleExceptionRepository
                .findByDoctor_IdAndStartsAtLessThanAndEndsAtGreaterThan(
                        doctorId,
                        end,
                        start
                ))
                .thenReturn(List.of());

        // Act
        boolean result = doctorAvailabilityService.isDoctorAvailable(
                doctorId,
                start,
                end
        );

        // Assert
        assertFalse(result);
    }

    @Test
    void shouldReturnFalseWhenAppointmentOverlapsUnavailableException() {

        // Arrange
        Long doctorId = 1L;

        DoctorProfile doctor = mock(DoctorProfile.class);

        when(doctorProfileRepository.findById(doctorId))
                .thenReturn(Optional.of(doctor));

        when(doctor.isActive()).thenReturn(true);

        LocalDateTime start = LocalDateTime.now()
                .plusDays(1)
                .withHour(10)
                .withMinute(0)
                .withSecond(0)
                .withNano(0);

        LocalDateTime end = start.plusHours(1);

        // Doctor's regular working hours: 09:00 - 17:00
        DoctorAvailabilityRule rule = new DoctorAvailabilityRule(
                doctor,
                start.getDayOfWeek(),
                LocalTime.of(9, 0),
                LocalTime.of(17, 0)
        );

        when(availabilityRuleRepository
                .findByDoctor_IdAndDayOfWeekAndActiveTrue(
                        doctorId,
                        start.getDayOfWeek()
                ))
                .thenReturn(List.of(rule));

        // Doctor is unavailable from 10:30 to 12:00
        DoctorScheduleException exception = new DoctorScheduleException(
                doctor,
                start.plusMinutes(30),
                start.plusHours(2),
                ScheduleExceptionType.UNAVAILABLE,
                ScheduleExceptionReason.SICK_LEAVE,
                "Sick leave"
        );

        when(doctorScheduleExceptionRepository
                .findByDoctor_IdAndStartsAtLessThanAndEndsAtGreaterThan(
                        doctorId,
                        end,
                        start
                ))
                .thenReturn(List.of(exception));

        // Act
        boolean result = doctorAvailabilityService.isDoctorAvailable(
                doctorId,
                start,
                end
        );

        // Assert
        assertFalse(result);
    }

    @Test
    void shouldReturnTrueWhenAppointmentIsWithinAvailableOverride() {

        // Arrange
        Long doctorId = 1L;

        DoctorProfile doctor = mock(DoctorProfile.class);

        when(doctorProfileRepository.findById(doctorId))
                .thenReturn(Optional.of(doctor));

        when(doctor.isActive()).thenReturn(true);

        LocalDateTime start = LocalDateTime.now()
                .plusDays(1)
                .withHour(18)
                .withMinute(30)
                .withSecond(0)
                .withNano(0);

        LocalDateTime end = start.plusHours(1);

        // Regular working hours: 09:00 - 17:00
        DoctorAvailabilityRule rule = new DoctorAvailabilityRule(
                doctor,
                start.getDayOfWeek(),
                LocalTime.of(9, 0),
                LocalTime.of(17, 0)
        );

        when(availabilityRuleRepository
                .findByDoctor_IdAndDayOfWeekAndActiveTrue(
                        doctorId,
                        start.getDayOfWeek()
                ))
                .thenReturn(List.of(rule));

        // Available override: 18:00 - 20:00
        DoctorScheduleException exception = new DoctorScheduleException(
                doctor,
                start.withHour(18).withMinute(0),
                start.withHour(20).withMinute(0),
                ScheduleExceptionType.AVAILABLE_OVERRIDE,
                ScheduleExceptionReason.OTHER,
                "Special availability"
        );

        when(doctorScheduleExceptionRepository
                .findByDoctor_IdAndStartsAtLessThanAndEndsAtGreaterThan(
                        doctorId,
                        end,
                        start
                ))
                .thenReturn(List.of(exception));

        // Act
        boolean result = doctorAvailabilityService.isDoctorAvailable(
                doctorId,
                start,
                end
        );

        // Assert
        assertTrue(result);
    }

    @Test
    void shouldReturnFalseWhenAppointmentIsNotFullyWithinAvailableOverride() {

        // Arrange
        Long doctorId = 1L;

        DoctorProfile doctor = mock(DoctorProfile.class);

        when(doctorProfileRepository.findById(doctorId))
                .thenReturn(Optional.of(doctor));

        when(doctor.isActive()).thenReturn(true);

        LocalDateTime start = LocalDateTime.now()
                .plusDays(1)
                .withHour(19)
                .withMinute(30)
                .withSecond(0)
                .withNano(0);

        LocalDateTime end = start.plusHours(1);

        DoctorAvailabilityRule rule = new DoctorAvailabilityRule(
                doctor,
                start.getDayOfWeek(),
                LocalTime.of(9, 0),
                LocalTime.of(17, 0)
        );

        when(availabilityRuleRepository
                .findByDoctor_IdAndDayOfWeekAndActiveTrue(
                        doctorId,
                        start.getDayOfWeek()
                ))
                .thenReturn(List.of(rule));

        // Available override: 18:00 - 20:00
        DoctorScheduleException exception = new DoctorScheduleException(
                doctor,
                start.withHour(18).withMinute(0),
                start.withHour(20).withMinute(0),
                ScheduleExceptionType.AVAILABLE_OVERRIDE,
                ScheduleExceptionReason.OTHER,
                "Special availability"
        );

        when(doctorScheduleExceptionRepository
                .findByDoctor_IdAndStartsAtLessThanAndEndsAtGreaterThan(
                        doctorId,
                        end,
                        start
                ))
                .thenReturn(List.of(exception));

        // Act
        boolean result = doctorAvailabilityService.isDoctorAvailable(
                doctorId,
                start,
                end
        );

        // Assert
        assertFalse(result);
    }


    @Test
    void shouldReturnFalseWhenUnavailableOverlapsAvailableOverride() {

        // Arrange
        Long doctorId = 1L;

        DoctorProfile doctor = mock(DoctorProfile.class);

        when(doctorProfileRepository.findById(doctorId))
                .thenReturn(Optional.of(doctor));

        when(doctor.isActive()).thenReturn(true);

        LocalDateTime start = LocalDateTime.now()
                .plusDays(1)
                .withHour(18)
                .withMinute(30)
                .withSecond(0)
                .withNano(0);

        LocalDateTime end = start.plusHours(1);

        DoctorAvailabilityRule rule = new DoctorAvailabilityRule(
                doctor,
                start.getDayOfWeek(),
                LocalTime.of(9, 0),
                LocalTime.of(17, 0)
        );

        when(availabilityRuleRepository
                .findByDoctor_IdAndDayOfWeekAndActiveTrue(
                        doctorId,
                        start.getDayOfWeek()
                ))
                .thenReturn(List.of(rule));

        // Available override: 18:00 - 20:00
        DoctorScheduleException availableOverride =
                new DoctorScheduleException(
                        doctor,
                        start.withHour(18).withMinute(0),
                        start.withHour(20).withMinute(0),
                        ScheduleExceptionType.AVAILABLE_OVERRIDE,
                        ScheduleExceptionReason.OTHER,
                        "Special availability"
                );

        // Unavailable: 19:00 - 21:00
        DoctorScheduleException unavailable =
                new DoctorScheduleException(
                        doctor,
                        start.withHour(19).withMinute(0),
                        start.withHour(21).withMinute(0),
                        ScheduleExceptionType.UNAVAILABLE,
                        ScheduleExceptionReason.SICK_LEAVE,
                        "Sick leave"
                );

        when(doctorScheduleExceptionRepository
                .findByDoctor_IdAndStartsAtLessThanAndEndsAtGreaterThan(
                        doctorId,
                        end,
                        start
                ))
                .thenReturn(List.of(availableOverride, unavailable));

        // Act
        boolean result = doctorAvailabilityService.isDoctorAvailable(
                doctorId,
                start,
                end
        );

        // Assert
        assertFalse(result);
    }



    @Test
    void shouldReturnTrueWhenAppointmentFitsOneOfMultipleWorkingHours() {

        // Arrange

        Long doctorId = 1L;

        DoctorProfile doctor = mock(DoctorProfile.class);

        when(doctorProfileRepository.findById(doctorId))
                .thenReturn(Optional.of(doctor));

        when(doctor.isActive()).thenReturn(true);

        LocalDateTime start = LocalDateTime.now()
                .plusDays(1)
                .withHour(15)
                .withMinute(0)
                .withSecond(0)
                .withNano(0);

        LocalDateTime end = start.plusHours(1);

        DoctorAvailabilityRule rule1 = new DoctorAvailabilityRule(
                doctor,
                start.getDayOfWeek(),
                LocalTime.of(9, 0),
                LocalTime.of(12, 0)
        );


        DoctorAvailabilityRule rule2 = new DoctorAvailabilityRule(
                doctor,
                start.getDayOfWeek(),
                LocalTime.of(14, 0),
                LocalTime.of(17, 0)
        );

        when(availabilityRuleRepository
                .findByDoctor_IdAndDayOfWeekAndActiveTrue(
                        doctorId,
                        start.getDayOfWeek()
                ))
                .thenReturn(List.of(rule1, rule2));

        when(doctorScheduleExceptionRepository
                .findByDoctor_IdAndStartsAtLessThanAndEndsAtGreaterThan(
                        doctorId,
                        end,
                        start
                ))
                .thenReturn(List.of());

        // Act

        boolean result = doctorAvailabilityService.isDoctorAvailable(
                doctorId,
                start,
                end
        );

        // Assert

        assertTrue(result);
    }


    @Test
    void shouldReturnFalseWhenAppointmentStartsAtEndOfWorkingHours() {

        // Arrange
        Long doctorId = 1L;

        DoctorProfile doctor = mock(DoctorProfile.class);

        when(doctorProfileRepository.findById(doctorId))
                .thenReturn(Optional.of(doctor));

        when(doctor.isActive()).thenReturn(true);

        LocalDateTime start = LocalDateTime.now()
                .plusDays(1)
                .withHour(17)
                .withMinute(0)
                .withSecond(0)
                .withNano(0);

        LocalDateTime end = start.plusHours(1);

        DoctorAvailabilityRule rule = new DoctorAvailabilityRule(
                doctor,
                start.getDayOfWeek(),
                LocalTime.of(9, 0),
                LocalTime.of(17, 0)
        );

        when(availabilityRuleRepository
                .findByDoctor_IdAndDayOfWeekAndActiveTrue(
                        doctorId,
                        start.getDayOfWeek()
                ))
                .thenReturn(List.of(rule));

        when(doctorScheduleExceptionRepository
                .findByDoctor_IdAndStartsAtLessThanAndEndsAtGreaterThan(
                        doctorId,
                        end,
                        start
                ))
                .thenReturn(List.of());

        // Act
        boolean result = doctorAvailabilityService.isDoctorAvailable(
                doctorId,
                start,
                end
        );

        // Assert
        assertFalse(result);
    }


    @Test
    void shouldReturnTrueWhenAppointmentStartsAtBeginningOfWorkingHours() {

        // Arrange
        Long doctorId = 1L;

        DoctorProfile doctor = mock(DoctorProfile.class);

        when(doctorProfileRepository.findById(doctorId))
                .thenReturn(Optional.of(doctor));

        when(doctor.isActive()).thenReturn(true);

        LocalDateTime start = LocalDateTime.now()
                .plusDays(1)
                .withHour(9)
                .withMinute(0)
                .withSecond(0)
                .withNano(0);

        LocalDateTime end = start.plusHours(1);

        DoctorAvailabilityRule rule = new DoctorAvailabilityRule(
                doctor,
                start.getDayOfWeek(),
                LocalTime.of(9, 0),
                LocalTime.of(17, 0)
        );

        when(availabilityRuleRepository
                .findByDoctor_IdAndDayOfWeekAndActiveTrue(
                        doctorId,
                        start.getDayOfWeek()
                ))
                .thenReturn(List.of(rule));

        when(doctorScheduleExceptionRepository
                .findByDoctor_IdAndStartsAtLessThanAndEndsAtGreaterThan(
                        doctorId,
                        end,
                        start
                ))
                .thenReturn(List.of());

        // Act
        boolean result = doctorAvailabilityService.isDoctorAvailable(
                doctorId,
                start,
                end
        );

        // Assert
        assertTrue(result);
    }



}