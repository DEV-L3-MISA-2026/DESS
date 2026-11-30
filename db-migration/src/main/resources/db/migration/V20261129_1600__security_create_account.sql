-- ============================================================================
-- Issue #36 : Persist accounts with the security_account table
-- ============================================================================
-- Pourquoi une nouvelle table et pas app_user ?
--   La table app_user (créée en V1) appartient au module people et stocke les
--   personnes (étudiants, enseignants) avec email, prénom, nom.
--   Les comptes de sécurité (admin, professor) ont un username et un hash de
--   mot de passe. Ce sont deux concepts différents, donc deux tables séparées.
-- ============================================================================

CREATE TABLE security_account (
    -- Identifiant unique de type texte (ex: "usr-admin", "usr-prof")
    id            VARCHAR(36)  NOT NULL,

    -- Identifiant de connexion (ex: "admin", "professor") — unique et insensible à la casse
    username      VARCHAR(100) NOT NULL,

    -- Nom affiché dans l'interface (ex: "System Administrator")
    display_name  VARCHAR(255) NOT NULL,

    -- Hash du mot de passe (PBKDF2). Jamais le mot de passe en clair !
    password_hash VARCHAR(512) NOT NULL,

    -- Compte actif ou désactivé
    active        BOOLEAN      NOT NULL DEFAULT true,

    -- Rôles séparés par virgule (ex: "ADMIN" ou "PROFESSOR")
    -- Simple pour l'instant — une table de jointure serait plus propre
    -- mais c'est hors scope de cette issue.
    roles         VARCHAR(500) NOT NULL DEFAULT '',

    CONSTRAINT pk_security_account PRIMARY KEY (id)
);

-- Garantit l'unicité insensible à la casse du nom d'utilisateur
CREATE UNIQUE INDEX uq_security_account_username ON security_account (lower(username));

-- Commentaire de documentation sur la table
COMMENT ON TABLE security_account IS
    'Comptes de sécurité pour la connexion à l''application DESS.
     Distinct de app_user (module people) qui stocke les personnes physiques.';
