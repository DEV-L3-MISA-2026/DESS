-- academic: course offerings, teaching assignments and teaching sessions.
-- Flyway owns this schema. The JPA mapping must not create or update these tables.

CREATE TABLE course_offering (
    id                 UUID        PRIMARY KEY,
    course_id          UUID        NOT NULL REFERENCES course (id) ON DELETE RESTRICT,
    academic_period_id BIGINT      NOT NULL REFERENCES period (id) ON DELETE RESTRICT,
    created_at         TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX ix_course_offering_period ON course_offering (academic_period_id);
CREATE INDEX ix_course_offering_course ON course_offering (course_id);

-- A group belongs to exactly one offering row. The position keeps the
-- order chosen when the offering was created.
CREATE TABLE course_offering_group (
    course_offering_id UUID    NOT NULL REFERENCES course_offering (id) ON DELETE CASCADE,
    group_id           UUID    NOT NULL REFERENCES student_group (id) ON DELETE RESTRICT,
    position           INTEGER NOT NULL,
    PRIMARY KEY (course_offering_id, group_id),
    CONSTRAINT uq_course_offering_group_position
        UNIQUE (course_offering_id, position),
    CONSTRAINT ck_course_offering_group_position CHECK (position >= 0)
);

CREATE INDEX ix_course_offering_group_group ON course_offering_group (group_id);

-- Teacher ids are the numeric ids of the people module. A teacher is
-- assigned at most once to the same offering. The legacy V1 table with the
-- same concept is called teaching_assignment and stays untouched, so the new
-- table has its own name.
CREATE TABLE course_offering_teacher (
    id                 UUID        PRIMARY KEY,
    course_offering_id UUID        NOT NULL REFERENCES course_offering (id) ON DELETE CASCADE,
    teacher_person_id  BIGINT      NOT NULL,
    assigned_at        TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_course_offering_teacher
        UNIQUE (course_offering_id, teacher_person_id),
    CONSTRAINT ck_course_offering_teacher CHECK (teacher_person_id > 0)
);

CREATE INDEX ix_course_offering_teacher_person
    ON course_offering_teacher (teacher_person_id);

-- Room ids stay free of a foreign key, like exam sessions: scheduling owns
-- the room table and the booking service validates the reservation.
CREATE TABLE teaching_session (
    id                 UUID        PRIMARY KEY,
    course_offering_id UUID        NOT NULL REFERENCES course_offering (id) ON DELETE RESTRICT,
    room_id            UUID        NOT NULL,
    starts_at          TIMESTAMPTZ NOT NULL,
    ends_at            TIMESTAMPTZ NOT NULL,
    status             VARCHAR(20) NOT NULL,
    created_by         VARCHAR(200) NOT NULL,
    created_at         TIMESTAMPTZ NOT NULL DEFAULT now(),
    cancelled_by       VARCHAR(200),
    cancelled_at       TIMESTAMPTZ,
    CONSTRAINT ck_teaching_session_range CHECK (starts_at < ends_at),
    CONSTRAINT ck_teaching_session_status CHECK (status IN ('ACTIVE', 'CANCELLED')),
    CONSTRAINT ck_teaching_session_cancellation
        CHECK ((status = 'CANCELLED') = (cancelled_by IS NOT NULL AND cancelled_at IS NOT NULL))
);

CREATE INDEX ix_teaching_session_offering ON teaching_session (course_offering_id);
CREATE INDEX ix_teaching_session_starts_at ON teaching_session (starts_at);
