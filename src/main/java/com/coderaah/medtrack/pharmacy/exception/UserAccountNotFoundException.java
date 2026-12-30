package com.coderaah.medtrack.pharmacy.exception;

public class UserAccountNotFoundException extends RuntimeException {

    public UserAccountNotFoundException(Long id) {
        super("User account not found with id: " + id);
    }
}
