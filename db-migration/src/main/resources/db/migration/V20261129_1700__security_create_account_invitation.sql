-- ============================================================================
-- Email invitations for account creation
-- ============================================================================
-- An administrator invites an email address with a role. The invited person
-- opens the shared link, chooses a display name and password, and gets an
-- account whose username is their email address. No mail server is required:
-- the administrator copies the link and sends it through any channel.
--
-- The table keeps the token, the role to grant and the lifecycle of the
-- invitation. A token can be accepted once. Revoking or accepting an
-- invitation leaves the row for audit and frees the email for a new invite.
-- ============================================================================

CREATE TABLE security_account_invitation (
    id          VARCHAR(36)  NOT NULL,
    email       VARCHAR(255) NOT NULL,
    role_code   VARCHAR(50)  NOT NULL,
    invited_by  VARCHAR(100) NOT NULL,
    token       VARCHAR(64)  NOT NULL,
    created_at  TIMESTAMPTZ  NOT NULL,
    expires_at  TIMESTAMPTZ  NOT NULL,
    accepted_at TIMESTAMPTZ,
    revoked_at  TIMESTAMPTZ,

    CONSTRAINT pk_security_account_invitation PRIMARY KEY (id),
    CONSTRAINT uq_security_account_invitation_token UNIQUE (token),
    CONSTRAINT ck_security_account_invitation_role
        CHECK (role_code IN ('ADMIN', 'PROFESSOR', 'STUDENT'))
);

-- At most one open invitation per email address. Expired invitations are
-- revoked by the service before a new one is created, so an expired row does
-- not block the address forever. The index is case-insensitive because an
-- email address is.
CREATE UNIQUE INDEX uq_security_account_invitation_open_email
    ON security_account_invitation (lower(email))
    WHERE accepted_at IS NULL AND revoked_at IS NULL;

CREATE INDEX ix_security_account_invitation_email
    ON security_account_invitation (lower(email));

COMMENT ON TABLE security_account_invitation IS
    'Pending, accepted and revoked invitations that let a person create a DESS account from an email link.';
