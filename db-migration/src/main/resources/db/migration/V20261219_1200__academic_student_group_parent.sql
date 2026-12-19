-- GRP-3 (decision DEC-3): student groups form a tree, for example A -> A2 -> A21.
-- A group with no child is a leaf: it is the class of the students enrolled in it.
-- The composite foreign key keeps a parent in the same academic period as its child.
ALTER TABLE student_group
    ADD CONSTRAINT uq_student_group_id_period UNIQUE (id, academic_period_id);

ALTER TABLE student_group
    ADD COLUMN parent_id UUID;

ALTER TABLE student_group
    ADD CONSTRAINT fk_student_group_parent_same_period
        FOREIGN KEY (parent_id, academic_period_id)
        REFERENCES student_group (id, academic_period_id) ON DELETE RESTRICT;

ALTER TABLE student_group
    ADD CONSTRAINT ck_student_group_not_own_parent CHECK (parent_id IS NULL OR parent_id <> id);

CREATE INDEX ix_student_group_parent
    ON student_group (parent_id);
