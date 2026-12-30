package com.coderaah.medtrack.pharmacy;

import com.coderaah.medtrack.identity.domain.UserAccount;
import com.coderaah.medtrack.identity.domain.UserAccountStatus;
import com.coderaah.medtrack.identity.repository.UserAccountRepository;
import com.coderaah.medtrack.pharmacy.domain.Pharmacy;
import com.coderaah.medtrack.pharmacy.domain.PharmacyStaffMembership;
import com.coderaah.medtrack.pharmacy.domain.PharmacyStaffRole;
import com.coderaah.medtrack.pharmacy.dto.StaffMembershipCreateRequest;
import com.coderaah.medtrack.pharmacy.dto.StaffMembershipResponse;
import com.coderaah.medtrack.pharmacy.exception.*;
import com.coderaah.medtrack.pharmacy.repository.PharmacyRepository;
import com.coderaah.medtrack.pharmacy.repository.PharmacyStaffMembershipRepository;
import com.coderaah.medtrack.pharmacy.service.PharmacyStaffMembershipService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PharmacyStaffMembershipServiceTest {

    @Mock private PharmacyStaffMembershipRepository membershipRepository;
    @Mock private PharmacyRepository pharmacyRepository;
    @Mock private UserAccountRepository userAccountRepository;
    @InjectMocks private PharmacyStaffMembershipService service;

    private Pharmacy pharmacy;
    private UserAccount account;

    @BeforeEach
    void setUp() {
        pharmacy = new Pharmacy("Test Pharmacy", "TEST-1");
        pharmacy.setId(1L);
        account = new UserAccount(null, "staff@example.test", "not-a-real-hash", UserAccountStatus.ACTIVE);
        account.setId(5L);
    }

    @Test
    void shouldCreateMembership() {
        when(pharmacyRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(pharmacy));
        when(userAccountRepository.findById(5L)).thenReturn(Optional.of(account));
        when(membershipRepository.save(any())).thenAnswer(call -> call.getArgument(0));

        StaffMembershipResponse response = create(PharmacyStaffRole.PHARMACIST);

        assertEquals(1L, response.pharmacyId());
        assertEquals(5L, response.userAccountId());
        assertEquals(PharmacyStaffRole.PHARMACIST, response.staffRole());
        assertTrue(response.active());
    }

    @Test
    void shouldRejectMissingRole() {
        assertThrows(InvalidStaffMembershipException.class, () -> create(null));
        verifyNoInteractions(membershipRepository);
    }

    @Test
    void shouldRejectUnknownPharmacy() {
        when(pharmacyRepository.findByIdForUpdate(1L)).thenReturn(Optional.empty());
        assertThrows(PharmacyNotFoundException.class, () -> create(PharmacyStaffRole.STAFF));
    }

    @Test
    void shouldRejectInactivePharmacy() {
        pharmacy.setActive(false);
        when(pharmacyRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(pharmacy));
        assertThrows(InvalidStaffMembershipException.class, () -> create(PharmacyStaffRole.STAFF));
    }

    @Test
    void shouldRejectUnknownAccount() {
        when(pharmacyRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(pharmacy));
        when(userAccountRepository.findById(5L)).thenReturn(Optional.empty());
        assertThrows(UserAccountNotFoundException.class, () -> create(PharmacyStaffRole.STAFF));
    }

    @Test
    void shouldRejectDuplicateActiveMembership() {
        when(pharmacyRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(pharmacy));
        when(userAccountRepository.findById(5L)).thenReturn(Optional.of(account));
        when(membershipRepository.existsByPharmacyIdAndUserAccountIdAndActiveTrue(1L, 5L)).thenReturn(true);

        assertThrows(DuplicateActiveMembershipException.class, () -> create(PharmacyStaffRole.STAFF));
        verify(membershipRepository, never()).save(any());
    }

    @Test
    void shouldNotFindMembershipOfAnotherPharmacy() {
        when(pharmacyRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(pharmacy));
        when(membershipRepository.findByIdAndPharmacyId(9L, 1L)).thenReturn(Optional.empty());

        assertThrows(StaffMembershipNotFoundException.class, () -> service.deactivate(1L, 9L));
    }

    @Test
    void shouldDeactivateWithoutDeleting() {
        PharmacyStaffMembership membership = new PharmacyStaffMembership(
                account, pharmacy, PharmacyStaffRole.STAFF, LocalDateTime.now());
        when(pharmacyRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(pharmacy));
        when(membershipRepository.findByIdAndPharmacyId(9L, 1L)).thenReturn(Optional.of(membership));

        StaffMembershipResponse response = service.deactivate(1L, 9L);

        assertFalse(response.active());
        assertNotNull(response.endedAt());
        verify(membershipRepository, never()).delete(any());
    }

    private StaffMembershipResponse create(PharmacyStaffRole role) {
        return service.create(1L, new StaffMembershipCreateRequest(5L, role));
    }
}
