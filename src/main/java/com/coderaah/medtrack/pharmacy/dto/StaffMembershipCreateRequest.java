package com.coderaah.medtrack.pharmacy.dto;

import com.coderaah.medtrack.pharmacy.domain.PharmacyStaffRole;
import jakarta.validation.constraints.NotNull;

public record StaffMembershipCreateRequest(
        @NotNull(message = "User account id is required") Long userAccountId,
        @NotNull(message = "Staff role is required") PharmacyStaffRole staffRole
) {
}
