-- academic: weekly teaching patterns.
-- A pattern describes a recurring weekly class for one course offering. The
-- application unfolds it into dated teaching_session rows for a term.
-- Flyway owns this schema. The JPA mapping must not create or update it.

CREATE TABLE teaching_pattern (
    id                 UUID         PRIMARY KEY,
    course_offering_id UUID         NOT NULL REFERENCES course_offering (id) ON DELETE RESTRICT,
    room_id            UUID         NOT NULL,
    day_of_week        VARCHAR(9)   NOT NULL,
    start_time         TIME         NOT NULL,
    end_time           TIME         NOT NULL,
    created_by         VARCHAR(200) NOT NULL,
    created_at         TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT ck_teaching_pattern_day CHECK (day_of_week IN
        ('MONDAY', 'TUESDAY', 'WEDNESDAY', 'THURSDAY', 'FRIDAY', 'SATURDAY', 'SUNDAY')),
    CONSTRAINT ck_teaching_pattern_time CHECK (start_time < end_time)
);

CREATE INDEX ix_teaching_pattern_offering ON teaching_pattern (course_offering_id);

-- A session may belong to a pattern. A standalone session keeps a null
-- pattern_id. Deleting a pattern keeps its sessions and only drops the link,
-- so a cancelled occurrence never removes the pattern nor its history.
ALTER TABLE teaching_session
    ADD COLUMN pattern_id UUID REFERENCES teaching_pattern (id) ON DELETE SET NULL;

CREATE INDEX ix_teaching_session_pattern ON teaching_session (pattern_id);
