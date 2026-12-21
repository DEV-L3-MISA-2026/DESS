-- Restore comma-separated module roles support in invitations after
-- V20261219_1000__security_module_roles.sql narrowed ck_security_account_invitation_role
-- to a single-value CHECK (role_code IN (...)).

ALTER TABLE security_account_invitation
    ALTER COLUMN role_code TYPE VARCHAR(500);

ALTER TABLE security_account_invitation
    DROP CONSTRAINT ck_security_account_invitation_role;

ALTER TABLE security_account_invitation
    ADD CONSTRAINT ck_security_account_invitation_role
        CHECK (role_code ~ '^(ADMIN|PROFESSOR|STUDENT|INSTITUTION_(READER|EDITOR)|PEOPLE_(READER|EDITOR)|ACADEMIC_(READER|EDITOR)|SCHEDULING_(READER|EDITOR)|ASSESSMENT_(READER|EDITOR)|SECURITY_MANAGER)(,(ADMIN|PROFESSOR|STUDENT|INSTITUTION_(READER|EDITOR)|PEOPLE_(READER|EDITOR)|ACADEMIC_(READER|EDITOR)|SCHEDULING_(READER|EDITOR)|ASSESSMENT_(READER|EDITOR)|SECURITY_MANAGER))*$');
