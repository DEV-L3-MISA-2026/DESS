-- assessment: one seat per candidate per exam session.
-- The primary key keeps one seat per candidate; the unique constraint
-- keeps a seat number from being assigned twice in one session.
CREATE TABLE exam_session_seat (
    session_id  UUID    NOT NULL REFERENCES exam_session (id) ON DELETE CASCADE,
    person_id   BIGINT  NOT NULL,
    seat_number INTEGER NOT NULL CHECK (seat_number > 0),
    PRIMARY KEY (session_id, person_id),
    UNIQUE (session_id, seat_number)
);
