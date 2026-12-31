package com.coderaah.medtrack.patient;

import com.coderaah.medtrack.identity.domain.Person;
import com.coderaah.medtrack.identity.repository.PersonRepository;
import com.coderaah.medtrack.patient.domain.AllergySeverity;
import com.coderaah.medtrack.patient.domain.AllergyStatus;
import com.coderaah.medtrack.patient.domain.PatientConditionStatus;
import com.coderaah.medtrack.patient.domain.PatientProfile;
import com.coderaah.medtrack.patient.dto.*;
import com.coderaah.medtrack.patient.exception.AllergyNotFoundException;
import com.coderaah.medtrack.patient.exception.ConditionNotFoundException;
import com.coderaah.medtrack.patient.repository.PatientAllergyRepository;
import com.coderaah.medtrack.patient.repository.PatientConditionRepository;
import com.coderaah.medtrack.patient.repository.PatientProfileRepository;
import com.coderaah.medtrack.patient.service.AllergyService;
import com.coderaah.medtrack.patient.service.ConditionService;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
@Testcontainers
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("postgres-test")
@Import({AllergyService.class, ConditionService.class})
class PatientPersistenceIT {

    @Container
    static final PostgreSQLContainer<?> postgres =
            new PostgreSQLContainer<>("postgres:16-alpine");

    @DynamicPropertySource
    static void configureDatabase(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }

    @Autowired
    PersonRepository personRepository;

    @Autowired
    PatientProfileRepository patientRepository;

    @Autowired
    PatientAllergyRepository allergyRepository;

    @Autowired
    PatientConditionRepository conditionRepository;

    @Autowired
    AllergyService allergyService;

    @Autowired
    ConditionService conditionService;

    @PersistenceContext
    EntityManager entityManager;

    private Long patientId;
    private Long otherPatientId;

    @BeforeEach
    void setUp() {
        patientId = createPatient("MRN-ONE", "Anna").getId();
        otherPatientId = createPatient("MRN-TWO", "Alien").getId();
    }

    private PatientProfile createPatient(String mrn, String firstName) {
        Person person = personRepository.save(
                new Person(firstName, "Test", LocalDate.of(2000, 1, 1), "123"));
        return patientRepository.save(new PatientProfile(person, mrn));
    }

    private ConditionResponse createActiveCondition(String name) {
        return conditionService.createCondition(patientId,
                new ConditionRequest(name, "C1", LocalDate.of(2025, 5, 20),
                        PatientConditionStatus.ACTIVE, "Notes"));
    }

    // Status change is really saved in the database (allergy)
    @Test
    void allergyStatusChange_isPersisted() {
        AllergyResponse created = allergyService.createAllergy(patientId,
                new AllergyRequest("Kiwi", "Itchy mouth", AllergySeverity.MILD, AllergyStatus.ACTIVE));

        allergyService.changeStatus(patientId, created.id(),
                new AllergyStatusRequest(AllergyStatus.RESOLVED));

        entityManager.flush();
        entityManager.clear();

        List<AllergyResponse> all = allergyService.getAllergies(patientId, null);
        List<AllergyResponse> active = allergyService.getAllergies(patientId, AllergyStatus.ACTIVE);

        assertEquals(1, all.size());
        assertEquals(AllergyStatus.RESOLVED, all.get(0).status());
        assertTrue(active.isEmpty());
    }

    // Status change is really saved in the database (condition)
    @Test
    void conditionStatusChange_isPersisted() {
        ConditionResponse first = createActiveCondition("Cold");
        ConditionResponse second = createActiveCondition("High fever");
        createActiveCondition("Back pain");

        conditionService.changeStatus(patientId, first.id(),
                new ConditionStatusRequest(PatientConditionStatus.RESOLVED));
        conditionService.changeStatus(patientId, second.id(),
                new ConditionStatusRequest(PatientConditionStatus.IN_REMISSION));

        entityManager.flush();
        entityManager.clear();

        assertEquals(3, conditionService.getConditions(patientId, null).size());

        List<ConditionResponse> active =
                conditionService.getConditions(patientId, PatientConditionStatus.ACTIVE);
        assertEquals(1, active.size());
        assertEquals("Back pain", active.get(0).conditionName());

        assertEquals("Cold",
                conditionService.getConditions(patientId, PatientConditionStatus.RESOLVED)
                        .get(0).conditionName());
        assertEquals("High fever",
                conditionService.getConditions(patientId, PatientConditionStatus.IN_REMISSION)
                        .get(0).conditionName());
    }

    // Wrong patient -> not found, allergy stays unchanged
    @Test
    void allergyWithWrongPatient_isNotFoundAndUnchanged() {
        AllergyResponse created = allergyService.createAllergy(patientId,
                new AllergyRequest("Kiwi", "Itchy mouth", AllergySeverity.MILD, AllergyStatus.ACTIVE));

        assertThrows(AllergyNotFoundException.class, () ->
                allergyService.updateAllergy(otherPatientId, created.id(),
                        new AllergyUpdateRequest("Peanut", "Rash", AllergySeverity.SEVERE)));
        assertThrows(AllergyNotFoundException.class, () ->
                allergyService.changeStatus(otherPatientId, created.id(),
                        new AllergyStatusRequest(AllergyStatus.RESOLVED)));

        entityManager.flush();
        entityManager.clear();

        AllergyResponse unchanged = allergyService.getAllergies(patientId, null).get(0);
        assertEquals("Kiwi", unchanged.allergen());
        assertEquals("Itchy mouth", unchanged.reaction());
        assertEquals(AllergySeverity.MILD, unchanged.severity());
        assertEquals(AllergyStatus.ACTIVE, unchanged.status());
    }

    // Wrong patient -> not found, condition stays unchanged
    @Test
    void conditionWithWrongPatient_isNotFoundAndUnchanged() {
        ConditionResponse created = createActiveCondition("Cold");

        assertThrows(ConditionNotFoundException.class, () ->
                conditionService.updateCondition(otherPatientId, created.id(),
                        new ConditionUpdateRequest("Flu", "C2", LocalDate.of(2024, 1, 1), "Changed")));
        assertThrows(ConditionNotFoundException.class, () ->
                conditionService.changeStatus(otherPatientId, created.id(),
                        new ConditionStatusRequest(PatientConditionStatus.RESOLVED)));

        entityManager.flush();
        entityManager.clear();

        ConditionResponse unchanged = conditionService.getConditions(patientId, null).get(0);
        assertEquals("Cold", unchanged.conditionName());
        assertEquals("C1", unchanged.conditionCode());
        assertEquals(PatientConditionStatus.ACTIVE, unchanged.status());
        assertEquals("Notes", unchanged.notes());
    }
}
