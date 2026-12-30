package com.coderaah.medtrack.pharmacy;

import com.coderaah.medtrack.MedTrackApplication;
import com.coderaah.medtrack.identity.domain.Person;
import com.coderaah.medtrack.identity.domain.UserAccount;
import com.coderaah.medtrack.identity.domain.UserAccountStatus;
import com.coderaah.medtrack.identity.repository.PersonRepository;
import com.coderaah.medtrack.identity.repository.UserAccountRepository;
import com.coderaah.medtrack.pharmacy.domain.Pharmacy;
import com.coderaah.medtrack.pharmacy.domain.PharmacyStaffRole;
import com.coderaah.medtrack.pharmacy.dto.StaffMembershipCreateRequest;
import com.coderaah.medtrack.pharmacy.dto.StaffMembershipResponse;
import com.coderaah.medtrack.pharmacy.exception.*;
import com.coderaah.medtrack.pharmacy.repository.PharmacyRepository;
import com.coderaah.medtrack.pharmacy.repository.PharmacyStaffMembershipRepository;
import com.coderaah.medtrack.pharmacy.service.PharmacyStaffMembershipService;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.exc.InvalidFormatException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@Testcontainers
@SpringBootTest(classes = MedTrackApplication.class)
@ActiveProfiles("postgres-test")
class PharmacyStaffMembershipIT {

    @Container
    static final PostgreSQLContainer<?> postgres =
            new PostgreSQLContainer<>("postgres:16-alpine");

    @DynamicPropertySource
    static void configureDatabase(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }

    @Autowired PharmacyStaffMembershipService service;
    @Autowired PharmacyStaffMembershipRepository memberships;
    @Autowired PharmacyRepository pharmacies;
    @Autowired UserAccountRepository accounts;
    @Autowired PersonRepository persons;

    Long pharmacyA;
    Long pharmacyB;
    Long accountId;

    @BeforeEach
    void setUp() {
        pharmacyA = pharmacies.save(new Pharmacy("Test Pharmacy A", "TEST-A")).getId();
        pharmacyB = pharmacies.save(new Pharmacy("Test Pharmacy B", "TEST-B")).getId();
        accountId = newAccount("staff@example.test", UserAccountStatus.ACTIVE);
    }

    @AfterEach
    void cleanUp() {
        memberships.deleteAll();
        accounts.deleteAll();
        persons.deleteAll();
        pharmacies.deleteAll();
    }

    @Test
    void createsActiveMembership() {
        StaffMembershipResponse created = create(pharmacyA, PharmacyStaffRole.PHARMACIST);

        assertThat(created.active()).isTrue();
        assertThat(created.endedAt()).isNull();
        assertThat(service.list(pharmacyA)).extracting(StaffMembershipResponse::id)
                .containsExactly(created.id());
    }

    @Test
    void rejectsMissingReferences() {
        assertThatThrownBy(() -> create(-1L, PharmacyStaffRole.STAFF))
                .isInstanceOf(PharmacyNotFoundException.class);
        assertThatThrownBy(() -> service.create(pharmacyA,
                new StaffMembershipCreateRequest(-1L, PharmacyStaffRole.STAFF)))
                .isInstanceOf(UserAccountNotFoundException.class);
    }

    @Test
    void rejectsInvalidRoles() {
        assertThatThrownBy(() -> create(pharmacyA, null))
                .isInstanceOf(InvalidStaffMembershipException.class);
        // ADMIN is a global account role, not a pharmacy staff role.
        assertThatThrownBy(() -> new ObjectMapper().readValue(
                "{\"userAccountId\":1,\"staffRole\":\"ADMIN\"}", StaffMembershipCreateRequest.class))
                .isInstanceOf(InvalidFormatException.class);
    }

    @Test
    void rejectsInactiveAccount() {
        Long disabled = newAccount("disabled@example.test", UserAccountStatus.DISABLED);
        assertThatThrownBy(() -> service.create(pharmacyA,
                new StaffMembershipCreateRequest(disabled, PharmacyStaffRole.STAFF)))
                .isInstanceOf(InvalidStaffMembershipException.class);
    }

    @Test
    void rejectsDuplicateInSamePharmacyButAllowsAnotherPharmacy() {
        create(pharmacyA, PharmacyStaffRole.STAFF);

        assertThatThrownBy(() -> create(pharmacyA, PharmacyStaffRole.MANAGER))
                .isInstanceOf(DuplicateActiveMembershipException.class);
        assertThat(create(pharmacyB, PharmacyStaffRole.MANAGER).active()).isTrue();
    }

    @Test
    void cannotReadOrChangeAnotherPharmacysMembership() {
        Long id = create(pharmacyA, PharmacyStaffRole.STAFF).id();

        assertThat(service.list(pharmacyB)).isEmpty();
        assertThatThrownBy(() -> service.changeRole(pharmacyB, id, PharmacyStaffRole.MANAGER))
                .isInstanceOf(StaffMembershipNotFoundException.class);
        assertThatThrownBy(() -> service.deactivate(pharmacyB, id))
                .isInstanceOf(StaffMembershipNotFoundException.class);
        assertThat(service.list(pharmacyA).getFirst().staffRole()).isEqualTo(PharmacyStaffRole.STAFF);
    }

    @Test
    void changesRole() {
        Long id = create(pharmacyA, PharmacyStaffRole.STAFF).id();
        service.changeRole(pharmacyA, id, PharmacyStaffRole.MANAGER);
        assertThat(service.list(pharmacyA).getFirst().staffRole()).isEqualTo(PharmacyStaffRole.MANAGER);
    }

    @Test
    void deactivationKeepsHistoryAndRemovesEligibility() {
        Long oldId = create(pharmacyA, PharmacyStaffRole.STAFF).id();
        assertThat(service.findActiveMembership(pharmacyA, accountId)).isPresent();
        assertThat(service.findActiveMembership(pharmacyB, accountId)).isEmpty();

        service.deactivate(pharmacyA, oldId);

        assertThat(service.findActiveMembership(pharmacyA, accountId)).isEmpty();
        StaffMembershipResponse old = service.list(pharmacyA).getFirst();
        assertThat(old.active()).isFalse();
        assertThat(old.endedAt()).isNotNull();
        assertThatThrownBy(() -> service.changeRole(pharmacyA, oldId, PharmacyStaffRole.MANAGER))
                .isInstanceOf(InvalidStaffMembershipException.class);

        // Rehiring adds a new row; the old one stays.
        create(pharmacyA, PharmacyStaffRole.PHARMACIST);
        assertThat(service.list(pharmacyA)).hasSize(2);
    }

    @Test
    void concurrentCreatesProduceOnlyOneActiveMembership() throws Exception {
        int threads = 8;
        CountDownLatch start = new CountDownLatch(1);
        List<Future<Boolean>> results = new ArrayList<>();

        try (ExecutorService pool = Executors.newFixedThreadPool(threads)) {
            for (int i = 0; i < threads; i++) {
                results.add(pool.submit(() -> {
                    start.await();
                    try {
                        create(pharmacyA, PharmacyStaffRole.STAFF);
                        return true;
                    } catch (DuplicateActiveMembershipException e) {
                        return false;
                    }
                }));
            }
            start.countDown();

            int created = 0;
            for (Future<Boolean> result : results) {
                if (result.get(10, TimeUnit.SECONDS)) created++;
            }
            assertThat(created).isEqualTo(1);
        }
        assertThat(service.list(pharmacyA)).hasSize(1);
    }

    private StaffMembershipResponse create(Long pharmacyId, PharmacyStaffRole role) {
        return service.create(pharmacyId, new StaffMembershipCreateRequest(accountId, role));
    }

    private Long newAccount(String email, UserAccountStatus status) {
        Person person = persons.save(new Person("Test", "Staff", null, null));
        return accounts.save(new UserAccount(person, email, "not-a-real-hash", status)).getId();
    }
}
