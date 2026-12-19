-- Exam attendance taken by the invigilating professor: QR scan,
-- manual code or manual roll call, placement mode per session,
-- real seats separate from presence, and a kept history.
-- A candidate without an attendance row is not called yet.

CREATE TABLE exam_attendance_session (
    session_id     UUID PRIMARY KEY REFERENCES exam_session (id) ON DELETE CASCADE,
    placement_mode VARCHAR(20) NOT NULL DEFAULT 'ASSIGNED',
    closed_at      TIMESTAMPTZ,
    closed_by      VARCHAR(200),
    CONSTRAINT exam_attendance_session_mode_valid
        CHECK (placement_mode IN ('FREE', 'ASSIGNED')),
    CONSTRAINT exam_attendance_session_closure_valid
        CHECK ((closed_at IS NULL) = (closed_by IS NULL))
);

CREATE TABLE exam_attendance (
    session_id UUID        NOT NULL REFERENCES exam_session (id) ON DELETE CASCADE,
    person_id  BIGINT      NOT NULL,
    status     VARCHAR(20) NOT NULL,
    marked_at  TIMESTAMPTZ NOT NULL,
    marked_by  VARCHAR(200) NOT NULL,
    method     VARCHAR(20) NOT NULL,
    PRIMARY KEY (session_id, person_id),
    CONSTRAINT exam_attendance_status_valid
        CHECK (status IN ('PRESENT', 'LATE', 'ABSENT')),
    CONSTRAINT exam_attendance_method_valid
        CHECK (method IN ('QR', 'CODE', 'MANUAL'))
);

CREATE TABLE exam_actual_seat (
    session_id  UUID         NOT NULL REFERENCES exam_session (id) ON DELETE CASCADE,
    person_id   BIGINT       NOT NULL,
    seat_number INTEGER      NOT NULL CHECK (seat_number > 0),
    updated_by  VARCHAR(200) NOT NULL,
    updated_at  TIMESTAMPTZ  NOT NULL,
    PRIMARY KEY (session_id, person_id),
    UNIQUE (session_id, seat_number)
);

CREATE TABLE exam_attendance_history (
    id               UUID PRIMARY KEY,
    session_id       UUID         NOT NULL REFERENCES exam_session (id) ON DELETE CASCADE,
    person_id        BIGINT,
    action           VARCHAR(40)  NOT NULL,
    old_status       VARCHAR(20),
    new_status       VARCHAR(20),
    proposed_seat    INTEGER,
    old_actual_seat  INTEGER,
    new_actual_seat  INTEGER,
    reason           VARCHAR(500),
    actor            VARCHAR(200) NOT NULL,
    created_at       TIMESTAMPTZ  NOT NULL
);

CREATE INDEX exam_attendance_history_session_idx
    ON exam_attendance_history (session_id, created_at DESC);
