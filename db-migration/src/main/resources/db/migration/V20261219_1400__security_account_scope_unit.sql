-- ============================================================================
-- PPL-4: each level creates its own people
-- ============================================================================
-- An account may be limited to one unit of the institution tree (a faculty,
-- a department...). Such an account sees and creates only the students of
-- the groups that belong to this unit or to a unit below it.
--
-- NULL means the whole institution, which is what every existing account
-- keeps. Units live in the institution configuration (XML), not in a table,
-- so there is no foreign key: the application checks the unit when the scope
-- is set, the same way student_group.owning_unit_id is checked.
--
-- The invitation carries the scope too, so an invited person never has a
-- wider scope than intended, not even between joining and a later change.
-- ============================================================================

ALTER TABLE security_account
    ADD COLUMN scope_unit_id VARCHAR(100);

ALTER TABLE security_account_invitation
    ADD COLUMN scope_unit_id VARCHAR(100);

ALTER TABLE security_account
    ADD CONSTRAINT ck_security_account_scope_not_blank
        CHECK (scope_unit_id IS NULL OR btrim(scope_unit_id) <> '');

ALTER TABLE security_account_invitation
    ADD CONSTRAINT ck_security_account_invitation_scope_not_blank
        CHECK (scope_unit_id IS NULL OR btrim(scope_unit_id) <> '');
