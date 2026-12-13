package com.pratham.ticketing.common;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;

/**
 * Base for expected failures that the client should see. Each subtype names its HTTP status,
 * so adding a new kind of failure doesn't require touching {@link ApiExceptionHandler}.
 */
public abstract class ApiException extends RuntimeException {

    private final HttpStatus status;

    protected ApiException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }

    public HttpStatus status() {
        return status;
    }

    /** Extra response headers, e.g. Retry-After. None by default. */
    public HttpHeaders headers() {
        return HttpHeaders.EMPTY;
    }
}
