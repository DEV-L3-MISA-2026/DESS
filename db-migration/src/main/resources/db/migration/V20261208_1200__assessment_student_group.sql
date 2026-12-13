-- Module assessment : liaison optionnelle vers la classe (groupe d'étudiants).
--
-- Fabien a demandé de choisir le groupe de classe à la création d'une
-- évaluation. La colonne est nullable : les évaluations créées avant ce
-- changement n'ont pas de groupe, et la création n'est pas bloquée quand
-- aucun groupe n'existe encore. Nommer un groupe ne change pas à lui seul
-- les règles d'éligibilité.
ALTER TABLE assessment
    ADD COLUMN student_group_id UUID;

ALTER TABLE assessment
    ADD CONSTRAINT fk_assessment_student_group
        FOREIGN KEY (student_group_id) REFERENCES student_group (id)
        ON DELETE RESTRICT;

CREATE INDEX ix_assessment_student_group ON assessment (student_group_id);
