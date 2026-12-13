package com.pratham.ticketing.common;

import org.springframework.http.HttpStatus;

/** The request is well-formed but can't be processed as sent, e.g. an idempotency key reused for other details. Maps to 422. */
public class UnprocessableRequestException extends ApiException {

    public UnprocessableRequestException(String message) {
        super(HttpStatus.UNPROCESSABLE_ENTITY, message);
    }
}
