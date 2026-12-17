package com.coderaah.medtrack.doctor;


import com.coderaah.medtrack.doctor.controller.DoctorScheduleExceptionController;
import com.coderaah.medtrack.doctor.domain.ScheduleExceptionReason;
import com.coderaah.medtrack.doctor.domain.ScheduleExceptionType;
import com.coderaah.medtrack.doctor.dto.CreateScheduleExceptionRequest;
import com.coderaah.medtrack.doctor.dto.ScheduleExceptionResponse;
import com.coderaah.medtrack.doctor.exception.DoctorNotFoundException;
import com.coderaah.medtrack.doctor.exception.InvalidScheduleException;
import com.coderaah.medtrack.doctor.exception.ScheduleExceptionAlreadyStartedException;
import com.coderaah.medtrack.doctor.exception.ScheduleExceptionNotFoundException;
import com.coderaah.medtrack.doctor.service.DoctorScheduleExceptionService;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;

import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;


import java.time.LocalDateTime;
import java.util.List;

import static org.hamcrest.Matchers.hasSize;
import static org.mockito.Mockito.*;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;


@WebMvcTest(DoctorScheduleExceptionController.class)
public class DoctorScheduleExceptionControllerTest {
    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;
    @MockitoBean
    private DoctorScheduleExceptionService service;

    // CREATE SCHEDULE EXCEPTION
    @Test
    public void shouldCreateScheduleExceptionAndReturn201() throws Exception {
        Long doctorId = 10L;
        Long exceptionId = 25L;
        String reason = "A".repeat(255);
        CreateScheduleExceptionRequest request = new CreateScheduleExceptionRequest(
                LocalDateTime.of(2027, 1, 10, 9, 0),
                LocalDateTime.of(2027, 1, 10, 17, 0),
                ScheduleExceptionType.UNAVAILABLE,
                ScheduleExceptionReason.VACATION,
                reason
        );
        ScheduleExceptionResponse response = new ScheduleExceptionResponse(
                exceptionId,
                doctorId,
                request.startsAt(),
                request.endsAt(),
                request.exceptionType(),
                request.reasonType(),
                request.reason()
        );

        when(service.createScheduleException(doctorId, request)).thenReturn(response);

        mockMvc.perform(post("/api/doctors/{doctorId}/schedule-exceptions", doctorId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(exceptionId))
                .andExpect(jsonPath("$.doctorId").value(doctorId))
                .andExpect(jsonPath("$.startsAt").value("2027-01-10T09:00:00"))
                .andExpect(jsonPath("$.endsAt").value("2027-01-10T17:00:00"))
                .andExpect(jsonPath("$.exceptionType").value("UNAVAILABLE"))
                .andExpect(jsonPath("$.reasonType").value("VACATION"))
                .andExpect(jsonPath("$.reason").value(reason));

        verify(service).createScheduleException(doctorId, request);
    }

    @Test
    public void shouldReturn404WhenDoctorNotFound() throws Exception {
        Long doctorId = 10L;
        CreateScheduleExceptionRequest request = new CreateScheduleExceptionRequest(
                LocalDateTime.of(2027, 1, 10, 9, 0),
                LocalDateTime.of(2027, 1, 10, 17, 0),
                ScheduleExceptionType.UNAVAILABLE,
                ScheduleExceptionReason.VACATION,
                "Annual Leave"
        );

        when(service.createScheduleException(doctorId, request))
                .thenThrow(new DoctorNotFoundException(doctorId));

        mockMvc.perform(post("/api/doctors/{doctorId}/schedule-exceptions", doctorId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message")
                        .value("Doctor not found with id: " + doctorId));

        verify(service).createScheduleException(doctorId, request);
    }

    @Test
    public void shouldReturn400WhenScheduleExceptionIsInvalid() throws Exception {
        Long doctorId = 10L;
        CreateScheduleExceptionRequest request = new CreateScheduleExceptionRequest(
                LocalDateTime.of(2027, 1, 10, 17, 0),
                LocalDateTime.of(2027, 1, 10, 9, 0),
                ScheduleExceptionType.UNAVAILABLE,
                ScheduleExceptionReason.VACATION,
                "Annual Leave"
        );

        when(service.createScheduleException(doctorId, request))
                .thenThrow(new InvalidScheduleException());

        mockMvc.perform(post("/api/doctors/{doctorId}/schedule-exceptions", doctorId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message")
                        .value("Start time must be before end time"));

        verify(service).createScheduleException(doctorId, request);
    }

    // DTO VALIDATION
    @ParameterizedTest
    @ValueSource(strings = {"startsAt", "endsAt", "exceptionType"})
    public void shouldReturn400WhenRequiredFieldIsMissing(String missingField) throws Exception {
        Long doctorId = 10L;
        ObjectNode request = objectMapper.createObjectNode();

        request.put("startsAt", "2027-01-10T09:00:00");
        request.put("endsAt", "2027-01-10T17:00:00");
        request.put("exceptionType", "UNAVAILABLE");
        request.put("reasonType", "VACATION");
        request.put("reason", "Annual Leave");

        request.remove(missingField);

        mockMvc.perform(post("/api/doctors/{doctorId}/schedule-exceptions", doctorId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details." + missingField).exists());

        verifyNoInteractions(service);
    }

    @Test
    public void shouldReturn400WhenReasonExceeds255Characters() throws Exception {
        Long doctorId = 10L;
        String reason = "A".repeat(256);
        CreateScheduleExceptionRequest request = new CreateScheduleExceptionRequest(
                LocalDateTime.of(2027, 1, 10, 9, 0),
                LocalDateTime.of(2027, 1, 10, 17, 0),
                ScheduleExceptionType.UNAVAILABLE,
                ScheduleExceptionReason.VACATION,
                reason
        );

        mockMvc.perform(post("/api/doctors/{doctorId}/schedule-exceptions", doctorId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details.reason").exists());

        verifyNoInteractions(service);
    }

    // GET SCHEDULE EXCEPTIONS
    @Test
    public void shouldReturnScheduleExceptionsForRequestedDoctor() throws Exception {
        Long doctorId = 10L;
        ScheduleExceptionResponse response1 = new ScheduleExceptionResponse(
                1L,
                doctorId,
                LocalDateTime.of(2027, 1, 10, 9, 0),
                LocalDateTime.of(2027, 1, 10, 17, 0),
                ScheduleExceptionType.UNAVAILABLE,
                ScheduleExceptionReason.VACATION,
                "Annual Leave"
        );
        ScheduleExceptionResponse response2 = new ScheduleExceptionResponse(
                2L,
                doctorId,
                LocalDateTime.of(2027, 2, 10, 8, 0),
                LocalDateTime.of(2027, 2, 10, 14, 0),
                ScheduleExceptionType.AVAILABLE_OVERRIDE,
                ScheduleExceptionReason.TRAINING,
                "Training"
        );

        when(service.getAllScheduleExceptions(doctorId)).thenReturn(List.of(response1, response2));

        mockMvc.perform(get("/api/doctors/{doctorId}/schedule-exceptions", doctorId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[1].id").value(2))
                .andExpect(jsonPath("$[0].doctorId").value(doctorId))
                .andExpect(jsonPath("$[1].doctorId").value(doctorId))
                .andExpect(jsonPath("$[0].exceptionType").value(ScheduleExceptionType.UNAVAILABLE.name()))
                .andExpect(jsonPath("$[1].exceptionType").value(ScheduleExceptionType.AVAILABLE_OVERRIDE.name()));

        verify(service).getAllScheduleExceptions(doctorId);
    }

    @Test
    public void shouldReturnEmptyListWhenDoctorHasNoScheduleExceptions() throws Exception {
        Long doctorId = 10L;

        when(service.getAllScheduleExceptions(doctorId)).thenReturn(List.of());

        mockMvc.perform(get("/api/doctors/{doctorId}/schedule-exceptions", doctorId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));

        verify(service).getAllScheduleExceptions(doctorId);
    }

    @Test
    public void shouldReturn404WhenGettingScheduleExceptionsForNonExistingDoctor() throws Exception {
        Long doctorId = 10L;

        when(service.getAllScheduleExceptions(doctorId)).thenThrow(new DoctorNotFoundException(doctorId));

        mockMvc.perform(get("/api/doctors/{doctorId}/schedule-exceptions", doctorId))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message")
                        .value("Doctor not found with id: " + doctorId));

        verify(service).getAllScheduleExceptions(doctorId);
    }

    // CANCEL SCHEDULE EXCEPTION
    @Test
    public void shouldCancelScheduleExceptionAndReturn204() throws Exception {
        Long doctorId = 10L;
        Long exceptionId = 25L;

        mockMvc.perform(delete("/api/doctors/{doctorId}/schedule-exceptions/{exceptionId}", doctorId, exceptionId))
                .andExpect(status().isNoContent());

        verify(service).cancelScheduleException(doctorId, exceptionId);
    }

    @Test
    public void shouldReturn404WhenScheduleExceptionToCancelIsNotFound() throws Exception {
        Long doctorId = 10L;
        Long exceptionId = 25L;

        doThrow(new ScheduleExceptionNotFoundException(exceptionId))
                .when(service)
                .cancelScheduleException(doctorId, exceptionId);

        mockMvc.perform(delete("/api/doctors/{doctorId}/schedule-exceptions/{exceptionId}", doctorId, exceptionId))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message")
                        .value("Schedule exception not found with id: " + exceptionId));

        verify(service).cancelScheduleException(doctorId, exceptionId);
    }

    @Test
    public void shouldReturn409WhenScheduleExceptionHasAlreadyStarted() throws Exception {
        Long doctorId = 10L;
        Long exceptionId = 25L;

        doThrow(new ScheduleExceptionAlreadyStartedException(exceptionId))
                .when(service)
                .cancelScheduleException(doctorId, exceptionId);

        mockMvc.perform(delete("/api/doctors/{doctorId}/schedule-exceptions/{exceptionId}", doctorId, exceptionId))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message")
                        .value("Cannot cancel schedule exception with id " + exceptionId + ": it has already started"));

        verify(service).cancelScheduleException(doctorId, exceptionId);
    }
}
