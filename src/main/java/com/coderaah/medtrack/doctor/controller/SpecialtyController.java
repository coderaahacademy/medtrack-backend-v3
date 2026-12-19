package com.coderaah.medtrack.doctor.controller;

import com.coderaah.medtrack.doctor.domain.Specialty;
import com.coderaah.medtrack.doctor.service.SpecialtyService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import com.coderaah.medtrack.doctor.dto.CreateSpecialtyRequest;
import java.util.List;
import com.coderaah.medtrack.doctor.dto.SpecialtyResponse;


@RestController
@RequestMapping("/api/specialties")

public class SpecialtyController {
    private final SpecialtyService specialtyService;

    public SpecialtyController(SpecialtyService specialtyService) {
        this.specialtyService = specialtyService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public SpecialtyResponse createSpecialty(@Valid @RequestBody CreateSpecialtyRequest request) {
          Specialty specialty = new Specialty(request.getCode(), request.getName());
          Specialty savedSpecialty = specialtyService.createSpecialty(specialty);

        return new SpecialtyResponse(
                savedSpecialty.getId(),
                savedSpecialty.getCode(),
                savedSpecialty.getName(),
                savedSpecialty.isActive(),
                savedSpecialty.getCreatedAt(),
                savedSpecialty.getUpdatedAt()
        );
    }

    @GetMapping
    public List<SpecialtyResponse>getAllSpecialties() {
        return specialtyService.getAllSpecialties()
                .stream()
                .map(specialty -> new SpecialtyResponse(
                        specialty.getId(),
                        specialty.getCode(),
                        specialty.getName(),
                        specialty.isActive(),
                        specialty.getCreatedAt(),
                        specialty.getUpdatedAt()
                ))
                .toList();
    }
}
