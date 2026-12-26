
package com.coderaah.medtrack.pharmacy;

import com.coderaah.medtrack.common.exception.GlobalExceptionHandler;

import org.hibernate.exception.ConstraintViolationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.dao.DataIntegrityViolationException;

import static org.junit.jupiter.api.Assertions.*;

class GlobalExceptionHandlerTest {

    private GlobalExceptionHandler exceptionHandler;

    @BeforeEach
    void setUp() {
        exceptionHandler = new GlobalExceptionHandler();
    }

    @Test
    void shouldRethrowNonUniqueConstraintViolation() {

        DataIntegrityViolationException exception =
                new DataIntegrityViolationException(
                        "Database constraint violation",
                        new RuntimeException("Foreign key violation")
                );

        assertThrows(
                DataIntegrityViolationException.class,
                () -> exceptionHandler.handleDataIntegrityViolation(exception)
        );
    }

    @Test
    void shouldRethrowUniqueViolationForUnrelatedConstraint() {

        ConstraintViolationException constraintException =
                new ConstraintViolationException(
                        "Duplicate key",
                        null,
                        "some_other_constraint"
                );

        DataIntegrityViolationException exception =
                new DataIntegrityViolationException(
                        "Database constraint violation",
                        constraintException
                );

        assertThrows(
                DataIntegrityViolationException.class,
                () -> exceptionHandler.handleDataIntegrityViolation(exception)
        );
    }
}
