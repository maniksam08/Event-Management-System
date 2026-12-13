-- An event starts at a wall-clock time at its venue. starts_at keeps the exact moment (for "upcoming",
-- booking cut-off and sorting); time_zone says how to show it and how to read the admin's input.
ALTER TABLE events ADD COLUMN time_zone VARCHAR(64);

-- Every event created before this migration was entered by an admin in India.
UPDATE events SET time_zone = 'Asia/Kolkata';

ALTER TABLE events ALTER COLUMN time_zone SET NOT NULL;
