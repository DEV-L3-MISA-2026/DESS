-- Exam room sharing, optional room architecture and seat assignment source.
--
-- A room layout is optional: null columns mean the simple default grid
-- derived from capacity. A configured layout stores irregular row
-- lengths, aisle positions and blocked seat numbers as comma lists.
ALTER TABLE room
    ADD COLUMN layout_row_lengths VARCHAR(1000),
    ADD COLUMN layout_aisle_after_columns VARCHAR(500),
    ADD COLUMN layout_blocked_seats VARCHAR(2000);

-- Booking slots copy the owner type and, for a shared exam room, the
-- number of candidates the booking needs. The old exclusion constraint
-- forbade every overlap of a resource. Exam sessions may now share a
-- room when the combined candidate count fits; the application checks
-- that capacity and keeps teaching bookings in conflict with exams.
-- People and groups keep the database exclusion protection.
ALTER TABLE booking_slot
    ADD COLUMN owner_type VARCHAR(30),
    ADD COLUMN required_capacity INTEGER NOT NULL DEFAULT 0;

UPDATE booking_slot slot
SET owner_type = booking.owner_type
FROM booking
WHERE booking.id = slot.booking_id;

ALTER TABLE booking_slot
    ALTER COLUMN owner_type SET NOT NULL,
    ADD CONSTRAINT booking_slot_required_capacity_valid CHECK (required_capacity >= 0);

ALTER TABLE booking_slot DROP CONSTRAINT booking_slot_no_overlap;

ALTER TABLE booking_slot
    ADD CONSTRAINT booking_slot_no_overlap EXCLUDE USING gist (
        resource_type WITH =,
        resource_id   WITH =,
        tstzrange(starts_at, ends_at, '[)') WITH &&
    ) WHERE (status = 'ACTIVE'
             AND NOT (resource_type = 'ROOM' AND owner_type = 'EXAM_SESSION'));

CREATE INDEX booking_slot_resource_time_idx
    ON booking_slot (resource_type, resource_id, starts_at, ends_at)
    WHERE status = 'ACTIVE';

-- Manual seats stay priority. Automatic seats can be cleared or redone
-- without touching manual assignments.
ALTER TABLE exam_session_seat
    ADD COLUMN source VARCHAR(20) NOT NULL DEFAULT 'MANUAL',
    ADD CONSTRAINT exam_session_seat_source_valid
        CHECK (source IN ('MANUAL', 'AUTOMATIC'));

-- A retried wizard submission reuses its request id instead of
-- creating a duplicate session.
ALTER TABLE exam_session
    ADD COLUMN client_request_id UUID UNIQUE;
