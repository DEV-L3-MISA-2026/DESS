-- assessment: audit fields of an exam session.
-- created_by records the account that created the session;
-- cancelled_by and cancelled_at record who cancelled it and when.
-- A session created before this migration has no recorded creator,
-- so it reads 'unknown'.
ALTER TABLE exam_session
    ADD COLUMN created_by VARCHAR(200) NOT NULL DEFAULT 'unknown',
    ADD COLUMN cancelled_by VARCHAR(200),
    ADD COLUMN cancelled_at TIMESTAMPTZ;
