package com.coderaah.medtrack.pharmacy;

import com.coderaah.medtrack.common.exception.GlobalExceptionHandler;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.sql.SQLException;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class GlobalExceptionHandlerTest {

    private GlobalExceptionHandler exceptionHandler;

    @BeforeEach
    void setUp() {
        exceptionHandler = new GlobalExceptionHandler();
    }

    @Test
    void shouldReturn409ForDuplicateInventoryConstraint() {

        SQLException sqlException = new SQLException(
                "duplicate key violates unique constraint "
                        + "\"uk_pharmacy_inventory_pharmacy_medication\"",
                "23505"
        );

        DataIntegrityViolationException exception =
                new DataIntegrityViolationException(
                        "Database constraint violation",
                        sqlException
                );

        ResponseEntity<Map<String, Object>> response =
                exceptionHandler.handleDataIntegrityViolation(exception);

        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
        assertEquals(409, response.getBody().get("status"));
        assertEquals("Conflict", response.getBody().get("error"));
    }

    @Test
    void shouldReturn409ForDuplicatePharmacyLicenseNumber() {

        SQLException sqlException = new SQLException(
                "duplicate key violates unique constraint. "
                        + "Key (license_number)=(12345) already exists.",
                "23505"
        );

        DataIntegrityViolationException exception =
                new DataIntegrityViolationException(
                        "Database constraint violation",
                        sqlException
                );

        ResponseEntity<Map<String, Object>> response =
                exceptionHandler.handleDataIntegrityViolation(exception);

        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
        assertEquals(409, response.getBody().get("status"));
    }

    @Test
    void shouldRethrowNonUniqueConstraintViolation() {

        SQLException sqlException = new SQLException(
                "Foreign key violation",
                "23503"
        );

        DataIntegrityViolationException exception =
                new DataIntegrityViolationException(
                        "Database constraint violation",
                        sqlException
                );

        assertThrows(
                DataIntegrityViolationException.class,
                () -> exceptionHandler.handleDataIntegrityViolation(exception)
        );
    }

    @Test
    void shouldRethrowUniqueViolationForUnrelatedConstraint() {

        SQLException sqlException = new SQLException(
                "duplicate key violates unique constraint "
                        + "\"some_other_constraint\"",
                "23505"
        );

        DataIntegrityViolationException exception =
                new DataIntegrityViolationException(
                        "Database constraint violation",
                        sqlException
                );

        assertThrows(
                DataIntegrityViolationException.class,
                () -> exceptionHandler.handleDataIntegrityViolation(exception)
        );
    }
}