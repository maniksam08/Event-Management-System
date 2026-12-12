package com.pratham.ticketing.common;

import org.springframework.http.HttpStatus;

/** Login failed. Deliberately does not say whether the email or the password was wrong. */
public class InvalidCredentialsException extends ApiException {

    public InvalidCredentialsException() {
        super(HttpStatus.UNAUTHORIZED, "Invalid email or password");
    }
}
