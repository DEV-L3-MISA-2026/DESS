-- One invigilator may cover several overlapping exam sessions in the
-- same room. The application serializes person bookings with an
-- advisory transaction lock and allows only that same-room exam case;
-- another room and teaching sessions stay conflicts there. The old
-- exclusion constraint cannot express the room of a person slot, so it
-- stops covering exam invigilator slots, like shared exam rooms.
ALTER TABLE booking_slot DROP CONSTRAINT booking_slot_no_overlap;

ALTER TABLE booking_slot
    ADD CONSTRAINT booking_slot_no_overlap EXCLUDE USING gist (
        resource_type WITH =,
        resource_id   WITH =,
        tstzrange(starts_at, ends_at, '[)') WITH &&
    ) WHERE (status = 'ACTIVE'
             AND NOT (owner_type = 'EXAM_SESSION'
                      AND resource_type IN ('ROOM', 'PERSON')));
