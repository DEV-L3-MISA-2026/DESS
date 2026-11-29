-- assessment: a cancelled exam session keeps its row, marked CANCELLED,
-- instead of being deleted, so the cancellation stays listed.
ALTER TABLE exam_session
    ADD COLUMN status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE';

ALTER TABLE exam_session
    ADD CONSTRAINT exam_session_status_valid CHECK (status IN ('ACTIVE', 'CANCELLED'));
