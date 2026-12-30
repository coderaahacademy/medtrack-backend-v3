package com.coderaah.medtrack.pharmacy.dto;

import com.coderaah.medtrack.pharmacy.domain.PharmacyStaffRole;

import java.time.LocalDateTime;

public record StaffMembershipResponse(
        Long id,
        Long pharmacyId,
        Long userAccountId,
        PharmacyStaffRole staffRole,
        LocalDateTime startedAt,
        LocalDateTime endedAt,
        boolean active
) {
}
