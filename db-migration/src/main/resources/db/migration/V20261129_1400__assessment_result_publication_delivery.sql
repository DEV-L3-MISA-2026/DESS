-- assessment: explicit publication of a result set, and one
-- notification delivery per candidate.
-- A result set is published once; deliveries start pending and move
-- to sent or failed with the reason kept.
CREATE TABLE result_publication (
    assessment_id UUID        PRIMARY KEY REFERENCES assessment (id),
    published_by  VARCHAR(200) NOT NULL,
    published_at  TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE result_delivery (
    id                UUID        PRIMARY KEY,
    assessment_id     UUID        NOT NULL REFERENCES assessment (id),
    student_person_id BIGINT      NOT NULL,
    status            VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    attempted_at      TIMESTAMPTZ,
    failure_reason    VARCHAR(500),
    CONSTRAINT result_delivery_unique_candidate UNIQUE (assessment_id, student_person_id),
    CONSTRAINT result_delivery_status_valid CHECK (status IN ('PENDING', 'SENT', 'FAILED'))
);

CREATE INDEX result_delivery_assessment_idx ON result_delivery (assessment_id);
