-- Failed sign-ins per (email, client address), used to throttle password guessing.
-- Kept in the database (not in memory) so the limit holds across several API instances.
CREATE TABLE login_failures (
    id        BIGSERIAL    PRIMARY KEY,
    email     VARCHAR(255) NOT NULL,
    client_ip VARCHAR(45)  NOT NULL,
    failed_at TIMESTAMPTZ  NOT NULL
);

CREATE INDEX idx_login_failures_key ON login_failures (email, client_ip, failed_at);
CREATE INDEX idx_login_failures_failed_at ON login_failures (failed_at); -- pruning old rows
