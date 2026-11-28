package com.coderaah.medtrack.doctor.controller;

import com.coderaah.medtrack.doctor.domain.Specialty;
import com.coderaah.medtrack.doctor.service.SpecialtyService;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.coderaah.medtrack.doctor.dto.CreateSpecialtyRequest;
import org.springframework.web.bind.annotation.RequestBody;


@RestController
@RequestMapping("/api/specialties")

public class SpecialtyController {
    private final SpecialtyService specialtyService;

    public SpecialtyController(SpecialtyService specialtyService) {
        this.specialtyService = specialtyService;
    }

    @PostMapping
    public Specialty createSpecialty(@RequestBody CreateSpecialtyRequest request) {
          Specialty specialty = new Specialty(request.getCode(), request.getName());
        return specialtyService.createSpecialty(specialty);
    }
}
