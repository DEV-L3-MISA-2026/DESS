-- ============================================================================
-- Module roles in invitations (SEC-1)
-- ============================================================================
-- An administrator can now give a role limited to one module, such as
-- ACADEMIC_EDITOR or SCHEDULING_READER. Accounts already store their roles as
-- free text, so only the invitation check needs to know the new codes.
--
-- The list matches RoleCatalog.assignableCodes(): the three main roles, a
-- reader and an editor role for each module, and the security manager. A test
-- compares the two lists, so a new role cannot be forgotten here.
-- ============================================================================

ALTER TABLE security_account_invitation
    DROP CONSTRAINT ck_security_account_invitation_role;

ALTER TABLE security_account_invitation
    ADD CONSTRAINT ck_security_account_invitation_role
        CHECK (role_code IN (
            'STUDENT', 'PROFESSOR', 'ADMIN',
            'INSTITUTION_READER', 'INSTITUTION_EDITOR',
            'PEOPLE_READER', 'PEOPLE_EDITOR',
            'ACADEMIC_READER', 'ACADEMIC_EDITOR',
            'SCHEDULING_READER', 'SCHEDULING_EDITOR',
            'ASSESSMENT_READER', 'ASSESSMENT_EDITOR',
            'SECURITY_MANAGER'));
