-- "Name/venue contains ..." searches use LIKE '%text%', which a normal B-tree index can't serve.
-- Trigram GIN indexes can, so these searches stay fast as the catalogue grows.
-- pg_trgm is a trusted extension (PostgreSQL 13+), so the database owner may create it.
CREATE EXTENSION IF NOT EXISTS pg_trgm;

CREATE INDEX idx_events_name_trgm ON events USING gin (lower(name) gin_trgm_ops);
CREATE INDEX idx_events_venue_trgm ON events USING gin (lower(venue) gin_trgm_ops);
