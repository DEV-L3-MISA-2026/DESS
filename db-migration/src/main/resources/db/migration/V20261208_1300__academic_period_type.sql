-- academic: each period now carries the type that divides its academic year.
-- Existing rows were created under the old three-term rule, so they keep the
-- TRIMESTER type. The application enforces the per-type term limit; the
-- database keeps a coarse guard that covers every supported type.

ALTER TABLE period
    ADD COLUMN period_type varchar(20);

UPDATE period
SET period_type = 'TRIMESTER'
WHERE period_type IS NULL;

ALTER TABLE period
    ALTER COLUMN period_type SET NOT NULL;

ALTER TABLE period
    ALTER COLUMN period_type SET DEFAULT 'TRIMESTER';

ALTER TABLE period
    DROP CONSTRAINT ck_period_term;

ALTER TABLE period
    ADD CONSTRAINT ck_period_term CHECK (term BETWEEN 1 AND 4);

ALTER TABLE period
    ADD CONSTRAINT ck_period_type
        CHECK (period_type IN ('ANNUAL', 'SEMESTER', 'TRIMESTER', 'BIMESTER', 'QUADRIMESTER'));
