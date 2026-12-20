-- One exam, normal and retake sessions. Legacy retake assessments are
-- merged into the original exam; their sessions and requests become
-- RETAKE sessions of that same exam. Backup before applying in production.
ALTER TABLE exam_session ADD COLUMN session_kind VARCHAR(20) NOT NULL DEFAULT 'NORMAL';
ALTER TABLE exam_session ADD CONSTRAINT exam_session_kind_valid CHECK (session_kind IN ('NORMAL','RETAKE'));
ALTER TABLE exam_session_request ADD COLUMN session_kind VARCHAR(20) NOT NULL DEFAULT 'NORMAL';
ALTER TABLE exam_session_request ADD CONSTRAINT exam_session_request_kind_valid CHECK (session_kind IN ('NORMAL','RETAKE'));

UPDATE exam_session s SET assessment_id = a.retake_of, session_kind = 'RETAKE'
FROM assessment a WHERE s.assessment_id = a.id AND a.retake_of IS NOT NULL;
UPDATE exam_session_request r SET assessment_id = a.retake_of, session_kind = 'RETAKE'
FROM assessment a WHERE r.assessment_id = a.id AND a.retake_of IS NOT NULL;

DELETE FROM assessment_result normal
USING assessment a, assessment_result retake
WHERE a.retake_of IS NOT NULL AND normal.assessment_id = a.retake_of
  AND retake.assessment_id = a.id
  AND normal.student_person_id = retake.student_person_id;
UPDATE assessment_result r SET assessment_id = a.retake_of
FROM assessment a WHERE r.assessment_id = a.id AND a.retake_of IS NOT NULL;

DELETE FROM result_delivery normal
USING assessment a, result_delivery retake
WHERE a.retake_of IS NOT NULL AND normal.assessment_id = a.retake_of
  AND retake.assessment_id = a.id
  AND normal.student_person_id = retake.student_person_id;
UPDATE result_delivery d SET assessment_id = a.retake_of
FROM assessment a WHERE d.assessment_id = a.id AND a.retake_of IS NOT NULL;

DELETE FROM result_publication p USING assessment a
WHERE p.assessment_id = a.id AND a.retake_of IS NOT NULL
  AND EXISTS (SELECT 1 FROM result_publication o WHERE o.assessment_id = a.retake_of);
UPDATE result_publication p SET assessment_id = a.retake_of
FROM assessment a WHERE p.assessment_id = a.id AND a.retake_of IS NOT NULL;

DELETE FROM assessment WHERE retake_of IS NOT NULL;
