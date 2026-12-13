-- Lets a client retry "book" safely: every attempt of one booking carries the same key.
-- Keys are scoped per user; bookings made without a key leave it NULL (not covered by the index).
ALTER TABLE bookings ADD COLUMN idempotency_key UUID;

CREATE UNIQUE INDEX ux_bookings_user_idempotency_key
    ON bookings (user_id, idempotency_key)
    WHERE idempotency_key IS NOT NULL;
