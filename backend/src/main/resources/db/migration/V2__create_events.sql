CREATE TABLE events (
    id              BIGSERIAL     PRIMARY KEY,
    code            VARCHAR(20)   NOT NULL UNIQUE, -- stored upper-cased by the application
    name            VARCHAR(150)  NOT NULL,
    venue           VARCHAR(150)  NOT NULL,
    category        VARCHAR(20)   NOT NULL CHECK (category IN ('CONCERT', 'CONFERENCE', 'SPORTS', 'THEATRE')),
    starts_at       TIMESTAMPTZ   NOT NULL,
    ticket_price    NUMERIC(10,2) NOT NULL CHECK (ticket_price >= 0),
    -- last line of defence: the database itself refuses to oversell
    seats_available INTEGER       NOT NULL CHECK (seats_available >= 0),
    created_at      TIMESTAMPTZ   NOT NULL DEFAULT now()
);

-- "upcoming events" and date-range search both filter on starts_at
CREATE INDEX idx_events_starts_at ON events (starts_at);
