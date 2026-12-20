-- UE et ECUE, vocabulaire université seulement.
-- Une UE regroupe plusieurs ECUE d'un semestre. Un ECUE est un cours
-- rattaché à exactement un UE : la colonne unique teaching_unit_id rend
-- un second UE impossible en base. Lycée et collège : colonnes vides.
CREATE TABLE teaching_unit (
    id         UUID PRIMARY KEY,
    code       VARCHAR(40)  NOT NULL,
    title      VARCHAR(200) NOT NULL,
    semester   INTEGER,
    credits    INTEGER,
    active     BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT teaching_unit_code_unique UNIQUE (code),
    CONSTRAINT ck_teaching_unit_semester CHECK (semester IS NULL OR semester BETWEEN 1 AND 12),
    CONSTRAINT ck_teaching_unit_credits CHECK (credits IS NULL OR credits > 0)
);

ALTER TABLE course ADD COLUMN teaching_unit_id UUID;
ALTER TABLE course ADD COLUMN coefficient NUMERIC(4, 2);
ALTER TABLE course ADD CONSTRAINT fk_course_teaching_unit
    FOREIGN KEY (teaching_unit_id) REFERENCES teaching_unit (id);
ALTER TABLE course ADD CONSTRAINT ck_course_coefficient
    CHECK (coefficient IS NULL OR coefficient > 0);
CREATE INDEX ix_course_teaching_unit ON course (teaching_unit_id);
