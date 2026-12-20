package com.coderaah.medtrack.patient.service;

import com.coderaah.medtrack.patient.repository.PatientConditionRepository;
import com.coderaah.medtrack.patient.repository.PatientProfileRepository;
import org.springframework.stereotype.Service;

@Service
public class ConditionService {
    private final PatientConditionRepository conditionRepository;
    private final PatientProfileRepository patientRepository;

    public ConditionService(PatientConditionRepository conditionRepository, PatientProfileRepository patientRepository) {
        this.conditionRepository = conditionRepository;
        this.patientRepository = patientRepository;
    }
}
