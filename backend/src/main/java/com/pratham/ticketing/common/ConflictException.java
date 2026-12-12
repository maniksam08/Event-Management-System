package com.pratham.ticketing.common;

/** The request is valid but clashes with the current state (duplicate code, no seats left, ...). Maps to 409. */
public class ConflictException extends RuntimeException {

    public ConflictException(String message) {
        super(message);
    }
}
