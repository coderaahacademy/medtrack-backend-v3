package com.coderaah.medtrack.doctor.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.CONFLICT)
public class DuplicateSpecialtyException extends RuntimeException{
    public DuplicateSpecialtyException(String message) {
        super(message);
    }
}
