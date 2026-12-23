package com.coderaah.medtrack.doctor;

import com.coderaah.medtrack.doctor.domain.*;
import com.coderaah.medtrack.doctor.dto.CreateScheduleExceptionRequest;
import com.coderaah.medtrack.doctor.dto.ScheduleExceptionResponse;
import com.coderaah.medtrack.doctor.exception.DoctorNotFoundException;
import com.coderaah.medtrack.doctor.exception.InvalidScheduleException;
import com.coderaah.medtrack.doctor.exception.ScheduleExceptionAlreadyStartedException;
import com.coderaah.medtrack.doctor.exception.ScheduleExceptionNotFoundException;
import com.coderaah.medtrack.doctor.repository.DoctorProfileRepository;
import com.coderaah.medtrack.doctor.repository.DoctorScheduleExceptionRepository;
import com.coderaah.medtrack.doctor.service.DoctorScheduleExceptionServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;


@ExtendWith(MockitoExtension.class)
public class DoctorScheduleExceptionServiceTest {
    @Mock
    private DoctorScheduleExceptionRepository exceptionRepo;

    @Mock
    private DoctorProfileRepository doctorProfileRepo;

    @InjectMocks
    private DoctorScheduleExceptionServiceImpl service;

    private static final Long DOCTOR_ID = 10L;
    private DoctorProfile doctor;
    private CreateScheduleExceptionRequest request;

    @BeforeEach
    void setUp() {
        doctor = mock(DoctorProfile.class);
        request = new CreateScheduleExceptionRequest(
                LocalDateTime.of(2027, 1, 10, 9, 0),
                LocalDateTime.of(2027, 1, 12, 17, 0),
                ScheduleExceptionType.UNAVAILABLE,
                ScheduleExceptionReason.VACATION,
                "Annual Leave");
    }

    // GET SCHEDULE EXCEPTIONS
    @Test
    public void shouldReturnScheduleExceptionsForRequestedDoctor() {
        when(doctor.getId()).thenReturn(DOCTOR_ID);
        when(doctorProfileRepo.findById(DOCTOR_ID))
                .thenReturn(Optional.of(doctor));
        var startsAt = LocalDateTime.of(2027, 1, 10, 9, 0);
        var endsAt = LocalDateTime.of(2027, 1, 12, 17, 0);
        DoctorScheduleException exception = new DoctorScheduleException(
                doctor,
                startsAt,
                endsAt,
                ScheduleExceptionType.UNAVAILABLE,
                ScheduleExceptionReason.VACATION,
                "Annual Leave"
        );
        exception.setId(25L);

        when(exceptionRepo.findByDoctor_Id(DOCTOR_ID))
                .thenReturn(List.of(exception));

        List<ScheduleExceptionResponse> responses = service.getAllScheduleExceptions(DOCTOR_ID);

        assertEquals(1, responses.size());
        ScheduleExceptionResponse response = responses.get(0);
        assertEquals(25L, response.id());
        assertEquals(DOCTOR_ID, response.doctorId());
        assertEquals(exception.getStartsAt(), response.startsAt());
        assertEquals(exception.getEndsAt(), response.endsAt());
        assertEquals(exception.getExceptionType(), response.exceptionType());
        assertEquals(exception.getReasonType(), response.reasonType());
        assertEquals(exception.getReason(), response.reason());

        verify(doctorProfileRepo).findById(DOCTOR_ID);
        verify(exceptionRepo).findByDoctor_Id(DOCTOR_ID);
    }

    @Test
    public void shouldReturnEmptyListWhenDoctorHasNoScheduleExceptions() {
        when(doctorProfileRepo.findById(DOCTOR_ID))
                .thenReturn(Optional.of(doctor));
        when(exceptionRepo.findByDoctor_Id(DOCTOR_ID))
                .thenReturn(List.of());

        List<ScheduleExceptionResponse> responses = service.getAllScheduleExceptions(DOCTOR_ID);

        assertTrue(responses.isEmpty());

        verify(doctorProfileRepo).findById(DOCTOR_ID);
        verify(exceptionRepo).findByDoctor_Id(DOCTOR_ID);
    }

    @Test
    public void shouldThrowDoctorNotFoundExceptionWhenGettingExceptionsForMissingDoctor() {
        when(doctorProfileRepo.findById(DOCTOR_ID)).thenReturn(Optional.empty());

        assertThrows(
                DoctorNotFoundException.class,
                () -> service.getAllScheduleExceptions(DOCTOR_ID));

        verifyNoInteractions(exceptionRepo);

    }

    // CREATE SCHEDULE EXCEPTION
    @ParameterizedTest
    @CsvSource({
            "UNAVAILABLE, VACATION, Annual Leave",
            "AVAILABLE_OVERRIDE, OTHER, Extra Working Hours"
    })
    public void shouldCreateScheduleExceptionForRequestedDoctor(
            ScheduleExceptionType exceptionType,
            ScheduleExceptionReason reasonType,
            String reason
    ) {
        CreateScheduleExceptionRequest request = new CreateScheduleExceptionRequest(
                LocalDateTime.of(2027, 1, 10, 9, 0),
                LocalDateTime.of(2027, 1, 12, 17, 0),
                exceptionType,
                reasonType,
                reason
        );
        when(doctor.getId()).thenReturn(DOCTOR_ID);
        when(doctorProfileRepo.findById(DOCTOR_ID)).thenReturn(Optional.of(doctor));
        when(exceptionRepo.save(any(DoctorScheduleException.class)))
                .thenAnswer(invocation -> {
                    DoctorScheduleException exception = invocation.getArgument(0);
                    exception.setId(25L);
                    return exception;
                });

        ScheduleExceptionResponse response = service.createScheduleException(DOCTOR_ID, request);

        assertEquals(25L, response.id());
        assertEquals(DOCTOR_ID, response.doctorId());
        assertEquals(request.startsAt(), response.startsAt());
        assertEquals(request.endsAt(), response.endsAt());
        assertEquals(request.exceptionType(), response.exceptionType());
        assertEquals(request.reasonType(), response.reasonType());
        assertEquals(request.reason(), response.reason());

        verify(exceptionRepo).save(any(DoctorScheduleException.class));

    }

    @ParameterizedTest
    @CsvSource({
            "2027-01-12T17:00, 2027-01-10T09:00",
            "2027-01-10T09:00, 2027-01-10T09:00"
    })
    void shouldThrowInvalidScheduleExceptionWhenTimeRangeIsInvalid(
            LocalDateTime startsAt,
            LocalDateTime endsAt
    ) {
        when(doctorProfileRepo.findById(DOCTOR_ID)).thenReturn(Optional.of(doctor));
        var invalidRequest = new CreateScheduleExceptionRequest(
                startsAt, endsAt,
                ScheduleExceptionType.UNAVAILABLE,
                ScheduleExceptionReason.VACATION,
                "Annual Leave"
        );

        assertThrows(
                InvalidScheduleException.class,
                () -> service.createScheduleException(DOCTOR_ID, invalidRequest));

        verify(exceptionRepo, never()).save(any(DoctorScheduleException.class));
    }

    @Test
    public void shouldThrowDoctorNotFoundExceptionWhenCreatingExceptionForMissingDoctor() {
        when(doctorProfileRepo.findById(DOCTOR_ID)).thenReturn(Optional.empty());

        assertThrows(
                DoctorNotFoundException.class,
                () -> service.createScheduleException(DOCTOR_ID, request));

        verify(exceptionRepo, never()).save(any(DoctorScheduleException.class));
    }

    // CANCEL SCHEDULE EXCEPTION
    @Test
    public void shouldCancelFutureScheduleExceptionForRequestedDoctor() {
        Long exceptionId = 25L;
        var startsAt = LocalDateTime.now().plusDays(2);
        var endsAt = startsAt.plusDays(1);
        DoctorScheduleException scheduleException = new DoctorScheduleException(
                doctor,
                startsAt,
                endsAt,
                ScheduleExceptionType.UNAVAILABLE,
                ScheduleExceptionReason.VACATION,
                "Annual Leave"
        );
        when(exceptionRepo.findByIdAndDoctor_Id(exceptionId, DOCTOR_ID)).thenReturn(Optional.of(scheduleException));

        service.cancelScheduleException(DOCTOR_ID, exceptionId);

        verify(exceptionRepo).findByIdAndDoctor_Id(exceptionId, DOCTOR_ID);
        verify(exceptionRepo).delete(scheduleException);
    }

    @Test
    public void shouldThrowScheduleExceptionNotFoundExceptionWhenExceptionDoesNotExistForDoctor() {
        Long exceptionId = 25L;

        when(exceptionRepo.findByIdAndDoctor_Id(exceptionId, DOCTOR_ID)).thenReturn(Optional.empty());
        assertThrows(
                ScheduleExceptionNotFoundException.class,
                () -> service.cancelScheduleException(DOCTOR_ID, exceptionId));

        verify(exceptionRepo).findByIdAndDoctor_Id(exceptionId, DOCTOR_ID);
        verify(exceptionRepo, never()).delete(any(DoctorScheduleException.class));
    }

    @ParameterizedTest
    @CsvSource({
            "-1,  1",  // In progress
            "-2, -1"   // Already finished
    })
    public void shouldThrowScheduleExceptionAlreadyStartedExceptionWhenExceptionHasAlreadyStarted(
            int startOffsetHours,
            int endOffsetHours
    ) {
        Long exceptionId = 25L;
        LocalDateTime now = LocalDateTime.now();
        var startsAt = now.plusHours(startOffsetHours);
        var endsAt = now.plusHours(endOffsetHours);
        DoctorScheduleException scheduleException = new DoctorScheduleException(
                doctor,
                startsAt,
                endsAt,
                ScheduleExceptionType.UNAVAILABLE,
                ScheduleExceptionReason.VACATION,
                "Annual Leave"
        );
        when(exceptionRepo.findByIdAndDoctor_Id(exceptionId, DOCTOR_ID))
                .thenReturn(Optional.of(scheduleException));

        assertThrows(
                ScheduleExceptionAlreadyStartedException.class,
                () -> service.cancelScheduleException(DOCTOR_ID, exceptionId));

        verify(exceptionRepo).findByIdAndDoctor_Id(exceptionId, DOCTOR_ID);
        verify(exceptionRepo, never()).delete(any(DoctorScheduleException.class));
    }
}
