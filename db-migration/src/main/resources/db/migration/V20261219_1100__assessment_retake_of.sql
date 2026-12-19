-- Module assessment : un rattrapage pointe vers l'évaluation normale qu'il rattrape.
--
-- DEC-2 : un rattrapage est une nouvelle évaluation, créée seulement quand une
-- session normale existe déjà pour l'évaluation d'origine. La colonne est
-- nullable : une évaluation normale n'a pas d'origine. Un rattrapage ne peut
-- pas rattraper un autre rattrapage ; le service le vérifie.
ALTER TABLE assessment
    ADD COLUMN retake_of UUID;

ALTER TABLE assessment
    ADD CONSTRAINT fk_assessment_retake_of
        FOREIGN KEY (retake_of) REFERENCES assessment (id)
        ON DELETE RESTRICT;

ALTER TABLE assessment
    ADD CONSTRAINT ck_assessment_retake_not_self
        CHECK (retake_of IS NULL OR retake_of <> id);

CREATE INDEX ix_assessment_retake_of ON assessment (retake_of);
