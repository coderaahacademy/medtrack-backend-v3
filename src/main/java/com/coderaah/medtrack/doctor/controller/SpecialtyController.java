package com.coderaah.medtrack.doctor.controller;

import com.coderaah.medtrack.doctor.domain.Specialty;
import com.coderaah.medtrack.doctor.service.SpecialtyService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import com.coderaah.medtrack.doctor.dto.CreateSpecialtyRequest;
import java.util.List;


@RestController
@RequestMapping("/api/specialties")

public class SpecialtyController {
    private final SpecialtyService specialtyService;

    public SpecialtyController(SpecialtyService specialtyService) {
        this.specialtyService = specialtyService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Specialty createSpecialty(@Valid @RequestBody CreateSpecialtyRequest request) {
          Specialty specialty = new Specialty(request.getCode(), request.getName());
        return specialtyService.createSpecialty(specialty);
    }

    @GetMapping
    public List<Specialty>getAllSpecialties() {
        return specialtyService.getAllSpecialties();
    }
}
