-- academic: optional calendar bounds of a period (issue #106).
-- Existing periods stay unbounded; new sessions are checked against the bounds when present.
ALTER TABLE period
    ADD COLUMN start_date DATE,
    ADD COLUMN end_date DATE;

ALTER TABLE period
    ADD CONSTRAINT ck_period_dates
        CHECK ((start_date IS NULL AND end_date IS NULL)
               OR (start_date IS NOT NULL AND end_date IS NOT NULL AND end_date >= start_date));
