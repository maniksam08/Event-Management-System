package com.pratham.ticketing.common;

import org.springframework.http.HttpStatus;

/** The request is valid but clashes with the current state (duplicate code, no seats left, ...). Maps to 409. */
public class ConflictException extends ApiException {

    public ConflictException(String message) {
        super(HttpStatus.CONFLICT, message);
    }
}
