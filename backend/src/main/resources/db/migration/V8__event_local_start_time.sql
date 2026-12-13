-- The venue's wall-clock start time becomes the source of truth (it is what was announced).
-- starts_at stays as the derived exact moment, used for "upcoming", the booking cut-off and sorting,
-- and is recomputed at start-up if the time-zone rules have changed (VenueTimeRealigner).
ALTER TABLE events ADD COLUMN local_starts_at TIMESTAMP;

UPDATE events SET local_starts_at = timezone(time_zone, starts_at);

ALTER TABLE events ALTER COLUMN local_starts_at SET NOT NULL;
