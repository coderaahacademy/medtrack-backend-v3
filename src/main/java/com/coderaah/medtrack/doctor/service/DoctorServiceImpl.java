package com.coderaah.medtrack.doctor.service;
import com.coderaah.medtrack.doctor.domain.DoctorProfile;
import com.coderaah.medtrack.doctor.dto.*;
import com.coderaah.medtrack.doctor.exception.*;
import com.coderaah.medtrack.doctor.repository.DoctorProfileRepository;
import com.coderaah.medtrack.identity.domain.Person;
import com.coderaah.medtrack.identity.repository.PersonRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;


@Service
@Transactional(readOnly = true)
public class DoctorServiceImpl implements DoctorService {

    private final DoctorProfileRepository doctorRepository;
    private final PersonRepository personRepository;

    public DoctorServiceImpl(
            DoctorProfileRepository doctorRepository,
            PersonRepository personRepository
    ) {
        this.doctorRepository = doctorRepository;
        this.personRepository = personRepository;
    }


    // -----------------------------------------
    // CREATE DOCTOR
    // -----------------------------------------

    @Override
    @Transactional
    public DoctorResponse createDoctor(DoctorCreateRequest request) {
        String licenseNumber = normalizeLicenseNumber(
                request.licenseNumber()
        );

        validateUniqueLicenseNumber(licenseNumber);

        Person person = resolvePerson(request);

        if (doctorRepository.existsByPersonId(person.getId())) {
            throw new DoctorAlreadyExistsException(person.getId());
        }

        DoctorProfile doctor = new DoctorProfile(
                person,
                licenseNumber,
                normalizeOptionalValue(request.professionalPhone()),
                normalizeOptionalValue(request.timeZone()),
                true
        );

        DoctorProfile savedDoctor = doctorRepository.save(doctor);

        return toResponse(savedDoctor);
    }


    // -----------------------------------------
    // GET DOCTOR BY ID
    // -----------------------------------------

    @Override
    public DoctorResponse getDoctorById(Long id) {
        DoctorProfile doctor = findDoctorById(id);

        return toResponse(doctor);
    }


    // -----------------------------------------
    // GET ALL DOCTORS
    // -----------------------------------------

    @Override
    public List<DoctorResponse> getAllDoctors() {
        return doctorRepository.findAll()
                .stream()
                .map(this::toResponse)
                .toList();
    }


    // -----------------------------------------
    // UPDATE DOCTOR
    // -----------------------------------------

    @Override
    @Transactional
    public DoctorResponse updateDoctor(Long id, DoctorUpdateRequest request) {

        DoctorProfile doctor = findDoctorById(id);

        String licenseNumber = normalizeLicenseNumber(
                request.licenseNumber()
        );

        validateUniqueLicenseNumberForUpdate(
                licenseNumber,
                id
        );

        doctor.setLicenseNumber(licenseNumber);

        doctor.setProfessionalPhone(
                normalizeOptionalValue(request.professionalPhone())
        );

        doctor.setTimeZone(
                normalizeOptionalValue(request.timeZone())
        );

        DoctorProfile updatedDoctor = doctorRepository.save(doctor);

        return toResponse(updatedDoctor);
    }


    // -----------------------------------------
    // ACTIVATE / DEACTIVATE DOCTOR
    // -----------------------------------------

    @Override
    @Transactional
    public DoctorResponse updateDoctorStatus(Long id, DoctorStatusRequest request) {

        DoctorProfile doctor = findDoctorById(id);

        doctor.setActive(request.active());

        DoctorProfile updatedDoctor = doctorRepository.save(doctor);

        return toResponse(updatedDoctor);
    }


    // -----------------------------------------
    // PRIVATE HELPER METHODS
    // -----------------------------------------
    private Person resolvePerson(DoctorCreateRequest request) {

        boolean hasPersonId = request.personId() != null;
        boolean hasPersonData = request.person() != null;

        if (hasPersonId == hasPersonData) {
            throw new InvalidDoctorRequestException(
                    "Provide either personId or person data, not both."
            );
        }

        if (hasPersonId) {
            return personRepository.findById(request.personId())
                    .orElseThrow(
                            () -> new PersonNotFoundException(
                                    request.personId()
                            )
                    );
        }

        PersonRequest personRequest = request.person();

        Person newPerson = new Person(
                personRequest.firstName().trim(),
                personRequest.lastName().trim(),
                personRequest.birthDate(),
                normalizeOptionalValue(personRequest.phone())
        );

        return personRepository.save(newPerson);
    }

    private DoctorProfile findDoctorById(Long id) {

        return doctorRepository.findById(id)
                .orElseThrow(() -> new DoctorNotFoundException(id));
    }

    private void validateUniqueLicenseNumber(String licenseNumber) {

        if (doctorRepository.existsByLicenseNumber(licenseNumber)) {
            throw new DuplicateLicenseNumberException(licenseNumber);
        }
    }

    private void validateUniqueLicenseNumberForUpdate(
            String licenseNumber,
            Long doctorId
    ) {

        if (doctorRepository.existsByLicenseNumberAndIdNot(
                licenseNumber,
                doctorId
        )) {
            throw new DuplicateLicenseNumberException(licenseNumber);
        }
    }

    private String normalizeLicenseNumber(String licenseNumber) {

        if (licenseNumber == null || licenseNumber.isBlank()) {
            throw new InvalidDoctorRequestException(
                    "License number is required."
            );
        }

        return licenseNumber.trim();
    }

    private String normalizeOptionalValue(String value) {

        if (value == null || value.isBlank()) {
            return null;
        }

        return value.trim();
    }

    private DoctorResponse toResponse(DoctorProfile doctor) {

        Person person = doctor.getPerson();

        return new DoctorResponse(
                doctor.getId(),
                person.getId(),
                person.getFirstName(),
                person.getLastName(),
                person.getBirthDate(),
                person.getPhone(),
                doctor.getLicenseNumber(),
                doctor.getProfessionalPhone(),
                doctor.getTimeZone(),
                doctor.isActive()
        );
    }

}
