-- Professor requests for a session of an existing assessment.
-- A pending request reserves nothing. Approval creates the real exam session
-- through the normal session rules, then links it here.
CREATE TABLE exam_session_request (
    id                  UUID        PRIMARY KEY,
    professor_person_id BIGINT      NOT NULL,
    course_offering_id  UUID        NOT NULL,
    assessment_id       UUID        NOT NULL,
    room_id             UUID        NOT NULL,
    starts_at           TIMESTAMPTZ NOT NULL,
    ends_at             TIMESTAMPTZ NOT NULL,
    status              VARCHAR(20) NOT NULL,
    created_at          TIMESTAMPTZ NOT NULL,
    decided_at          TIMESTAMPTZ,
    decided_by          VARCHAR(200),
    decision_reason     VARCHAR(1000),
    created_session_id  UUID,
    CONSTRAINT exam_session_request_range_valid CHECK (starts_at < ends_at),
    CONSTRAINT exam_session_request_status_valid
        CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED')),
    CONSTRAINT exam_session_request_decision_valid CHECK (
        (status = 'PENDING' AND decided_at IS NULL AND decided_by IS NULL
            AND created_session_id IS NULL)
        OR (status = 'APPROVED' AND decided_at IS NOT NULL AND decided_by IS NOT NULL
            AND created_session_id IS NOT NULL)
        OR (status = 'REJECTED' AND decided_at IS NOT NULL AND decided_by IS NOT NULL
            AND decision_reason IS NOT NULL AND created_session_id IS NULL))
);

CREATE INDEX exam_session_request_professor_idx
    ON exam_session_request (professor_person_id, created_at DESC);
CREATE INDEX exam_session_request_status_idx
    ON exam_session_request (status, starts_at ASC);

CREATE TABLE exam_session_request_candidate (
    request_id UUID    NOT NULL REFERENCES exam_session_request (id) ON DELETE CASCADE,
    person_id  BIGINT  NOT NULL,
    position   INTEGER NOT NULL,
    PRIMARY KEY (request_id, person_id)
);

CREATE TABLE exam_session_request_invigilator (
    request_id UUID    NOT NULL REFERENCES exam_session_request (id) ON DELETE CASCADE,
    person_id  BIGINT  NOT NULL,
    position   INTEGER NOT NULL,
    PRIMARY KEY (request_id, person_id)
);
