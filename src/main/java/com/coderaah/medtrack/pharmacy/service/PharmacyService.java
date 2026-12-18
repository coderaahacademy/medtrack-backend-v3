package com.coderaah.medtrack.pharmacy.service;
import com.coderaah.medtrack.pharmacy.dto.PharmacyStatusRequest;
import org.springframework.stereotype.Service;
import com.coderaah.medtrack.pharmacy.repository.PharmacyRepository;
import com.coderaah.medtrack.pharmacy.domain.Pharmacy;
import com.coderaah.medtrack.pharmacy.dto.PharmacyResponse;
import com.coderaah.medtrack.pharmacy.dto.PharmacyRequest;
import com.coderaah.medtrack.pharmacy.exception.PharmacyAlreadyExistsException;
import org.springframework.transaction.annotation.Transactional;
import com.coderaah.medtrack.pharmacy.exception.PharmacyNotFoundException;
import java.util.List;

@Service
public class PharmacyService {

    private final PharmacyRepository pharmacyRepository;

    public PharmacyService(PharmacyRepository pharmacyRepository) {
        this.pharmacyRepository = pharmacyRepository;
    }


    // Converts a Pharmacy entity into an API response DTO.
    private PharmacyResponse toResponse(Pharmacy pharmacy) {
        return new PharmacyResponse(
                pharmacy.getId(),
                pharmacy.isActive(),
                pharmacy.getCreatedAt(),
                pharmacy.getUpdatedAt(),
                pharmacy.getName(),
                pharmacy.getLicenseNumber(),
                pharmacy.getEmail(),
                pharmacy.getPhone(),
                pharmacy.getStreet(),
                pharmacy.getCity(),
                pharmacy.getPostalCode(),
                pharmacy.getCountry()
        );
    }

    @Transactional
    public PharmacyResponse createPharmacy(PharmacyRequest request) {

        // Prevent duplicate pharmacy registrations.
        if (pharmacyRepository.existsByLicenseNumber(request.licenseNumber())) {
            throw new PharmacyAlreadyExistsException(request.licenseNumber());
        }

        Pharmacy pharmacy = new Pharmacy(
                request.name(),
                request.licenseNumber(),
                request.phone(),
                request.email(),
                request.street(),
                request.city(),
                request.postalCode(),
                request.country(),
                true
        );

        Pharmacy savedPharmacy = pharmacyRepository.save(pharmacy);

        return toResponse(savedPharmacy);
    }

    @Transactional(readOnly = true)
    public PharmacyResponse getPharmacyById(Long id) {
        Pharmacy pharmacy = pharmacyRepository.findById(id)
                .orElseThrow(() -> new PharmacyNotFoundException(id));

        return toResponse(pharmacy);
    }

    @Transactional(readOnly = true)
    public List<PharmacyResponse> getAllPharmacies() {
        List<Pharmacy> pharmacies = pharmacyRepository.findAll();

        return pharmacies.stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public PharmacyResponse updatePharmacy(Long id, PharmacyRequest request) {

        // Find the pharmacy that needs to be updated.
        Pharmacy pharmacy = pharmacyRepository.findById(id)
                .orElseThrow(() -> new PharmacyNotFoundException(id));

        // Prevent using another pharmacy's license number.
        if (pharmacyRepository.existsByLicenseNumberAndIdNot(
                request.licenseNumber(), id)) {
            throw new PharmacyAlreadyExistsException(request.licenseNumber());
        }

        pharmacy.setName(request.name());
        pharmacy.setLicenseNumber(request.licenseNumber());
        pharmacy.setPhone(request.phone());
        pharmacy.setEmail(request.email());
        pharmacy.setStreet(request.street());
        pharmacy.setCity(request.city());
        pharmacy.setPostalCode(request.postalCode());
        pharmacy.setCountry(request.country());

        Pharmacy updatedPharmacy = pharmacyRepository.save(pharmacy);

        return toResponse(updatedPharmacy);
    }

    @Transactional
    public PharmacyResponse updatePharmacyStatus(Long id, PharmacyStatusRequest request) {

        // Find the pharmacy whose status should change
        Pharmacy pharmacy =  pharmacyRepository.findById(id)
                .orElseThrow(() -> new PharmacyNotFoundException(id));

        pharmacy.setActive(request.active());

        Pharmacy updatedPharmacy = pharmacyRepository.save(pharmacy);

        return toResponse(updatedPharmacy);
    }

}
