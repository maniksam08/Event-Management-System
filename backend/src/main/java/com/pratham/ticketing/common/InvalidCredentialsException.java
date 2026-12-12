package com.pratham.ticketing.common;

/** Login failed. Deliberately does not say whether the email or the password was wrong. */
public class InvalidCredentialsException extends RuntimeException {

    public InvalidCredentialsException() {
        super("Invalid email or password");
    }
}
