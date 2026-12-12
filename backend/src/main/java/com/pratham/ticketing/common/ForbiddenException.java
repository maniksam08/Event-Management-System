package com.pratham.ticketing.common;

import org.springframework.http.HttpStatus;

/** The caller is signed in but may not act on this resource. Maps to 403. */
public class ForbiddenException extends ApiException {

    public ForbiddenException(String message) {
        super(HttpStatus.FORBIDDEN, message);
    }
}
