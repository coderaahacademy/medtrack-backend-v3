package com.coderaah.medtrack.prescription;

import com.coderaah.medtrack.MedTrackApplication;
import com.coderaah.medtrack.doctor.domain.DoctorProfile;
import com.coderaah.medtrack.identity.domain.Person;
import com.coderaah.medtrack.patient.domain.PatientProfile;
import com.coderaah.medtrack.prescription.domain.Prescription;
import com.coderaah.medtrack.prescription.domain.PrescriptionStatus;
import com.coderaah.medtrack.prescription.domain.PrescriptionStatusHistory;
import com.coderaah.medtrack.prescription.repository.PrescriptionRepository;
import com.coderaah.medtrack.prescription.repository.PrescriptionStatusHistoryRepository;
import com.coderaah.medtrack.prescription.service.PrescriptionService;
import com.coderaah.medtrack.visit.domain.Visit;
import com.coderaah.medtrack.visit.domain.VisitStatus;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.transaction.support.TransactionTemplate;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.doAnswer;

@Testcontainers
@SpringBootTest(classes = MedTrackApplication.class)
@ActiveProfiles("postgres-test")
class PrescriptionExpiryConcurrencyIT {

    @Container
    static final PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @DynamicPropertySource
    static void configureDatabase(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }

    @Autowired
    private PrescriptionService prescriptionService;

    @MockitoSpyBean
    private PrescriptionRepository prescriptionRepository;

    @Autowired
    private PrescriptionStatusHistoryRepository historyRepository;

    @Autowired
    private TransactionTemplate transactionTemplate;

    @PersistenceContext
    private EntityManager entityManager;

    private Long patientId;
    private Long visitId;
    private Long prescriptionId;

    @BeforeEach
    void createOverduePrescription() {
        transactionTemplate.executeWithoutResult(status -> {
            var patient = new PatientProfile(persistPerson(), "MRN-" + UUID.randomUUID());
            entityManager.persist(patient);
            var doctor = new DoctorProfile(persistPerson(), "LIC-" + UUID.randomUUID());
            entityManager.persist(doctor);
            var visit = new Visit(patient, doctor, LocalDateTime.now().minusDays(10), VisitStatus.COMPLETED);
            entityManager.persist(visit);
            var prescription = new Prescription(visit, PrescriptionStatus.ISSUED,
                    LocalDateTime.now().minusDays(10), LocalDate.now().minusDays(1), null);
            entityManager.persist(prescription);

            patientId = patient.getId();
            visitId = visit.getId();
            prescriptionId = prescription.getId();
        });
    }

    @Test
    void expiresOnceWhenReadConcurrently() throws Exception {
        holdBothReadsOfSinglePrescription();

        runTwice(() -> prescriptionService.getPrescription(prescriptionId).status());

        assertSingleExpiry();
    }

    @Test
    void expiresOnceWhenHistoryIsReadConcurrently() throws Exception {
        holdBothReadsOfSinglePrescription();

        runTwice(() -> prescriptionService.getPrescriptionHistory(prescriptionId));

        assertSingleExpiry();
    }

    @Test
    void expiresOnceWhenVisitPrescriptionsAreListedConcurrently() throws Exception {
        var barrier = new CyclicBarrier(2);
        doAnswer(invocation -> {
            List<Prescription> result = entityManager
                    .createQuery("select p from Prescription p where p.visit.id = :id", Prescription.class)
                    .setParameter("id", visitId)
                    .getResultList();
            barrier.await(10, TimeUnit.SECONDS);
            return result;
        }).when(prescriptionRepository).findAllByVisit_Id(visitId);

        runTwice(() -> prescriptionService.getVisitPrescriptions(visitId));

        assertSingleExpiry();
    }

    @Test
    void expiresOnceWhenPatientPrescriptionsAreListedConcurrently() throws Exception {
        var barrier = new CyclicBarrier(2);
        doAnswer(invocation -> {
            List<Prescription> result = entityManager
                    .createQuery("select p from Prescription p where p.visit.patient.id = :id", Prescription.class)
                    .setParameter("id", patientId)
                    .getResultList();
            barrier.await(10, TimeUnit.SECONDS);
            return result;
        }).when(prescriptionRepository).findAllByVisit_Patient_Id(patientId);

        runTwice(() -> prescriptionService.getPatientPrescriptions(patientId));

        assertSingleExpiry();
    }

    // Both transactions load the ISSUED row before either one is allowed to lock it.
    private void holdBothReadsOfSinglePrescription() {
        var barrier = new CyclicBarrier(2);
        doAnswer(invocation -> {
            var result = Optional.ofNullable(entityManager.find(Prescription.class, prescriptionId));
            barrier.await(10, TimeUnit.SECONDS);
            return result;
        }).when(prescriptionRepository).findById(prescriptionId);
    }

    private void runTwice(Callable<?> call) throws Exception {
        ExecutorService executor = Executors.newFixedThreadPool(2);
        try {
            Future<?> first = executor.submit(call);
            Future<?> second = executor.submit(call);
            first.get(20, TimeUnit.SECONDS);
            second.get(20, TimeUnit.SECONDS);
        } finally {
            executor.shutdownNow();
        }
    }

    private void assertSingleExpiry() {
        List<PrescriptionStatusHistory> history =
                historyRepository.findAllByPrescription_IdOrderByChangedAtAscIdAsc(prescriptionId);
        assertEquals(1, history.size());
        assertEquals(PrescriptionStatus.EXPIRED, history.getFirst().getNewStatus());
        assertEquals(PrescriptionStatus.EXPIRED, transactionTemplate.execute(status ->
                entityManager.find(Prescription.class, prescriptionId).getStatus()));
    }

    private Person persistPerson() {
        var person = new Person("Test", "Person", LocalDate.of(1990, 1, 1), null);
        entityManager.persist(person);
        return person;
    }
}
