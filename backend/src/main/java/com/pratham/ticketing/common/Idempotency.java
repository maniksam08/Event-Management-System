package com.pratham.ticketing.common;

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
}
