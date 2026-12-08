-- academic: prerequisite courses.
-- A course may require another course with a minimum grade. The application
-- checks the graph for cycles before it inserts a row; the database repeats the
-- local rules (no self reference, no negative grade) and owns the unique pair.

CREATE TABLE course_prerequisite (
    course_id          UUID          NOT NULL REFERENCES course (id) ON DELETE CASCADE,
    required_course_id UUID          NOT NULL REFERENCES course (id) ON DELETE CASCADE,
    minimum_grade      NUMERIC(9, 2) NOT NULL,
    created_at         TIMESTAMPTZ   NOT NULL DEFAULT now(),
    PRIMARY KEY (course_id, required_course_id),
    CONSTRAINT ck_course_prerequisite_not_self
        CHECK (course_id <> required_course_id),
    CONSTRAINT ck_course_prerequisite_minimum_grade
        CHECK (minimum_grade >= 0)
);

CREATE INDEX ix_course_prerequisite_required
    ON course_prerequisite (required_course_id);
