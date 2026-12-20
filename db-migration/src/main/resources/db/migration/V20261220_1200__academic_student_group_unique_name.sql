-- Deux groupes d'une même période académique ne peuvent pas porter le même nom,
-- en ignorant les espaces aux extrémités et la casse.
-- Les doublons déjà présents sont renommés avec un suffixe " (2)", " (3)", ... avant
-- de créer la contrainte, sans supprimer de groupe.
DO $$
DECLARE
    duplicate RECORD;
    suffix INTEGER;
    base TEXT;
    candidate TEXT;
    taken BOOLEAN;
BEGIN
    FOR duplicate IN
        SELECT g.id, g.academic_period_id, btrim(g.name) AS base_name
        FROM student_group g
        WHERE EXISTS (
            SELECT 1
            FROM student_group earlier
            WHERE earlier.academic_period_id = g.academic_period_id
              AND lower(btrim(earlier.name)) = lower(btrim(g.name))
              AND (earlier.created_at < g.created_at
                   OR (earlier.created_at = g.created_at AND earlier.id < g.id))
        )
        ORDER BY g.academic_period_id, g.created_at, g.id
    LOOP
        suffix := 2;
        base := left(duplicate.base_name, 185);
        LOOP
            candidate := base || ' (' || suffix || ')';
            SELECT EXISTS (
                SELECT 1
                FROM student_group existing
                WHERE existing.academic_period_id = duplicate.academic_period_id
                  AND lower(btrim(existing.name)) = lower(candidate)
            ) INTO taken;
            EXIT WHEN NOT taken;
            suffix := suffix + 1;
        END LOOP;
        UPDATE student_group SET name = candidate WHERE id = duplicate.id;
    END LOOP;
END $$;

CREATE UNIQUE INDEX uq_student_group_name_period
    ON student_group (academic_period_id, lower(btrim(name)));
