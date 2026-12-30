package com.coderaah.medtrack.pharmacy.repository;

import com.coderaah.medtrack.identity.domain.UserAccountStatus;
import com.coderaah.medtrack.pharmacy.domain.PharmacyStaffMembership;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PharmacyStaffMembershipRepository
        extends JpaRepository<PharmacyStaffMembership, Long> {

    List<PharmacyStaffMembership> findByPharmacyIdOrderByStartedAtDesc(Long pharmacyId);

    Optional<PharmacyStaffMembership> findByIdAndPharmacyId(Long id, Long pharmacyId);

    boolean existsByPharmacyIdAndUserAccountIdAndActiveTrue(Long pharmacyId, Long userAccountId);

    Optional<PharmacyStaffMembership> findByPharmacyIdAndUserAccountIdAndActiveTrueAndUserAccountStatus(
            Long pharmacyId, Long userAccountId, UserAccountStatus status);
}
