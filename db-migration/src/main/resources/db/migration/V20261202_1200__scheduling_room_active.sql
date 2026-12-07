-- scheduling: a room can be deactivated (issue #81). Deactivated rooms are
-- kept for history but can no longer be booked. Existing rooms stay active.
ALTER TABLE room ADD COLUMN active BOOLEAN NOT NULL DEFAULT TRUE;
