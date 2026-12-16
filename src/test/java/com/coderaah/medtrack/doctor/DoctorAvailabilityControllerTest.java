package com.coderaah.medtrack.doctor;

import com.coderaah.medtrack.doctor.controller.DoctorAvailabilityController;
import com.coderaah.medtrack.doctor.dto.AvailabilityRuleResponse;
import com.coderaah.medtrack.doctor.dto.CreateAvailabilityRuleRequest;
import com.coderaah.medtrack.doctor.dto.UpdateAvailabilityRuleRequest;
import com.coderaah.medtrack.doctor.exception.AvailabilityRuleNotFoundException;
import com.coderaah.medtrack.doctor.service.DoctorAvailabilityService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.List;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;


@WebMvcTest(DoctorAvailabilityController.class)
public class DoctorAvailabilityControllerTest {
    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private DoctorAvailabilityService service;

    // GET AVAILABILITY RULES OF A DOCTOR
    @Test
    public void shouldReturnWeeklyRulesForRequestedDoctor() throws Exception {
        long doctorId = 10L;
        var rule = new AvailabilityRuleResponse(25L, doctorId, DayOfWeek.MONDAY,
                LocalTime.of(9, 0), LocalTime.of(12, 0), true
        );

        when(service.getAllAvailabilityRules(doctorId)).thenReturn(List.of(rule));
        mockMvc.perform(get("/api/doctors/{doctorId}/availability", doctorId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(25))
                .andExpect(jsonPath("$[0].doctorId").value(10))
                .andExpect(jsonPath("$[0].dayOfWeek").value("MONDAY"))
                .andExpect(jsonPath("$[0].startTime").value("09:00:00"))
                .andExpect(jsonPath("$[0].endTime").value("12:00:00"))
                .andExpect(jsonPath("$[0].active").value(true));

        verify(service).getAllAvailabilityRules(doctorId);
    }

    // CREATE RULE
    @Test
    public void shouldCreateWeeklyRuleAndReturn201() throws Exception {
        Long doctorId = 10L;

        var request = new CreateAvailabilityRuleRequest(
                DayOfWeek.MONDAY, LocalTime.of(10, 0), LocalTime.of(12, 0)
        );
        var response = new AvailabilityRuleResponse(
                25L, doctorId, request.dayOfWeek(),
                request.startTime(), request.endTime(), true
        );

        when(service.createAvailabilityRule(doctorId, request)).thenReturn(response);
        mockMvc.perform(post("/api/doctors/{doctorId}/availability", doctorId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "dayOfWeek": "MONDAY",
                                  "startTime": "10:00:00",
                                  "endTime": "12:00:00"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(25))
                .andExpect(jsonPath("$.doctorId").value(10))
                .andExpect(jsonPath("$.dayOfWeek").value("MONDAY"))
                .andExpect(jsonPath("$.startTime").value("10:00:00"))
                .andExpect(jsonPath("$.endTime").value("12:00:00"))
                .andExpect(jsonPath("$.active").value(true));

        verify(service).createAvailabilityRule(doctorId, request);

    }

    // DTO VALIDATION
    @Test
    public void shouldReturn400WhenStartTimeIsMissing() throws Exception {
        Long doctorId = 10L;
        mockMvc.perform(post("/api/doctors/{doctorId}/availability", doctorId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "dayOfWeek": "MONDAY",
                                  "endTime": "12:00:00"
                                }
                                """))
                .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.details.startTime").exists());

        verifyNoInteractions(service);
    }

    // UPDATE RULE
    @Test
    public void shouldUpdateWeeklyRuleAndReturn200() throws Exception {
        Long doctorId = 10L;
        Long ruleId = 25L;
        var request = new UpdateAvailabilityRuleRequest(
                DayOfWeek.TUESDAY, LocalTime.of(14, 0), LocalTime.of(16, 0)
        );
        var response = new AvailabilityRuleResponse(
                ruleId, doctorId, request.dayOfWeek(),
                request.startTime(), request.endTime(), true
        );

        when(service.updateAvailabilityRule(doctorId, ruleId, request)).thenReturn(response);
        mockMvc.perform(put("/api/doctors/{doctorId}/availability/{ruleId}", doctorId, ruleId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "dayOfWeek": "TUESDAY",
                                  "startTime": "14:00:00",
                                  "endTime": "16:00:00"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(25))
                .andExpect(jsonPath("$.doctorId").value(10))
                .andExpect(jsonPath("$.dayOfWeek").value("TUESDAY"))
                .andExpect(jsonPath("$.startTime").value("14:00:00"))
                .andExpect(jsonPath("$.endTime").value("16:00:00"));

        verify(service).updateAvailabilityRule(doctorId, ruleId, request);
    }
    // DTO VALIDATION
    @Test
    public void shouldReturn400WhenUpdatingRuleWithoutEndTime() throws Exception {
        Long doctorId = 10L;
        Long ruleId = 25L;
        mockMvc.perform(put("/api/doctors/{doctorId}/availability/{ruleId}", doctorId, ruleId)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                                {
                                  "dayOfWeek": "TUESDAY",
                                  "startTime": "14:00:00"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details.endTime").exists());

        verifyNoInteractions(service);
    }
    // DELETE RULE
    @Test
    public void shouldDeleteWeeklyRuleAndReturn204() throws Exception {
        Long doctorId = 10L;
        Long ruleId = 25L;
        mockMvc.perform(delete("/api/doctors/{doctorId}/availability/{ruleId}", doctorId, ruleId))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        verify(service).deleteAvailabilityRule(doctorId, ruleId);
    }
    @Test
    public void shouldReturn404WhenRuleToDeleteIsNotFound() throws Exception {
        Long doctorId = 10L;
        Long ruleId = 25L;
        
        doThrow(AvailabilityRuleNotFoundException.class).when(service).deleteAvailabilityRule(doctorId, ruleId);
        mockMvc.perform(delete("/api/doctors/{doctorId}/availability/{ruleId}", doctorId, ruleId))
                .andExpect(status().isNotFound());

        verify(service).deleteAvailabilityRule(doctorId, ruleId);
    }
}
