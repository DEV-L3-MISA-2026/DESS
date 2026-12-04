-- scheduling: audit fields of a booking cancellation.
-- cancelled_by and cancelled_at record who cancelled the booking and when.
-- Both stay null while the booking is active.
ALTER TABLE booking
    ADD COLUMN cancelled_by VARCHAR(100),
    ADD COLUMN cancelled_at TIMESTAMPTZ;
