package com.pratham.ticketing.common;

/** The caller is signed in but may not act on this resource. Maps to 403. */
public class ForbiddenException extends RuntimeException {

    public ForbiddenException(String message) {
        super(message);
    }
}
