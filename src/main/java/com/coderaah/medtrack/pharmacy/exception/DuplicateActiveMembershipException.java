package com.coderaah.medtrack.pharmacy.exception;

public class DuplicateActiveMembershipException extends RuntimeException {

    public DuplicateActiveMembershipException(Long userAccountId) {
        super("Account already has an active membership in this pharmacy: " + userAccountId);
    }
}
