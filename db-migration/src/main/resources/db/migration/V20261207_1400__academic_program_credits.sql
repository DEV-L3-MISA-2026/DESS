-- academic: credits on program versions.
-- A program version declares a credit range (min / max) and references
-- curriculum modules (courses), each with its own credit value. The total
-- credits of a version is the sum of its modules and must stay inside the
-- declared range. The database enforces the local rules (non-negative min,
-- max >= min, positive module credits); the application enforces the total.

ALTER TABLE program_version
    ADD COLUMN min_credits INTEGER NOT NULL DEFAULT 0;

ALTER TABLE program_version
    ADD COLUMN max_credits INTEGER;

ALTER TABLE program_version
    ADD CONSTRAINT ck_program_version_min_credits
        CHECK (min_credits >= 0);

ALTER TABLE program_version
    ADD CONSTRAINT ck_program_version_credits_range
        CHECK (max_credits IS NULL OR max_credits >= min_credits);

CREATE TABLE program_version_module (
    program_version_id BIGINT      NOT NULL REFERENCES program_version (id) ON DELETE CASCADE,
    course_id          UUID        NOT NULL REFERENCES course (id) ON DELETE CASCADE,
    credits            INTEGER     NOT NULL,
    CONSTRAINT pk_program_version_module PRIMARY KEY (program_version_id, course_id),
    CONSTRAINT ck_program_version_module_credits CHECK (credits > 0)
);

CREATE INDEX ix_program_version_module_course
    ON program_version_module (course_id);

-- ============================================================================
-- Règles de gestion relevant de l'application :
--
-- 1. Le total des crédits d'une version est la somme des crédits de ses
--    modules. Il doit respecter le intervalle [min_credits, max_credits]
--    déclaré sur la version (max_credits NULL = pas de plafond).
-- 2. Un module ne peut être ajouté qu'une seule fois à une même version
--    (clé primaire composite).
-- 3. La suppression d'un module qui ferait descendre le total sous
--    min_credits est refusée par l'application.
-- ============================================================================
