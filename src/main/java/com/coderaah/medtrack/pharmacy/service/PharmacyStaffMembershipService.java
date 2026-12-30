package com.coderaah.medtrack.pharmacy.service;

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
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Callers must authorize access to {@code pharmacyId} before calling this service.
 */
@Service
@Transactional(readOnly = true)
public class PharmacyStaffMembershipService {

    private final PharmacyStaffMembershipRepository membershipRepository;
    private final PharmacyRepository pharmacyRepository;
    private final UserAccountRepository userAccountRepository;

    public PharmacyStaffMembershipService(
            PharmacyStaffMembershipRepository membershipRepository,
            PharmacyRepository pharmacyRepository,
            UserAccountRepository userAccountRepository) {
        this.membershipRepository = membershipRepository;
        this.pharmacyRepository = pharmacyRepository;
        this.userAccountRepository = userAccountRepository;
    }

    @Transactional
    public StaffMembershipResponse create(Long pharmacyId, StaffMembershipCreateRequest request) {
        requireRole(request.staffRole());
        if (request.userAccountId() == null) {
            throw new InvalidStaffMembershipException("User account id is required");
        }

        Pharmacy pharmacy = lockPharmacy(pharmacyId);
        if (!pharmacy.isActive()) {
            throw new InvalidStaffMembershipException("Pharmacy is not active");
        }

        UserAccount account = userAccountRepository.findById(request.userAccountId())
                .orElseThrow(() -> new UserAccountNotFoundException(request.userAccountId()));
        if (account.getStatus() != UserAccountStatus.ACTIVE) {
            throw new InvalidStaffMembershipException("User account is not active");
        }

        if (membershipRepository.existsByPharmacyIdAndUserAccountIdAndActiveTrue(
                pharmacyId, account.getId())) {
            throw new DuplicateActiveMembershipException(account.getId());
        }

        return toResponse(membershipRepository.save(new PharmacyStaffMembership(
                account, pharmacy, request.staffRole(), LocalDateTime.now())));
    }

    /** Returns active and past memberships, newest first. */
    public List<StaffMembershipResponse> list(Long pharmacyId) {
        if (!pharmacyRepository.existsById(pharmacyId)) {
            throw new PharmacyNotFoundException(pharmacyId);
        }
        return membershipRepository.findByPharmacyIdOrderByStartedAtDesc(pharmacyId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public StaffMembershipResponse changeRole(
            Long pharmacyId, Long membershipId, PharmacyStaffRole newRole) {
        requireRole(newRole);
        PharmacyStaffMembership membership = lockActiveMembership(pharmacyId, membershipId);
        membership.setStaffRole(newRole);
        return toResponse(membership);
    }

    @Transactional
    public StaffMembershipResponse deactivate(Long pharmacyId, Long membershipId) {
        PharmacyStaffMembership membership = lockActiveMembership(pharmacyId, membershipId);
        membership.setActive(false);
        membership.setEndedAt(LocalDateTime.now());
        return toResponse(membership);
    }

    /** Staffing check for dispensing (T12). Empty means the account may not act for this pharmacy. */
    public Optional<StaffMembershipResponse> findActiveMembership(Long pharmacyId, Long userAccountId) {
        return membershipRepository
                .findByPharmacyIdAndUserAccountIdAndActiveTrueAndUserAccountStatus(
                        pharmacyId, userAccountId, UserAccountStatus.ACTIVE)
                .map(this::toResponse);
    }

    // Every write locks the pharmacy row first, so writes for one pharmacy run one at a time.
    private Pharmacy lockPharmacy(Long pharmacyId) {
        return pharmacyRepository.findByIdForUpdate(pharmacyId)
                .orElseThrow(() -> new PharmacyNotFoundException(pharmacyId));
    }

    private PharmacyStaffMembership lockActiveMembership(Long pharmacyId, Long membershipId) {
        lockPharmacy(pharmacyId);
        PharmacyStaffMembership membership = membershipRepository
                .findByIdAndPharmacyId(membershipId, pharmacyId)
                .orElseThrow(() -> new StaffMembershipNotFoundException(membershipId));
        if (!membership.isActive()) {
            throw new InvalidStaffMembershipException("Staff membership is already inactive");
        }
        return membership;
    }

    private void requireRole(PharmacyStaffRole role) {
        if (role == null) {
            throw new InvalidStaffMembershipException("Staff role is required");
        }
    }

    private StaffMembershipResponse toResponse(PharmacyStaffMembership m) {
        return new StaffMembershipResponse(
                m.getId(),
                m.getPharmacy().getId(),
                m.getUserAccount().getId(),
                m.getStaffRole(),
                m.getStartedAt(),
                m.getEndedAt(),
                m.isActive());
    }
}
