-- Every "add seats" is recorded: an audit trail of who changed capacity, and the place
-- where an idempotency key is remembered so a retried request doesn't add the seats twice.
CREATE TABLE seat_additions (
    id              BIGSERIAL   PRIMARY KEY,
    event_id        BIGINT      NOT NULL REFERENCES events (id) ON DELETE CASCADE,
    added_by        BIGINT      NOT NULL REFERENCES users (id),
    seats           INTEGER     NOT NULL CHECK (seats >= 1),
    added_at        TIMESTAMPTZ NOT NULL,
    idempotency_key UUID
);

CREATE INDEX idx_seat_additions_event ON seat_additions (event_id);
CREATE UNIQUE INDEX ux_seat_additions_admin_idempotency_key
    ON seat_additions (added_by, idempotency_key)
    WHERE idempotency_key IS NOT NULL;
