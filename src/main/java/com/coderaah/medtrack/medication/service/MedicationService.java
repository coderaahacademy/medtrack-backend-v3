package com.coderaah.medtrack.medication.service;

import com.coderaah.medtrack.medication.domain.Medication;
import com.coderaah.medtrack.medication.dto.MedicationRequest;
import com.coderaah.medtrack.medication.dto.MedicationResponse;
import com.coderaah.medtrack.medication.dto.MedicationStatusRequest;
import com.coderaah.medtrack.medication.exception.MedicationNotFoundException;
import com.coderaah.medtrack.medication.repository.MedicationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service
public class MedicationService {
    private final MedicationRepository medicationRepository;


    public MedicationService(MedicationRepository medicationRepository) {
        this.medicationRepository = medicationRepository;

    }

    @Transactional
    public MedicationResponse createMedication(MedicationRequest request){
        Medication medication = medicationRepository.save(new Medication(request.genericName(),
                request.brandName(),
                request.strength(),
                request.strengthUnit(),
                request.dosageForm(),
                request.manufacturer()));
        return toResponse(medication);

    }

    @Transactional(readOnly = true)
    public List<MedicationResponse> getAllMedications(Boolean active, String search){
        List<Medication> medications;
        if(search != null){
            medications = medicationRepository.findByGenericNameContainingIgnoreCaseOrBrandNameContainingIgnoreCase(search, search);
            if(active !=null){
                medications = medications.stream().filter(m -> m.isActive() == active ).toList();
            }
        }

        else if (active != null) {
            medications  = medicationRepository.findByActive(active);
        }
        else {
            medications = medicationRepository.findAll();
        }

        return medications.stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public MedicationResponse getMedicationById (long id){
        Medication medication = medicationRepository.findById(id).orElseThrow(() -> new MedicationNotFoundException(id));
        return toResponse(medication);
    }

    @Transactional
    public MedicationResponse updateMedication(Long id, MedicationRequest medicationRequest){
        Medication medication = medicationRepository.findById(id).orElseThrow(() -> new MedicationNotFoundException(id));

        medication.setBrandName(medicationRequest.brandName());
        medication.setGenericName(medicationRequest.genericName());
        medication.setDosageForm(medicationRequest.dosageForm());
        medication.setManufacturer(medicationRequest.manufacturer());
        medication.setStrength(medicationRequest.strength());
        medication.setStrengthUnit(medicationRequest.strengthUnit());

        Medication updatedMedication = medicationRepository.save(medication);
        return toResponse(updatedMedication);
    }
    @Transactional
    public MedicationResponse updateMedicationStatus(Long id, MedicationStatusRequest request){

        Medication medication = medicationRepository.findById(id).orElseThrow(() -> new MedicationNotFoundException(id));
        medication.setActive(request.active());
        Medication updateMedicationStatus = medicationRepository.save(medication);

        return toResponse(updateMedicationStatus);
    }


    private MedicationResponse toResponse(Medication medication){
        return new MedicationResponse(
        medication.getId(),
         medication.getGenericName(),
         medication.getBrandName(),
         medication.getStrength(),
         medication.getStrengthUnit(),
         medication.getDosageForm(),
         medication.getManufacturer(),
         medication.isActive(),
         medication.getCreatedAt(),
         medication.getUpdatedAt());
    }




}
