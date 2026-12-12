package com.pratham.ticketing.common;

import org.springframework.http.HttpStatus;

/** The request is well-formed but its values don't make sense together. Maps to 400. */
public class InvalidRequestException extends ApiException {

    public InvalidRequestException(String message) {
        super(HttpStatus.BAD_REQUEST, message);
    }
}
