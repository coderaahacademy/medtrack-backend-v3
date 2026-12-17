package com.coderaah.medtrack.doctor.controller;

import com.coderaah.medtrack.doctor.dto.CreateScheduleExceptionRequest;
import com.coderaah.medtrack.doctor.dto.ScheduleExceptionResponse;
import com.coderaah.medtrack.doctor.service.DoctorScheduleExceptionService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/doctors/{doctorId}/schedule-exceptions")
public class DoctorScheduleExceptionController {

    private final DoctorScheduleExceptionService service;

    public DoctorScheduleExceptionController(DoctorScheduleExceptionService service) {
        this.service = service;
    }

    @GetMapping
    public ResponseEntity<List<ScheduleExceptionResponse>> getAllScheduleExceptions(
            @PathVariable Long doctorId
    ) {
        return ResponseEntity.ok(service.getAllScheduleExceptions(doctorId));
    }

    @PostMapping
    public ResponseEntity<ScheduleExceptionResponse> createScheduleException(
            @PathVariable Long doctorId,
            @Valid @RequestBody CreateScheduleExceptionRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(service.createScheduleException(doctorId, request));
    }

    @DeleteMapping("/{exceptionId}")
    public ResponseEntity<Void> cancelScheduleException(
            @PathVariable Long doctorId,
            @PathVariable Long exceptionId
    ) {
        service.cancelScheduleException(doctorId, exceptionId);
        return ResponseEntity.noContent().build();
    }
}
