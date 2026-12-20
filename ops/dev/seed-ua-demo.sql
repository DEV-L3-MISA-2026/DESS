-- Complément démo Université d'Antananarivo (modèle de test).
-- À appliquer après seed-ua-gll1.sql, seed-ua-students.sql et seed-ua-rest.sql.
-- Idempotent, données fictives seulement, aucun mot de passe ici.
BEGIN;

-- Anciens groupes démo rattachés à la vraie feuille du template de test.
UPDATE student_group SET owning_unit_id = 'ua-sciences-info-gl-l1'
WHERE code = 'L1' AND owning_unit_id = 'demo';
UPDATE student_group SET owning_unit_id = 'ua-sciences-info-gl-l2'
WHERE code = 'L2' AND owning_unit_id = 'demo';
UPDATE academic_program SET name = 'Mention Informatique (démo)'
WHERE code = 'DEMO-L';

-- Professeurs fictifs complets, un par grande mention, plus co-enseignants.
INSERT INTO app_user (id, email, last_name, first_name, role, active) VALUES
    (9300001, 'prof.info@dess.local', 'Rakotomalala', 'Hery', 'TEACHER', TRUE),
    (9300002, 'prof.droit@dess.local', 'Rasoa', 'Niry', 'TEACHER', TRUE),
    (9300003, 'prof.eco-gestion@dess.local', 'Andria', 'Mamy', 'TEACHER', TRUE),
    (9300004, 'prof.math-physique@dess.local', 'Rabe', 'Tiana', 'TEACHER', TRUE),
    (9300005, 'prof.medecine@dess.local', 'Randria', 'Voahangy', 'TEACHER', TRUE),
    (9300006, 'prof.lettres@dess.local', 'Ranaivo', 'Sahondra', 'TEACHER', TRUE),
    (9300007, 'prof.ens-espa@dess.local', 'Razafy', 'Jean', 'TEACHER', TRUE),
    (9300008, 'prof.essa@dess.local', 'Ravelo', 'Miora', 'TEACHER', TRUE)
ON CONFLICT (id) DO NOTHING;

INSERT INTO teacher (id, academic_rank) VALUES
    (9300001, 'Maître de conférences (démo)'),
    (9300002, 'Professeur (démo)'),
    (9300003, 'Maître de conférences (démo)'),
    (9300004, 'Professeur (démo)'),
    (9300005, 'Professeur (démo)'),
    (9300006, 'Maître de conférences (démo)'),
    (9300007, 'Maître de conférences (démo)'),
    (9300008, 'Maître de conférences (démo)')
ON CONFLICT (id) DO NOTHING;

-- Offres des anciens cours démo, rattachées aux groupes L1 et L2 corrigés.
INSERT INTO course_offering (id, course_id, academic_period_id)
SELECT '00000000-0000-4000-8000-00000000f001', id, 9001 FROM course WHERE code = 'ALGO101'
ON CONFLICT (id) DO NOTHING;
INSERT INTO course_offering (id, course_id, academic_period_id)
SELECT '00000000-0000-4000-8000-00000000f002', id, 9001 FROM course WHERE code = 'BD201'
ON CONFLICT (id) DO NOTHING;
INSERT INTO course_offering (id, course_id, academic_period_id)
SELECT '00000000-0000-4000-8000-00000000f003', id, 9001 FROM course WHERE code = 'WEB101'
ON CONFLICT (id) DO NOTHING;

INSERT INTO course_offering_group (course_offering_id, group_id, position)
SELECT '00000000-0000-4000-8000-00000000f001', id, 0 FROM student_group WHERE code = 'L1'
ON CONFLICT (course_offering_id, group_id) DO NOTHING;
INSERT INTO course_offering_group (course_offering_id, group_id, position)
SELECT '00000000-0000-4000-8000-00000000f002', id, 0 FROM student_group WHERE code = 'L2'
ON CONFLICT (course_offering_id, group_id) DO NOTHING;
INSERT INTO course_offering_group (course_offering_id, group_id, position)
SELECT '00000000-0000-4000-8000-00000000f003', id, 0 FROM student_group WHERE code = 'L1'
ON CONFLICT (course_offering_id, group_id) DO NOTHING;

-- Offres démo en double : garder l'offre historique du même cours et de la
-- même période, retirer celle créée par ce seed si elle fait doublon.
DELETE FROM course_offering_teacher WHERE course_offering_id IN
  ('00000000-0000-4000-8000-00000000f001',
   '00000000-0000-4000-8000-00000000f002',
   '00000000-0000-4000-8000-00000000f003')
  AND EXISTS (SELECT 1 FROM course_offering mine
              JOIN course_offering other
                ON other.course_id = mine.course_id
               AND other.academic_period_id = mine.academic_period_id
               AND other.id <> mine.id
              WHERE mine.id = course_offering_teacher.course_offering_id);
DELETE FROM course_offering_group WHERE course_offering_id IN
  ('00000000-0000-4000-8000-00000000f001',
   '00000000-0000-4000-8000-00000000f002',
   '00000000-0000-4000-8000-00000000f003')
  AND EXISTS (SELECT 1 FROM course_offering mine
              JOIN course_offering other
                ON other.course_id = mine.course_id
               AND other.academic_period_id = mine.academic_period_id
               AND other.id <> mine.id
              WHERE mine.id = course_offering_group.course_offering_id);
DELETE FROM course_offering mine
WHERE mine.id IN ('00000000-0000-4000-8000-00000000f001',
                  '00000000-0000-4000-8000-00000000f002',
                  '00000000-0000-4000-8000-00000000f003')
  AND EXISTS (SELECT 1 FROM course_offering other
              WHERE other.course_id = mine.course_id
                AND other.academic_period_id = mine.academic_period_id
                AND other.id <> mine.id);

-- Examens anciens sans groupe : rattachés au groupe cohérent.
UPDATE assessment SET student_group_id = (SELECT id FROM student_group WHERE code = 'L1')
WHERE title IN ('Examen Développement web', 'Examen Systèmes L1')
  AND student_group_id IS NULL;

-- Inscriptions programme des étudiants démo anciens, Aina Solo incluse.
INSERT INTO program_enrollment (id, student_id, program_version_id, start_date, end_date, status)
SELECT 9400000 + u.id, u.id, 9902, '2026-09-01', NULL, 'ACTIVE'
FROM app_user u
WHERE u.id BETWEEN 9201 AND 9408 AND u.role = 'STUDENT'
  AND EXISTS (SELECT 1 FROM program_version WHERE id = 9902)
  AND NOT EXISTS (SELECT 1 FROM program_enrollment existing
                  WHERE existing.student_id = u.id
                    AND existing.program_version_id = 9902
                    AND existing.status = 'ACTIVE')
ON CONFLICT (id) DO NOTHING;

-- Inscriptions groupe : L1 pour 9201-9212 et 9401-9408, L2 pour 9301-9312.
INSERT INTO group_enrollment (id, student_id, group_id, academic_period_id, enrolled_at)
SELECT md5('demo-group-' || u.id || '-L1')::uuid, u.id, g.id, 9001, '2026-09-01T00:00:00Z'
FROM app_user u, student_group g
WHERE g.code = 'L1' AND u.role = 'STUDENT'
  AND (u.id BETWEEN 9201 AND 9212 OR u.id BETWEEN 9401 AND 9408)
  AND NOT EXISTS (SELECT 1 FROM group_enrollment existing
                  WHERE existing.student_id = u.id AND existing.group_id = g.id
                    AND existing.academic_period_id = 9001
                    AND existing.left_at IS NULL)
ON CONFLICT (id) DO NOTHING;
INSERT INTO group_enrollment (id, student_id, group_id, academic_period_id, enrolled_at)
SELECT md5('demo-group-' || u.id || '-L2')::uuid, u.id, g.id, 9001, '2026-09-01T00:00:00Z'
FROM app_user u, student_group g
WHERE g.code = 'L2' AND u.role = 'STUDENT' AND u.id BETWEEN 9301 AND 9312
  AND NOT EXISTS (SELECT 1 FROM group_enrollment existing
                  WHERE existing.student_id = u.id AND existing.group_id = g.id
                    AND existing.academic_period_id = 9001
                    AND existing.left_at IS NULL)
ON CONFLICT (id) DO NOTHING;

-- Affectations enseignants : Voary sur Algorithmique et Développement web,
-- co-enseignant info, Jean sur Bases de données, profs UA sur leurs mentions.
INSERT INTO course_offering_teacher (id, course_offering_id, teacher_person_id)
SELECT md5('demo-teacher-' || teacher_id || '-' || offering_id)::uuid,
       offering_id, teacher_id
FROM (
    SELECT o.id AS offering_id, teacher_id
    FROM course_offering o
    JOIN course c ON c.id = o.course_id
    CROSS JOIN LATERAL (SELECT unnest(
        CASE c.code
            WHEN 'ALGO101' THEN ARRAY[9101, 9300001]
            WHEN 'WEB101' THEN ARRAY[9101, 9300001]
            WHEN 'BD201' THEN ARRAY[9102, 9300001]
            ELSE ARRAY[]::bigint[]
        END) AS teacher_id) picked
    WHERE o.academic_period_id = 9001
) mapped
ON CONFLICT DO NOTHING;

INSERT INTO course_offering_teacher (id, course_offering_id, teacher_person_id)
SELECT md5('ua-teacher-' || teacher_id || '-' || offering_id)::uuid, offering_id, teacher_id
FROM (
    SELECT o.id AS offering_id,
           CASE
               WHEN c.code LIKE 'DROIT%' THEN 9300002
               WHEN c.code LIKE 'ECONOMIE%' OR c.code LIKE 'GESTION%' THEN 9300003
               WHEN c.code LIKE 'MATHEMATIQUES%' OR c.code LIKE 'PHYSIQUE%' THEN 9300004
               WHEN c.code LIKE 'MEDECINE%' THEN 9300005
               WHEN c.code LIKE 'LANGUES%' OR c.code LIKE 'HISTOIRE%' THEN 9300006
               WHEN c.code LIKE 'ENS%' OR c.code LIKE 'GENIE%' THEN 9300007
               WHEN c.code LIKE 'AGRICULTURE%' OR c.code LIKE 'ELEVAGE%' THEN 9300008
               WHEN c.code LIKE 'RESEAUX%' OR c.code LIKE 'GENIE_LOGICIEL%' THEN 9300001
               ELSE NULL
           END AS teacher_id
    FROM course_offering o JOIN course c ON c.id = o.course_id
    WHERE o.academic_period_id = 9200001
) mapped
WHERE teacher_id IS NOT NULL
ON CONFLICT DO NOTHING;

-- Voary co-enseigne aussi le Génie Logiciel L1 UA, pour Mes cours multi-mentions.
INSERT INTO course_offering_teacher (id, course_offering_id, teacher_person_id)
SELECT md5('ua-teacher-9101-' || o.id)::uuid, o.id, 9101
FROM course_offering o JOIN course c ON c.id = o.course_id
WHERE c.code IN ('GL-L1-UE1', 'GL-L1-UE2')
ON CONFLICT DO NOTHING;

-- Un examen existant par UE1 UA, lié au groupe et donc à la hiérarchie.
INSERT INTO assessment (id, course_id, title, type, maximum_score, active,
                        duration_minutes, student_group_id)
SELECT md5('ua-assessment-' || c.code)::uuid, c.id,
       'Examen ' || c.title || ' (' || c.code || ')', 'EXAM', 20, TRUE, 120, og.group_id
FROM course c
JOIN course_offering o ON o.course_id = c.id
JOIN course_offering_group og ON og.course_offering_id = o.id
WHERE c.code LIKE '%-UE1' AND o.academic_period_id = 9200001
ON CONFLICT (id) DO NOTHING;

-- Salles démo avec architecture, si absentes.
INSERT INTO room (id, code, name, capacity, active, layout_row_lengths,
                  layout_aisle_after_columns, layout_blocked_seats) VALUES
    ('00000000-0000-4000-8000-00000000f201', 'UA-AMPHI-1', 'Amphi UA démo 1', 57, TRUE, '10,12,12,12,12', '6', '7'),
    ('00000000-0000-4000-8000-00000000f202', 'UA-SALLE-1', 'Salle UA démo 1', 26, TRUE, '6,8,8,6', '3', '7,22')
ON CONFLICT (id) DO NOTHING;

UPDATE room SET capacity = 57, layout_row_lengths = '10,12,12,12,12',
    layout_aisle_after_columns = '6', layout_blocked_seats = '7'
WHERE code = 'UA-AMPHI-1';

-- Sessions actives anciennes sans candidat : candidats éligibles ajoutés.
INSERT INTO exam_session_candidate (session_id, person_id, position)
SELECT s.id, candidate_id, row_number() OVER (PARTITION BY s.id ORDER BY candidate_id) - 1
FROM exam_session s
JOIN assessment a ON a.id = s.assessment_id
JOIN course c ON c.id = a.course_id
CROSS JOIN LATERAL (
    SELECT unnest(CASE WHEN c.code = 'BD201'
                       THEN ARRAY[9301,9302,9303,9304,9305,9306]
                       ELSE ARRAY[9201,9202,9203,9204,9205,9206] END) AS candidate_id
) picked
WHERE s.status = 'ACTIVE'
  AND NOT EXISTS (SELECT 1 FROM exam_session_candidate existing
                  WHERE existing.session_id = s.id)
ON CONFLICT (session_id, person_id) DO NOTHING;

-- Capacité requise des réservations salle alignée sur les candidats.
UPDATE booking_slot slot SET required_capacity = counts.candidates
FROM booking b
JOIN exam_session s ON s.id = b.owner_id
JOIN (SELECT session_id, count(*) AS candidates
      FROM exam_session_candidate GROUP BY session_id) counts
  ON counts.session_id = s.id
WHERE slot.booking_id = b.id AND slot.resource_type = 'ROOM'
  AND b.owner_type = 'EXAM_SESSION' AND s.status = 'ACTIVE';

COMMIT;
