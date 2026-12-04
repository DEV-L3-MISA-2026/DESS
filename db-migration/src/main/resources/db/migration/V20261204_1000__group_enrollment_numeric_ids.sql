-- academic: group_enrollment now uses the real student and period ids (#17).
-- The first version stored student_id and academic_period_id as UUID, while
-- student.id and period.id are BIGINT. No stored row could be mapped to a
-- person or a period, so the table is recreated with the correct types and
-- foreign keys. The table was never usable, so no valid row is lost.
DROP TABLE IF EXISTS group_enrollment;

CREATE TABLE group_enrollment (
    id                 UUID PRIMARY KEY,
    student_id         BIGINT NOT NULL
        REFERENCES student (id) ON DELETE CASCADE,
    group_id           UUID NOT NULL
        REFERENCES student_group (id) ON DELETE CASCADE,
    academic_period_id BIGINT NOT NULL
        REFERENCES period (id) ON DELETE RESTRICT,
    enrolled_at        TIMESTAMPTZ NOT NULL,
    CONSTRAINT uq_group_enrollment
        UNIQUE (student_id, group_id, academic_period_id)
);

CREATE INDEX ix_group_enrollment_group_period
    ON group_enrollment (group_id, academic_period_id);
