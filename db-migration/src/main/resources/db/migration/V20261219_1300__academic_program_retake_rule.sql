-- academic: each program carries the retake rule chosen by the professor (ASM-1, DEC-2).
-- Existing programs default to keeping the better grade.
ALTER TABLE academic_program
    ADD COLUMN retake_rule VARCHAR(20) NOT NULL DEFAULT 'BEST';

ALTER TABLE academic_program
    ADD CONSTRAINT ck_academic_program_retake_rule
        CHECK (retake_rule IN ('BEST', 'REPLACE', 'AVERAGE'));
