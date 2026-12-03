package com.coderaah.medtrack.doctor.controller;
import com.coderaah.medtrack.doctor.dto.DoctorCreateRequest;
import com.coderaah.medtrack.doctor.dto.DoctorResponse;
import com.coderaah.medtrack.doctor.dto.DoctorStatusRequest;
import com.coderaah.medtrack.doctor.dto.DoctorUpdateRequest;
import com.coderaah.medtrack.doctor.service.DoctorService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/doctors")
public class DoctorController {

    private final DoctorService doctorService;

    public DoctorController(DoctorService doctorService) {
        this.doctorService = doctorService;
    }

    @PostMapping
    public ResponseEntity<DoctorResponse> createDoctor(
            @Valid @RequestBody DoctorCreateRequest request
    ) {
        DoctorResponse response = doctorService.createDoctor(request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    @GetMapping("/{id}")
    public ResponseEntity<DoctorResponse> getDoctorById(
            @PathVariable Long id
    ) {
        return ResponseEntity.ok(
                doctorService.getDoctorById(id)
        );
    }

    @GetMapping
    public ResponseEntity<List<DoctorResponse>> getAllDoctors() {

        return ResponseEntity.ok(
                doctorService.getAllDoctors()
        );
    }

    @PutMapping("/{id}")
    public ResponseEntity<DoctorResponse> updateDoctor(
            @PathVariable Long id,
            @Valid @RequestBody DoctorUpdateRequest request
    ) {
        return ResponseEntity.ok(
                doctorService.updateDoctor(id, request)
        );
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<DoctorResponse> updateDoctorStatus(
            @PathVariable Long id,
            @Valid @RequestBody DoctorStatusRequest request
    ) {
        return ResponseEntity.ok(
                doctorService.updateDoctorStatus(id, request)
        );
    }
}
