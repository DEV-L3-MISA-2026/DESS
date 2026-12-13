-- academic: periods can be untyped or use a custom subdivision.
-- Each row stores the number of periods of its academic year so a custom
-- subdivision is stable and the database can guard the term range.
-- Existing rows keep the count of their type.

ALTER TABLE period
    ADD COLUMN period_count integer;

UPDATE period
SET period_count = CASE period_type
    WHEN 'ANNUAL' THEN 1
    WHEN 'SEMESTER' THEN 2
    WHEN 'TRIMESTER' THEN 3
    WHEN 'BIMESTER' THEN 4
    WHEN 'QUADRIMESTER' THEN 2
    ELSE 1
END
WHERE period_count IS NULL;

ALTER TABLE period
    ALTER COLUMN period_count SET NOT NULL;

ALTER TABLE period
    ADD COLUMN label varchar(100);

ALTER TABLE period
    DROP CONSTRAINT ck_period_term;

ALTER TABLE period
    DROP CONSTRAINT ck_period_type;

ALTER TABLE period
    ADD CONSTRAINT ck_period_type
        CHECK (period_type IN ('NONE', 'ANNUAL', 'SEMESTER', 'TRIMESTER',
                               'BIMESTER', 'QUADRIMESTER', 'CUSTOM'));

ALTER TABLE period
    ADD CONSTRAINT ck_period_count
        CHECK (period_count BETWEEN 1 AND 12);

ALTER TABLE period
    ADD CONSTRAINT ck_period_term
        CHECK (term BETWEEN 1 AND period_count);

ALTER TABLE period
    ADD CONSTRAINT ck_period_type_count
        CHECK (
            (period_type = 'NONE' AND period_count = 1)
            OR (period_type = 'ANNUAL' AND period_count = 1)
            OR (period_type = 'SEMESTER' AND period_count = 2)
            OR (period_type = 'TRIMESTER' AND period_count = 3)
            OR (period_type = 'BIMESTER' AND period_count = 4)
            OR (period_type = 'QUADRIMESTER' AND period_count = 2)
            OR (period_type = 'CUSTOM' AND period_count BETWEEN 1 AND 12)
        );
