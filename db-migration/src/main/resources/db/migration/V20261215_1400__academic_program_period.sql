-- academic: associate each program with at least one academic period.

CREATE TABLE academic_program_period (
    academic_program_id BIGINT NOT NULL,
    academic_period_id  BIGINT NOT NULL,
    CONSTRAINT pk_academic_program_period
        PRIMARY KEY (academic_program_id, academic_period_id),
    CONSTRAINT fk_academic_program_period_program
        FOREIGN KEY (academic_program_id)
        REFERENCES academic_program (id) ON DELETE CASCADE,
    CONSTRAINT fk_academic_program_period_period
        FOREIGN KEY (academic_period_id)
        REFERENCES period (id) ON DELETE RESTRICT
);

CREATE INDEX ix_academic_program_period_period
    ON academic_program_period (academic_period_id);

-- Existing programs receive one association to a period when a period exists.
INSERT INTO academic_program_period (academic_program_id, academic_period_id)
SELECT p.id, min_period.id
FROM academic_program p
CROSS JOIN LATERAL (
    SELECT id
    FROM period
    ORDER BY academic_year, term, id
    LIMIT 1
) min_period
WHERE NOT EXISTS (
    SELECT 1
    FROM academic_program_period app
    WHERE app.academic_program_id = p.id
);
