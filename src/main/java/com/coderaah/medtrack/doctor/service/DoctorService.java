package com.coderaah.medtrack.doctor.service;

import com.coderaah.medtrack.doctor.dto.DoctorCreateRequest;
import com.coderaah.medtrack.doctor.dto.DoctorResponse;
import com.coderaah.medtrack.doctor.dto.DoctorStatusRequest;
import com.coderaah.medtrack.doctor.dto.DoctorUpdateRequest;

import java.util.List;

public interface DoctorService {

    DoctorResponse createDoctor(DoctorCreateRequest request);

    DoctorResponse getDoctorById(Long id);

    List<DoctorResponse> getAllDoctors();

    DoctorResponse updateDoctor(Long id, DoctorUpdateRequest request);

    DoctorResponse updateDoctorStatus(Long id, DoctorStatusRequest request);
}
