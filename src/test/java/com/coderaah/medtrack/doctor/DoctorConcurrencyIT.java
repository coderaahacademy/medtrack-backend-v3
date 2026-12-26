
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

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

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
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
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

    // Used to inspect PostgreSQL lock waits.
    @Autowired
    private JdbcTemplate jdbcTemplate;

    // Used to control the temporary locking transaction.
    @Autowired
    private PlatformTransactionManager transactionManager;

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
        Person patientPerson = personRepository.save(
                new Person(
                        "Tom",
                        "Patient1",
                        LocalDate.of(1990, 1, 1),
                        "1234567890"
                )
        );

        // create and save the test patient
        PatientProfile patient = patientProfileRepository.save(
                new PatientProfile(
                        patientPerson,
                        "MRN-" + uniqueId
                )
        );

        // create and save a person for the first doctor
        Person firstDoctorPerson = personRepository.save(
                new Person(
                        "Jane",
                        "Doctor1",
                        LocalDate.of(1994, 3, 1),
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

        // Create and save the second test doctor.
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
            // Ensure both requests wait for the patient row lock.
            startRequestsWithDatabaseLock(
                    () -> patientProfileRepository
                            .findByIdForUpdate(patientId)
                            .orElseThrow(),
                    startLatch,
                    "patient_profiles"
            );

            // Retrieve the HTTP status of each request.
            int firstStatus = firstRequest.get(20, TimeUnit.SECONDS);
            int secondStatus = secondRequest.get(20, TimeUnit.SECONDS);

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

        } finally {

            // Release the executor resources.
            executor.shutdownNow();
        }
    }

    // ============================================================
    // STEP 7: Test concurrent primary specialty assignments.
    // ============================================================

    @Test
    void shouldPreventConcurrentPrimarySpecialtyAssignments()
            throws Exception {

        // Create two threads to execute two requests concurrently.
        ExecutorService executor = Executors.newFixedThreadPool(2);

        // Coordinate the starting time of both requests.
        CountDownLatch readyLatch = new CountDownLatch(2);
        CountDownLatch startLatch = new CountDownLatch(1);

        try {

            // Send the first primary specialty assignment request.
            Future<Integer> firstRequest = executor.submit(() -> {

                readyLatch.countDown();

                if (!startLatch.await(10, TimeUnit.SECONDS)) {
                    throw new IllegalStateException("Start timeout");
                }

                return mockMvc.perform(
                        post("/api/doctors/{doctorId}/specialties", firstDoctorId)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                    {
                                        "specialtyId": %d,
                                        "primarySpecialty": true
                                    }
                                    """.formatted(firstSpecialtyId))
                ).andReturn().getResponse().getStatus();
            });

            // Send the second primary specialty assignment request.
            Future<Integer> secondRequest = executor.submit(() -> {

                readyLatch.countDown();

                if (!startLatch.await(10, TimeUnit.SECONDS)) {
                    throw new IllegalStateException("Start timeout");
                }

                return mockMvc.perform(
                        post("/api/doctors/{doctorId}/specialties", firstDoctorId)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                    {
                                        "specialtyId": %d,
                                        "primarySpecialty": true
                                    }
                                    """.formatted(secondSpecialtyId))
                ).andReturn().getResponse().getStatus();
            });

            // Wait until both threads are ready.
            if (!readyLatch.await(10, TimeUnit.SECONDS)) {
                throw new IllegalStateException("Threads are not ready");
            }

            // Allow both requests to start.
            // Ensure both requests wait for the doctor row lock.
            startRequestsWithDatabaseLock(
                    () -> doctorProfileRepository
                            .findByIdForUpdate(firstDoctorId)
                            .orElseThrow(),
                    startLatch,
                    "doctor_profiles"
            );

            // Retrieve the HTTP status of each request.
            int firstStatus = firstRequest.get(20, TimeUnit.SECONDS);
            int secondStatus = secondRequest.get(20, TimeUnit.SECONDS);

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

            // Verify that only one primary specialty
            // exists for the doctor in the actual database.
            long primarySpecialties = doctorSpecialtyRepository
                    .findByDoctorId(firstDoctorId)
                    .stream()
                    .filter(specialty -> specialty.isPrimarySpecialty())
                    .count();

            assertEquals(1L, primarySpecialties);

        } finally {

            // Release the executor resources.
            executor.shutdownNow();
        }
    }

    // ============================================================
    // STEP 8: Ensure both requests are waiting for a database lock.
    // ============================================================

    private void startRequestsWithDatabaseLock(
            Runnable lockParentRow,
            CountDownLatch startLatch,
            String tableName) {

        TransactionTemplate transactionTemplate =
                new TransactionTemplate(transactionManager);

        transactionTemplate.executeWithoutResult(status -> {

            // Lock the parent row in a separate transaction.
            lockParentRow.run();

            // Allow both requests to start.
            startLatch.countDown();

            // Wait until both requests are blocked in PostgreSQL.
            long deadline = System.nanoTime()
                    + TimeUnit.SECONDS.toNanos(10);

            while (System.nanoTime() < deadline) {

                // Refresh PostgreSQL activity information.
                jdbcTemplate.execute(
                        "SELECT pg_stat_clear_snapshot()");

                // Verify that both requests are waiting
                // on the parent-row locking query.
                Integer waitingRequests = jdbcTemplate.queryForObject(
                        """
                        SELECT COUNT(*)
                        FROM pg_stat_activity
                        WHERE datname = current_database()
                          AND pid <> pg_backend_pid()
                          AND wait_event_type = 'Lock'
                          AND cardinality(pg_blocking_pids(pid)) > 0
                          AND LOWER(query) LIKE ?
                          AND (
                              LOWER(query) LIKE '%for update%'
                              OR LOWER(query) LIKE '%for no key update%'
                          )
                        """,
                        Integer.class,
                        "%" + tableName + "%"
                );

                if (waitingRequests != null
                        && waitingRequests >= 2) {
                    return;
                }

                try {
                    Thread.sleep(50);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();

                    throw new IllegalStateException(
                            "Interrupted while waiting for database locks",
                            e
                    );
                }
            }

            throw new AssertionError(
                    "Both requests did not wait for the database lock"
            );
        });

        // The transaction commits and releases the parent row lock.
    }
}
