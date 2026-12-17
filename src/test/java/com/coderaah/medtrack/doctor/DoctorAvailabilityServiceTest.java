package com.coderaah.medtrack.doctor;

import com.coderaah.medtrack.doctor.domain.DoctorAvailabilityRule;
import com.coderaah.medtrack.doctor.domain.DoctorProfile;
import com.coderaah.medtrack.doctor.dto.AvailabilityRuleResponse;
import com.coderaah.medtrack.doctor.dto.CreateAvailabilityRuleRequest;
import com.coderaah.medtrack.doctor.dto.UpdateAvailabilityRuleRequest;
import com.coderaah.medtrack.doctor.exception.AvailabilityRuleNotFoundException;
import com.coderaah.medtrack.doctor.exception.DoctorNotFoundException;
import com.coderaah.medtrack.doctor.exception.InvalidScheduleException;
import com.coderaah.medtrack.doctor.exception.ScheduleConflictException;
import com.coderaah.medtrack.doctor.repository.DoctorAvailabilityRuleRepository;
import com.coderaah.medtrack.doctor.repository.DoctorProfileRepository;
import com.coderaah.medtrack.doctor.service.DoctorAvailabilityServiceImpl;
import com.coderaah.medtrack.identity.domain.Person;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;


import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class DoctorAvailabilityServiceTest {
    @Mock
    private DoctorAvailabilityRuleRepository ruleRepo;
    @Mock
    private DoctorProfileRepository doctorProfileRepo;
    @InjectMocks
    private DoctorAvailabilityServiceImpl service;

    private DoctorProfile doctor;
    private DoctorAvailabilityRule rule;
    private Person person;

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
        rule = new DoctorAvailabilityRule(
                doctor,
                DayOfWeek.MONDAY,
                LocalTime.of(9, 0),
                LocalTime.of(11, 0),
                true
        );
        rule.setId(1L);
    }

    // GET AVAILABILITY RULES
    @Test
    public void shouldReturnActiveAvailabilityRules() {
        when(doctorProfileRepo.findById(10L))
                .thenReturn(Optional.of(doctor));
        when(ruleRepo.findByDoctor_IdAndActiveTrue(10L))
                .thenReturn(List.of(rule));

        List<AvailabilityRuleResponse> responses = service.getAllAvailabilityRules(10L);

        assertEquals(1, responses.size());
        AvailabilityRuleResponse response = responses.get(0);
        assertEquals(1L, response.id());
        assertEquals(10L, response.doctorId());
        assertEquals(DayOfWeek.MONDAY, response.dayOfWeek());
        assertEquals(LocalTime.of(9, 0), response.startTime());
        assertEquals(LocalTime.of(11, 0), response.endTime());
        assertTrue(response.active());

        verify(doctorProfileRepo).findById(10L);
        verify(ruleRepo).findByDoctor_IdAndActiveTrue(10L);
    }

    @Test
    void shouldThrowExceptionWhenDoctorNotFound() {
        Long missingDoctorId = 99L;
        when(doctorProfileRepo.findById(missingDoctorId))
                .thenReturn(Optional.empty());

        assertThrows(
                DoctorNotFoundException.class,
                () -> service.getAllAvailabilityRules(missingDoctorId)
        );
        verifyNoInteractions(ruleRepo);
    }

    @Test
    void shouldReturnEmptyListWhenNoRulesExist() {
        when(doctorProfileRepo.findById(10L))
                .thenReturn(Optional.of(doctor));
        when(ruleRepo.findByDoctor_IdAndActiveTrue(10L))
                .thenReturn(List.of());

        List<AvailabilityRuleResponse> responses = service.getAllAvailabilityRules(10L);

        assertTrue(responses.isEmpty());
    }

    // CREATE RULE
    @Test
    public void shouldCreateAvailabilityRuleSuccessfully() {
        CreateAvailabilityRuleRequest request = new CreateAvailabilityRuleRequest(
                DayOfWeek.MONDAY,
                LocalTime.of(9, 0),
                LocalTime.of(11, 0)
        );

        when(doctorProfileRepo.findById(10L))
                .thenReturn(Optional.of(doctor));
        when(ruleRepo.existsOverlap(doctor.getId(), request.dayOfWeek(), request.startTime(), request.endTime(), null))
                .thenReturn(false);
        when(ruleRepo.save(any(DoctorAvailabilityRule.class)))
                .thenAnswer(invocation -> {
                    DoctorAvailabilityRule rule = invocation.getArgument(0);
                    rule.setId(1L);
                    return rule;
                });

        AvailabilityRuleResponse response = service.createAvailabilityRule(10L, request);

        assertNotNull(response);
        assertEquals(1L, response.id());
        assertEquals(10L, response.doctorId());
        assertEquals(request.dayOfWeek(), response.dayOfWeek());
        assertEquals(request.startTime(), response.startTime());
        assertEquals(request.endTime(), response.endTime());
        assertTrue(response.active());

        verify(doctorProfileRepo).findById(10L);
        verify(ruleRepo).save(any(DoctorAvailabilityRule.class));
    }

    @ParameterizedTest
    @CsvSource({
            "11:00, 09:00",
            "10:00, 10:00"
    })
    public void shouldThrowExceptionWhenTimeRangeIsInvalid(
            LocalTime startTime,
            LocalTime endTime
    ) {
        CreateAvailabilityRuleRequest invalidRequest = new CreateAvailabilityRuleRequest(
                DayOfWeek.MONDAY,
                startTime,
                endTime
        );

        when(doctorProfileRepo.findById(10L))
                .thenReturn(Optional.of(doctor));

        assertThrows(
                InvalidScheduleException.class,
                () -> service.createAvailabilityRule(10L, invalidRequest)
        );

        verify(ruleRepo, never()).save(any(DoctorAvailabilityRule.class));
    }

    @Test
    public void shouldThrowExceptionWhenOverlapExists() {
        CreateAvailabilityRuleRequest overlapRequest = new CreateAvailabilityRuleRequest(
                DayOfWeek.MONDAY,
                LocalTime.of(9, 0),
                LocalTime.of(11, 0)
        );

        when(doctorProfileRepo.findById(10L))
                .thenReturn(Optional.of(doctor));
        when(ruleRepo.existsOverlap(doctor.getId(), overlapRequest.dayOfWeek(), overlapRequest.startTime(), overlapRequest.endTime(), null))
                .thenReturn(true);

        assertThrows(
                ScheduleConflictException.class,
                () -> service.createAvailabilityRule(10L, overlapRequest)
        );

        verify(ruleRepo, never()).save(any(DoctorAvailabilityRule.class));
    }

    @Test
    public void shouldRejectCreateWhenDoctorNotFound() {
        Long missingDoctorId = 99L;
        CreateAvailabilityRuleRequest request = new CreateAvailabilityRuleRequest(
                DayOfWeek.MONDAY,
                LocalTime.of(9, 0),
                LocalTime.of(11, 0)
        );
        when(doctorProfileRepo.findById(missingDoctorId))
                .thenReturn(Optional.empty());

        assertThrows(DoctorNotFoundException.class, () -> service.createAvailabilityRule(missingDoctorId, request)
        );

        verify(ruleRepo, never()).save(any(DoctorAvailabilityRule.class));
    }

    // UPDATE RULE
    @Test
    public void shouldUpdateAvailabilityRuleSuccessfully() {
        UpdateAvailabilityRuleRequest request = new UpdateAvailabilityRuleRequest(
                DayOfWeek.THURSDAY,
                LocalTime.of(10, 0),
                LocalTime.of(12, 0)
        );

        when(ruleRepo.findByIdAndDoctor_IdAndActiveTrue(rule.getId(), doctor.getId()))
                .thenReturn(Optional.of(rule));
        when(ruleRepo.existsOverlap(doctor.getId(), request.dayOfWeek(), request.startTime(), request.endTime(), rule.getId()))
                .thenReturn(false);
        when(ruleRepo.save(any(DoctorAvailabilityRule.class)))
                .thenReturn(rule);

        AvailabilityRuleResponse response = service.updateAvailabilityRule(doctor.getId(), rule.getId(), request);

        assertNotNull(response);
        assertEquals(rule.getId(), response.id());
        assertEquals(doctor.getId(), response.doctorId());
        assertEquals(request.dayOfWeek(), response.dayOfWeek());
        assertEquals(request.startTime(), response.startTime());
        assertEquals(request.endTime(), response.endTime());
        assertTrue(response.active());

        verify(ruleRepo).findByIdAndDoctor_IdAndActiveTrue(rule.getId(), doctor.getId());
        verify(ruleRepo).save(any(DoctorAvailabilityRule.class));
    }

    @ParameterizedTest
    @CsvSource({
            "11:00, 09:00",
            "10:00, 10:00"
    })
    public void shouldRejectUpdateWhenTimeRangeIsInvalid(
            LocalTime startTime,
            LocalTime endTime
    ) {
        UpdateAvailabilityRuleRequest request = new UpdateAvailabilityRuleRequest(DayOfWeek.MONDAY,
                startTime,
                endTime
        );
        when(ruleRepo.findByIdAndDoctor_IdAndActiveTrue(rule.getId(), doctor.getId()))
                .thenReturn(Optional.of(rule));

        assertThrows(
                InvalidScheduleException.class,
                () -> service.updateAvailabilityRule(doctor.getId(), rule.getId(), request));

        verify(ruleRepo, never()).save(any(DoctorAvailabilityRule.class));
    }

    @Test
    public void shouldRejectUpdateWhenTimeRangeOverlapsAnotherRule() {
        UpdateAvailabilityRuleRequest request = new UpdateAvailabilityRuleRequest(
                DayOfWeek.TUESDAY,
                LocalTime.of(10, 0),
                LocalTime.of(12, 0)
        );

        when(ruleRepo.findByIdAndDoctor_IdAndActiveTrue(rule.getId(), doctor.getId()))
                .thenReturn(Optional.of(rule));
        when(ruleRepo.existsOverlap(
                doctor.getId(), request.dayOfWeek(),
                request.startTime(), request.endTime(), rule.getId()
        )).thenReturn(true);

        assertThrows(ScheduleConflictException.class, () -> service.updateAvailabilityRule(doctor.getId(), rule.getId(), request));

        verify(ruleRepo, never()).save(any(DoctorAvailabilityRule.class));
    }

    @Test
    public void shouldRejectUpdateWhenRuleBelongsToAnotherDoctor() {
        Long otherDoctorId = 20L;
        Long ruleId = rule.getId();
        UpdateAvailabilityRuleRequest request = new UpdateAvailabilityRuleRequest(
                DayOfWeek.TUESDAY,
                LocalTime.of(10, 0),
                LocalTime.of(12, 0)
        );

        when(ruleRepo.findByIdAndDoctor_IdAndActiveTrue(ruleId, otherDoctorId))
                .thenReturn(Optional.empty());

        assertThrows(
                AvailabilityRuleNotFoundException.class,
                () -> service.updateAvailabilityRule(otherDoctorId, ruleId, request)
        );

        verify(ruleRepo).findByIdAndDoctor_IdAndActiveTrue(ruleId, otherDoctorId);
        verify(ruleRepo, never()).save(any(DoctorAvailabilityRule.class));
    }

    // DELETE RULE
    @Test
    public void shouldDeactivateAvailabilityRuleSuccessfully() {
        when(ruleRepo.findByIdAndDoctor_Id(rule.getId(), doctor.getId()))
                .thenReturn(Optional.of(rule));

        service.deleteAvailabilityRule(doctor.getId(), rule.getId());

        assertFalse(rule.isActive());
        verify(ruleRepo).save(rule);
    }

    @Test
    public void shouldThrowWhenDeletingRuleNotFoundForDoctor() {
        Long ruleId = 99L;
        Long doctorId = doctor.getId();

        when(ruleRepo.findByIdAndDoctor_Id(ruleId, doctorId))
                .thenReturn(Optional.empty());

        assertThrows(
                AvailabilityRuleNotFoundException.class,
                () -> service.deleteAvailabilityRule(doctorId, ruleId)
        );

        verify(ruleRepo).findByIdAndDoctor_Id(ruleId, doctorId);
        verify(ruleRepo, never()).save(any(DoctorAvailabilityRule.class));
    }

}
