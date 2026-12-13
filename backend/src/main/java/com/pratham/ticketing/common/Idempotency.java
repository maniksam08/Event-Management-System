package com.pratham.ticketing.common;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

/**
 * HTTP names for safe retries. A client sends the same {@link #KEY_HEADER} (a UUID) on every attempt of
 * one request; if the first attempt already succeeded, the stored result is returned with
 * {@link #REPLAYED_HEADER} set instead of doing the work twice.
 */
public final class Idempotency {

    public static final String KEY_HEADER = "Idempotency-Key";
    public static final String REPLAYED_HEADER = "Idempotent-Replayed";

    private Idempotency() {
    }

    /** The same status and body as the original answer; a replay is marked so clients can tell. */
    public static <T> ResponseEntity<T> respond(HttpStatus status, T body, boolean replayed) {
        ResponseEntity.BodyBuilder response = ResponseEntity.status(status);
        if (replayed) {
            response.header(REPLAYED_HEADER, "true");
        }
        return response.body(body);
    }
}
