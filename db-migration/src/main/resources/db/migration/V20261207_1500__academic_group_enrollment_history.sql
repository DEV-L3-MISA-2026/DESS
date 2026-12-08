-- academic: group enrollment history (entry and exit dates).
-- An enrollment now records when a student leaves a group instead of
-- deleting the row. Past enrollments stay readable while the default list
-- only shows current members (left_at IS NULL).

ALTER TABLE group_enrollment
    ADD COLUMN left_at TIMESTAMPTZ;

-- ============================================================================
-- Règles de gestion relevant de l'application :
--
-- 1. left_at est null tant que l'étudiant appartient au groupe ; il est
--    renseigné quand il quitte le groupe (la ligne n'est pas supprimée).
-- 2. La liste des membres actuels exclut les sortants (left_at IS NULL).
-- 3. L'historique des appartenances passées reste lisible (left_at renseigné).
-- 4. Une même inscription (étudiant + groupe + période) ne peut exister qu'une
--    fois, même après le départ ; un étudiant parti ne peut donc pas se
--    réinscrire dans le même groupe et la même période tant que la ligne
--    existe.
-- ============================================================================
