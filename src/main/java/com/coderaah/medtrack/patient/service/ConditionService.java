package com.coderaah.medtrack.patient.service;

import com.coderaah.medtrack.patient.domain.PatientCondition;
import com.coderaah.medtrack.patient.domain.PatientConditionStatus;
import com.coderaah.medtrack.patient.domain.PatientProfile;
import com.coderaah.medtrack.patient.dto.ConditionRequest;
import com.coderaah.medtrack.patient.dto.ConditionResponse;
import com.coderaah.medtrack.patient.dto.ConditionStatusRequest;
import com.coderaah.medtrack.patient.dto.ConditionUpdateRequest;
import com.coderaah.medtrack.patient.exception.ConditionNotFoundException;
import com.coderaah.medtrack.patient.exception.PatientNotFoundException;
import com.coderaah.medtrack.patient.repository.PatientConditionRepository;
import com.coderaah.medtrack.patient.repository.PatientProfileRepository;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ConditionService {
    private final PatientConditionRepository conditionRepository;
    private final PatientProfileRepository patientRepository;

    public ConditionService(PatientConditionRepository conditionRepository, PatientProfileRepository patientRepository) {
        this.conditionRepository = conditionRepository;
        this.patientRepository = patientRepository;
    }

    @Transactional
    public ConditionResponse createCondition(Long patientId, ConditionRequest request) {
        PatientProfile profile = patientRepository.findById(patientId)
                .orElseThrow(() -> new PatientNotFoundException(patientId));

        PatientCondition condition = new PatientCondition(
                profile,
                request.conditionName(),
                request.status()
        );
        condition.setConditionCode(request.conditionCode());
        condition.setDiagnosedAt(request.diagnosedAt());
        condition.setNotes(request.notes());

        PatientCondition saved = conditionRepository.save(condition);
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<ConditionResponse> getConditions(Long patientId, PatientConditionStatus status) {
        if (!patientRepository.existsById(patientId)) {
            throw new PatientNotFoundException(patientId);
        }

        List<PatientCondition> conditions;
        if (status == null) {
            conditions = conditionRepository.findByPatientId(patientId);
        } else {
            conditions = conditionRepository.findByPatientIdAndStatus(patientId, status);
        }

        return conditions.stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public ConditionResponse updateCondition(Long patientId, Long conditionId, ConditionUpdateRequest request) {
        PatientCondition condition = conditionRepository.findByIdAndPatientId(conditionId, patientId)
                .orElseThrow(() -> new ConditionNotFoundException(conditionId));

        condition.setConditionName(request.conditionName());
        condition.setConditionCode(request.conditionCode());
        condition.setDiagnosedAt(request.diagnosedAt());
        condition.setNotes(request.notes());

        PatientCondition saved = conditionRepository.save(condition);
        return toResponse(saved);
    }

    @Transactional
    public ConditionResponse changeStatus(Long patientId, Long conditionId, ConditionStatusRequest request) {
        PatientCondition condition = conditionRepository.findByIdAndPatientId(conditionId, patientId)
                .orElseThrow(() -> new ConditionNotFoundException(conditionId));
        condition.setStatus(request.status());

        PatientCondition saved = conditionRepository.save(condition);
        return toResponse(saved);
    }

    private ConditionResponse toResponse(PatientCondition condition) {
        return new ConditionResponse(
                condition.getId(),
                condition.getConditionName(),
                condition.getConditionCode(),
                condition.getDiagnosedAt(),
                condition.getStatus(),
                condition.getNotes()
        );
    }
}
