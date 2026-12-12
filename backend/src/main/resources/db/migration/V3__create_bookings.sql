CREATE TABLE bookings (
    id           BIGSERIAL     PRIMARY KEY,
    user_id      BIGINT        NOT NULL REFERENCES users (id),
    -- deleting an event is only allowed once it has no confirmed bookings (checked in the service)
    event_id     BIGINT        NOT NULL REFERENCES events (id) ON DELETE CASCADE,
    tickets      INTEGER       NOT NULL CHECK (tickets >= 1),
    total_price  NUMERIC(14,2) NOT NULL CHECK (total_price >= 0),
    status       VARCHAR(20)   NOT NULL CHECK (status IN ('CONFIRMED', 'CANCELLED')),
    booked_at    TIMESTAMPTZ   NOT NULL,
    cancelled_at TIMESTAMPTZ
);

CREATE INDEX idx_bookings_user ON bookings (user_id, booked_at DESC); -- "my bookings", newest first
CREATE INDEX idx_bookings_event ON bookings (event_id);
