package com.coderaah.medtrack.doctor;


import com.coderaah.medtrack.MedTrackApplication;
import com.coderaah.medtrack.doctor.domain.DoctorProfile;
import com.coderaah.medtrack.doctor.domain.Specialty;
import com.coderaah.medtrack.doctor.repository.DoctorProfileRepository;
import com.coderaah.medtrack.doctor.repository.DoctorSpecialtyRepository;
import com.coderaah.medtrack.doctor.repository.PatientDoctorRelationshipRepository;
import com.coderaah.medtrack.doctor.repository.SpecialtyRepository;
import com.coderaah.medtrack.identity.domain.Person;
import com.coderaah.medtrack.identity.repository.PersonRepository;
import com.coderaah.medtrack.patient.domain.PatientProfile;
import com.coderaah.medtrack.patient.repository.PatientProfileRepository;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import com.coderaah.medtrack.doctor.domain.DoctorRelationshipType;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

// STEP 1: Configure the integration test environment.

@Testcontainers
@SpringBootTest(classes = MedTrackApplication.class)
@ActiveProfiles("postgres-test")
@AutoConfigureMockMvc
public class DoctorConcurrencyIT {
     //-------------------------------------------------------------------------------------
    // step 2: Create a temporary PostgreSQL database for testing.

    @Container
    static final PostgreSQLContainer<?> postgres =
            new PostgreSQLContainer<>("postgres:16-alpine");
    //-----------------------------------------------------------------------------------
    // step3 : connect SpringBoot to the temporary database
    @DynamicPropertySource
    static void configureDatabase(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);;
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }
    //------------------------------------------------------------------------------------
    // step 4: inject the real repositories into the test class.
    // repository used to create test persons
    @Autowired
    private PersonRepository personRepository;

    // repository used to create test patients
    @Autowired
    private PatientProfileRepository patientProfileRepository;

    // repository used to create test doctors
    @Autowired
    private DoctorProfileRepository doctorProfileRepository;

    // repository used to create test doctor specialties
    @Autowired
    private SpecialtyRepository specialtyRepository;

    // repository used to verify saved doctor-specialty assignment
    @Autowired
    private DoctorSpecialtyRepository doctorSpecialtyRepository;


    // repository used to verify saved patient-doctor relationship
    @Autowired
    private PatientDoctorRelationshipRepository relationshipRepository;

    // used to send HTTP requests and verify response status codes
    @Autowired
    private MockMvc mockMvc;

    //------------------------------------------------------------------------------------
    // step 5: prepare the test data

    private Long patientId;
    private Long firstDoctorId;
    private Long secondDoctorId;
    private Long firstSpecialtyId;
    private Long secondSpecialtyId;

    @BeforeEach
    void setup(){
        // generate a unique identifier for each test
        String uniqueId = UUID.randomUUID().toString();

        // create and save a person for the test patient
        Person patientPerson  = personRepository.save(
                new Person(
                        "Tom",
                        "Patient1",
                        LocalDate.of(1990, 1,1),
                        "1234567890"
                )
        );

        //  create and save the test patient
        PatientProfile patient = patientProfileRepository.save(
                new PatientProfile(
                        patientPerson,
                        "MRN-"+ uniqueId
                )
        );

        // create and save a person for the first doctor
        Person firstDoctorPerson = personRepository.save(
                new Person(
                        "Jane",
                        "Doctor1",
                        LocalDate.of(1994, 3,1),
                        "1234567890"
                )
        );

        // Create and save the first test doctor.
        DoctorProfile firstDoctor = doctorProfileRepository.save(
                new DoctorProfile(
                        firstDoctorPerson,
                        "LICENSE-1-" + uniqueId
                )
        );

        // Create and save a person for the second doctor.
        Person secondDoctorPerson = personRepository.save(
                new Person(
                        "Second",
                        "Doctor",
                        LocalDate.of(1985, 1, 1),
                        "3333333333"
                )
        );


        // Create and save the first test doctor.
        DoctorProfile secondDoctor = doctorProfileRepository.save(
                new DoctorProfile(
                        secondDoctorPerson,
                        "LICENSE-2-" + uniqueId
                )
        );

        // create and save the first test specialty
        Specialty firstSpecialty = specialtyRepository.save(
                new Specialty(
                        "CARD-" + uniqueId,
                        "Cardiology-" + uniqueId
                )
        );

        // Create and save the second test specialty.
        Specialty secondSpecialty = specialtyRepository.save(
                new Specialty(
                        "NEURO-" + uniqueId,
                        "Neurology-" + uniqueId
                )
        );


        // store the generated IDs for use in concurrency tests
        patientId = patient.getId();
        firstDoctorId = firstDoctor.getId();
        secondDoctorId = secondDoctor.getId();
        firstSpecialtyId = firstSpecialty.getId();
        secondSpecialtyId = secondSpecialty.getId();

    }

    // ------------------------------------------------------------------
    // STEP 6: Test concurrent family doctor assignments.

    @Test
    void shouldPreventConcurrentFamilyDoctorAssignments()
            throws Exception {

        // Create two threads to execute two requests concurrently.
        ExecutorService executor = Executors.newFixedThreadPool(2);

        // Coordinate the starting time of both requests.
        CountDownLatch readyLatch = new CountDownLatch(2);
        CountDownLatch startLatch = new CountDownLatch(1);

        try {

            // Send the first family doctor assignment request.
            Future<Integer> firstRequest = executor.submit(() -> {

                readyLatch.countDown();

                if (!startLatch.await(10, TimeUnit.SECONDS)) {
                    throw new IllegalStateException("Start timeout");
                }

                return mockMvc.perform(
                        post("/api/patients/{patientId}/doctors", patientId)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                    {
                                        "doctorId": %d,
                                        "relationshipType": "FAMILY_DOCTOR"
                                    }
                                    """.formatted(firstDoctorId))
                ).andReturn().getResponse().getStatus();
            });


            // Send the second family doctor assignment request.
            Future<Integer> secondRequest = executor.submit(() -> {

                readyLatch.countDown();

                if (!startLatch.await(10, TimeUnit.SECONDS)) {
                    throw new IllegalStateException("Start timeout");
                }

                return mockMvc.perform(
                        post("/api/patients/{patientId}/doctors", patientId)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                    {
                                        "doctorId": %d,
                                        "relationshipType": "FAMILY_DOCTOR"
                                    }
                                    """.formatted(secondDoctorId))
                ).andReturn().getResponse().getStatus();
            });


            // Wait until both threads are ready.
            if (!readyLatch.await(10, TimeUnit.SECONDS)) {
                throw new IllegalStateException("Threads are not ready");
            }

            // Allow both requests to start.
            startLatch.countDown();


            // Retrieve the HTTP status of each request.
            int firstStatus = firstRequest.get(20, TimeUnit.SECONDS);
            int secondStatus = secondRequest.get(20, TimeUnit.SECONDS);


            // ============== NEW: START ==============

            // Verify that exactly one request succeeds.
            int successfulRequests =
                    (firstStatus == 200 ? 1 : 0)
                            + (secondStatus == 200 ? 1 : 0);

            assertEquals(1, successfulRequests);


            // Verify that exactly one request returns a conflict.
            int conflictingRequests =
                    (firstStatus == 409 ? 1 : 0)
                            + (secondStatus == 409 ? 1 : 0);

            assertEquals(1, conflictingRequests);


            // Verify that only one active family doctor
            // relationship exists in the actual database.
            long activeFamilyDoctors = relationshipRepository
                    .findByPatientId(patientId)
                    .stream()
                    .filter(relationship -> relationship.isActive())
                    .filter(relationship ->
                            relationship.getRelationshipType()
                                    == DoctorRelationshipType.FAMILY_DOCTOR)
                    .count();

            assertEquals(1L, activeFamilyDoctors);

            // ============== NEW: END ==============

        } finally {

            // Release the executor resources.
            executor.shutdownNow();
        }
    }




}
