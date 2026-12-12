package com.pratham.ticketing.common;

/** The request is well-formed but its values don't make sense together. Maps to 400. */
public class InvalidRequestException extends RuntimeException {

    public InvalidRequestException(String message) {
        super(message);
    }
}
