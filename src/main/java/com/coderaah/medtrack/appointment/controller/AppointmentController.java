package com.coderaah.medtrack.appointment.controller;

import com.coderaah.medtrack.appointment.dto.AppointmentRequest;
import com.coderaah.medtrack.appointment.dto.AppointmentResponse;
import com.coderaah.medtrack.appointment.service.AppointmentService;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api")
public class AppointmentController {

    private final AppointmentService appointmentService;

    public AppointmentController(AppointmentService appointmentService) {
        this.appointmentService = appointmentService;
    }

    // Create a new appointment
    @PostMapping("/appointments")
    public ResponseEntity<AppointmentResponse> createAppointment(
            @RequestBody AppointmentRequest request) {

        AppointmentResponse response =
                appointmentService.createAppointment(request);

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    // Get appointment by ID
    @GetMapping("/appointments/{id}")
    public ResponseEntity<AppointmentResponse> getAppointmentById(
            @PathVariable Long id) {

        AppointmentResponse response =
                appointmentService.getAppointmentById(id);

        return ResponseEntity.ok(response);
    }

    // Get all appointments for a patient
    @GetMapping("/patients/{patientId}/appointments")
    public ResponseEntity<List<AppointmentResponse>> getAppointmentsForPatient(
            @PathVariable Long patientId) {

        List<AppointmentResponse> appointments =
                appointmentService.getAppointmentsForPatient(patientId);

        return ResponseEntity.ok(appointments);
    }

    // Get doctor appointments, optionally filtered by date
    @GetMapping("/doctors/{doctorId}/appointments")
    public ResponseEntity<List<AppointmentResponse>> getAppointmentsForDoctor(
            @PathVariable Long doctorId,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {

        List<AppointmentResponse> appointments;

        if (date != null) {
            appointments =
                    appointmentService.getAppointmentsForDoctorByDate(doctorId, date);
        } else {
            appointments =
                    appointmentService.getAppointmentsForDoctor(doctorId);
        }

        return ResponseEntity.ok(appointments);
    }

    // Confirm an appointment
    @PatchMapping("/appointments/{id}/confirm")
    public ResponseEntity<Void> confirmAppointment(
            @PathVariable Long id) {

        appointmentService.confirmAppointment(id);

        return ResponseEntity.noContent().build();
    }

    // Cancel an appointment
    @PatchMapping("/appointments/{id}/cancel")
    public ResponseEntity<Void> cancelAppointment(
            @PathVariable Long id,
            @RequestBody CancelAppointmentRequest request) {

        appointmentService.cancelAppointment(id, request.reason());

        return ResponseEntity.noContent().build();
    }

    // Complete an appointment
    @PatchMapping("/appointments/{id}/complete")
    public ResponseEntity<Void> completeAppointment(
            @PathVariable Long id) {

        appointmentService.completeAppointment(id);

        return ResponseEntity.noContent().build();
    }

    // Mark an appointment as no-show
    @PatchMapping("/appointments/{id}/no-show")
    public ResponseEntity<Void> markAppointmentAsNoShow(
            @PathVariable Long id) {

        appointmentService.markAppointmentAsNoShow(id);

        return ResponseEntity.noContent().build();
    }

    public record CancelAppointmentRequest(String reason) {
    }
}