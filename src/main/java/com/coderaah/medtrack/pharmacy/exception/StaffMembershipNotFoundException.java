package com.coderaah.medtrack.pharmacy.exception;

public class StaffMembershipNotFoundException extends RuntimeException {

    public StaffMembershipNotFoundException(Long id) {
        super("Staff membership not found with id: " + id);
    }
}
