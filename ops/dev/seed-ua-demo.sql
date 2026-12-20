-- Complément démo Université d'Antananarivo (modèle de test).
-- À appliquer après seed-ua-gll1.sql, seed-ua-students.sql et seed-ua-rest.sql.
-- Idempotent, données fictives seulement, aucun mot de passe ici.
BEGIN;

-- Anciens groupes démo rattachés à la vraie feuille du template de test.
UPDATE student_group SET owning_unit_id = 'ua-sciences-info-l1'
WHERE code = 'L1' AND owning_unit_id IN ('demo', 'ua-sciences-info-gl-l1');
UPDATE student_group SET owning_unit_id = 'ua-sciences-info-l2'
WHERE code = 'L2' AND owning_unit_id IN ('demo', 'ua-sciences-info-gl-l2');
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
WHERE c.code IN ('INFO-L1-01', 'INFO-L1-02')
ON CONFLICT DO NOTHING;

-- Un examen existant par premier cours de chaque parcours, lié au groupe.
INSERT INTO assessment (id, course_id, title, type, maximum_score, active,
                        duration_minutes, student_group_id)
SELECT md5('ua-assessment-' || c.code)::uuid, c.id,
       'Examen ' || c.title, 'EXAM', 20, TRUE, 120, og.group_id
FROM course c
JOIN course_offering o ON o.course_id = c.id
JOIN course_offering_group og ON og.course_offering_id = o.id
WHERE c.code LIKE '%-01' AND o.academic_period_id = 9200001
  AND NOT EXISTS (SELECT 1 FROM assessment existing
                  WHERE existing.course_id = c.id
                    AND existing.student_group_id = og.group_id)
ON CONFLICT (id) DO NOTHING;

-- Anciens examens démo renommés avec le cours, sessions existantes gardées.
UPDATE assessment a SET title = 'Examen ' || c.title
FROM course c
WHERE a.course_id = c.id AND a.title LIKE 'Examen %(%-UE1)';

-- Salles démo avec architecture, si absentes, rattachées à une faculté
-- ou une mention : un examen ne propose que les salles de sa branche.
-- UA-AMPHI-1 est à la faculté des Sciences (salle partagée par ses
-- mentions), UA-SALLE-1 et UA-INFO-2 à la mention Informatique, les
-- autres à leur faculté ou mention, donc invisibles pour un examen
-- d'informatique.
INSERT INTO room (id, code, name, capacity, active, layout_row_lengths,
                  layout_aisle_after_columns, layout_blocked_seats,
                  owning_unit_id) VALUES
    ('00000000-0000-4000-8000-00000000f201', 'UA-AMPHI-1', 'Amphi UA démo 1', 57, TRUE, '10,12,12,12,12', '6', '7', 'ua-sciences'),
    ('00000000-0000-4000-8000-00000000f202', 'UA-SALLE-1', 'Salle UA démo 1', 26, TRUE, '6,8,8,6', '3', '7,22', 'ua-sciences-info'),
    ('00000000-0000-4000-8000-00000000f203', 'UA-INFO-2', 'Salle informatique démo 2', 40, TRUE, NULL, NULL, NULL, 'ua-sciences-info'),
    ('00000000-0000-4000-8000-00000000f204', 'UA-DEGS-1', 'Salle DEGS démo 1', 45, TRUE, NULL, NULL, NULL, 'ua-degs-droit'),
    ('00000000-0000-4000-8000-00000000f205', 'UA-MED-1', 'Amphi médecine démo 1', 80, TRUE, NULL, NULL, NULL, 'ua-medecine'),
    ('00000000-0000-4000-8000-00000000f206', 'UA-FLSH-1', 'Salle lettres démo 1', 35, TRUE, NULL, NULL, NULL, 'ua-flsh-langues')
ON CONFLICT (id) DO NOTHING;

UPDATE room SET capacity = 57, layout_row_lengths = '10,12,12,12,12',
    layout_aisle_after_columns = '6', layout_blocked_seats = '7',
    owning_unit_id = 'ua-sciences'
WHERE code = 'UA-AMPHI-1';

UPDATE room SET owning_unit_id = 'ua-sciences-info'
WHERE code IN ('UA-SALLE-1', 'UA-INFO-2');
UPDATE room SET owning_unit_id = 'ua-degs-droit' WHERE code = 'UA-DEGS-1';
UPDATE room SET owning_unit_id = 'ua-medecine' WHERE code = 'UA-MED-1';
UPDATE room SET owning_unit_id = 'ua-flsh-langues' WHERE code = 'UA-FLSH-1';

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

-- UE et ECUE : une UE regroupe plusieurs ECUE, un ECUE a un seul UE.
-- Semestre et crédits sur l'UE, coefficient sur l'ECUE. Idempotent.
INSERT INTO teaching_unit (id, code, title, semester, credits, active)
VALUES
    (md5('ua-ue-' || 'UE-AGRI-L1-S1')::uuid, 'UE-AGRI-L1-S1', 'Agriculture fondamentale (L1)', 1, 6, TRUE),
    (md5('ua-ue-' || 'UE-AGRI-L1-S2')::uuid, 'UE-AGRI-L1-S2', 'Production végétale (L1)', 2, 6, TRUE),
    (md5('ua-ue-' || 'UE-AGRI-L2-S3')::uuid, 'UE-AGRI-L2-S3', 'Agriculture fondamentale (L2)', 3, 6, TRUE),
    (md5('ua-ue-' || 'UE-AGRI-L2-S4')::uuid, 'UE-AGRI-L2-S4', 'Production végétale (L2)', 4, 6, TRUE),
    (md5('ua-ue-' || 'UE-AGRI-L3-S5')::uuid, 'UE-AGRI-L3-S5', 'Agriculture fondamentale (L3)', 5, 6, TRUE),
    (md5('ua-ue-' || 'UE-AGRI-L3-S6')::uuid, 'UE-AGRI-L3-S6', 'Production végétale (L3)', 6, 6, TRUE),
    (md5('ua-ue-' || 'UE-DEV-L3-S5')::uuid, 'UE-DEV-L3-S5', 'Développement logiciel (L3)', 5, 6, TRUE),
    (md5('ua-ue-' || 'UE-DEV-L3-S6')::uuid, 'UE-DEV-L3-S6', 'Projet et professionnalisation (L3)', 6, 6, TRUE),
    (md5('ua-ue-' || 'UE-DEV-M1-S7')::uuid, 'UE-DEV-M1-S7', 'Développement logiciel (M1)', 7, 6, TRUE),
    (md5('ua-ue-' || 'UE-DEV-M1-S8')::uuid, 'UE-DEV-M1-S8', 'Projet et professionnalisation (M1)', 8, 6, TRUE),
    (md5('ua-ue-' || 'UE-DEV-M2-S10')::uuid, 'UE-DEV-M2-S10', 'Projet et professionnalisation (M2)', 10, 6, TRUE),
    (md5('ua-ue-' || 'UE-DEV-M2-S9')::uuid, 'UE-DEV-M2-S9', 'Développement logiciel (M2)', 9, 6, TRUE),
    (md5('ua-ue-' || 'UE-DROIT-PRIVE-L1-S1')::uuid, 'UE-DROIT-PRIVE-L1-S1', 'Droit privé fondamental (L1)', 1, 6, TRUE),
    (md5('ua-ue-' || 'UE-DROIT-PRIVE-L1-S2')::uuid, 'UE-DROIT-PRIVE-L1-S2', 'Personnes et famille (L1)', 2, 6, TRUE),
    (md5('ua-ue-' || 'UE-DROIT-PRIVE-L2-S3')::uuid, 'UE-DROIT-PRIVE-L2-S3', 'Droit privé fondamental (L2)', 3, 6, TRUE),
    (md5('ua-ue-' || 'UE-DROIT-PRIVE-L2-S4')::uuid, 'UE-DROIT-PRIVE-L2-S4', 'Personnes et famille (L2)', 4, 6, TRUE),
    (md5('ua-ue-' || 'UE-DROIT-PRIVE-L3-S5')::uuid, 'UE-DROIT-PRIVE-L3-S5', 'Droit privé fondamental (L3)', 5, 6, TRUE),
    (md5('ua-ue-' || 'UE-DROIT-PRIVE-L3-S6')::uuid, 'UE-DROIT-PRIVE-L3-S6', 'Personnes et famille (L3)', 6, 6, TRUE),
    (md5('ua-ue-' || 'UE-DROIT-PUBLIC-L1-S1')::uuid, 'UE-DROIT-PUBLIC-L1-S1', 'Droit public fondamental (L1)', 1, 6, TRUE),
    (md5('ua-ue-' || 'UE-DROIT-PUBLIC-L1-S2')::uuid, 'UE-DROIT-PUBLIC-L1-S2', 'Institutions et État (L1)', 2, 6, TRUE),
    (md5('ua-ue-' || 'UE-DROIT-PUBLIC-L2-S3')::uuid, 'UE-DROIT-PUBLIC-L2-S3', 'Droit public fondamental (L2)', 3, 6, TRUE),
    (md5('ua-ue-' || 'UE-DROIT-PUBLIC-L2-S4')::uuid, 'UE-DROIT-PUBLIC-L2-S4', 'Institutions et État (L2)', 4, 6, TRUE),
    (md5('ua-ue-' || 'UE-DROIT-PUBLIC-L3-S5')::uuid, 'UE-DROIT-PUBLIC-L3-S5', 'Droit public fondamental (L3)', 5, 6, TRUE),
    (md5('ua-ue-' || 'UE-DROIT-PUBLIC-L3-S6')::uuid, 'UE-DROIT-PUBLIC-L3-S6', 'Institutions et État (L3)', 6, 6, TRUE),
    (md5('ua-ue-' || 'UE-ECO-L1-S1')::uuid, 'UE-ECO-L1-S1', 'Économie fondamentale (L1)', 1, 6, TRUE),
    (md5('ua-ue-' || 'UE-ECO-L1-S2')::uuid, 'UE-ECO-L1-S2', 'Analyse économique (L1)', 2, 6, TRUE),
    (md5('ua-ue-' || 'UE-ECO-L2-S3')::uuid, 'UE-ECO-L2-S3', 'Économie fondamentale (L2)', 3, 6, TRUE),
    (md5('ua-ue-' || 'UE-ECO-L2-S4')::uuid, 'UE-ECO-L2-S4', 'Analyse économique (L2)', 4, 6, TRUE),
    (md5('ua-ue-' || 'UE-ECO-L3-S5')::uuid, 'UE-ECO-L3-S5', 'Économie fondamentale (L3)', 5, 6, TRUE),
    (md5('ua-ue-' || 'UE-ECO-L3-S6')::uuid, 'UE-ECO-L3-S6', 'Analyse économique (L3)', 6, 6, TRUE),
    (md5('ua-ue-' || 'UE-ELEVAGE-L1-S1')::uuid, 'UE-ELEVAGE-L1-S1', 'Élevage fondamental (L1)', 1, 6, TRUE),
    (md5('ua-ue-' || 'UE-ELEVAGE-L1-S2')::uuid, 'UE-ELEVAGE-L1-S2', 'Production animale (L1)', 2, 6, TRUE),
    (md5('ua-ue-' || 'UE-ELEVAGE-L2-S3')::uuid, 'UE-ELEVAGE-L2-S3', 'Élevage fondamental (L2)', 3, 6, TRUE),
    (md5('ua-ue-' || 'UE-ELEVAGE-L2-S4')::uuid, 'UE-ELEVAGE-L2-S4', 'Production animale (L2)', 4, 6, TRUE),
    (md5('ua-ue-' || 'UE-ELEVAGE-L3-S5')::uuid, 'UE-ELEVAGE-L3-S5', 'Élevage fondamental (L3)', 5, 6, TRUE),
    (md5('ua-ue-' || 'UE-ELEVAGE-L3-S6')::uuid, 'UE-ELEVAGE-L3-S6', 'Production animale (L3)', 6, 6, TRUE),
    (md5('ua-ue-' || 'UE-ENS-MATH-L1-S1')::uuid, 'UE-ENS-MATH-L1-S1', 'Mathématiques pour enseigner (L1)', 1, 6, TRUE),
    (md5('ua-ue-' || 'UE-ENS-MATH-L1-S2')::uuid, 'UE-ENS-MATH-L1-S2', 'Didactique et géométrie (L1)', 2, 6, TRUE),
    (md5('ua-ue-' || 'UE-ENS-MATH-L2-S3')::uuid, 'UE-ENS-MATH-L2-S3', 'Mathématiques pour enseigner (L2)', 3, 6, TRUE),
    (md5('ua-ue-' || 'UE-ENS-MATH-L2-S4')::uuid, 'UE-ENS-MATH-L2-S4', 'Didactique et géométrie (L2)', 4, 6, TRUE),
    (md5('ua-ue-' || 'UE-ENS-MATH-L3-S5')::uuid, 'UE-ENS-MATH-L3-S5', 'Mathématiques pour enseigner (L3)', 5, 6, TRUE),
    (md5('ua-ue-' || 'UE-ENS-MATH-L3-S6')::uuid, 'UE-ENS-MATH-L3-S6', 'Didactique et géométrie (L3)', 6, 6, TRUE),
    (md5('ua-ue-' || 'UE-GC-L1-S1')::uuid, 'UE-GC-L1-S1', 'Génie civil fondamental (L1)', 1, 6, TRUE),
    (md5('ua-ue-' || 'UE-GC-L1-S2')::uuid, 'UE-GC-L1-S2', 'Construction et terrain (L1)', 2, 6, TRUE),
    (md5('ua-ue-' || 'UE-GC-L2-S3')::uuid, 'UE-GC-L2-S3', 'Génie civil fondamental (L2)', 3, 6, TRUE),
    (md5('ua-ue-' || 'UE-GC-L2-S4')::uuid, 'UE-GC-L2-S4', 'Construction et terrain (L2)', 4, 6, TRUE),
    (md5('ua-ue-' || 'UE-GC-L3-S5')::uuid, 'UE-GC-L3-S5', 'Génie civil fondamental (L3)', 5, 6, TRUE),
    (md5('ua-ue-' || 'UE-GC-L3-S6')::uuid, 'UE-GC-L3-S6', 'Construction et terrain (L3)', 6, 6, TRUE),
    (md5('ua-ue-' || 'UE-GE-L1-S1')::uuid, 'UE-GE-L1-S1', 'Génie électrique fondamental (L1)', 1, 6, TRUE),
    (md5('ua-ue-' || 'UE-GE-L1-S2')::uuid, 'UE-GE-L1-S2', 'Systèmes électriques (L1)', 2, 6, TRUE),
    (md5('ua-ue-' || 'UE-GE-L2-S3')::uuid, 'UE-GE-L2-S3', 'Génie électrique fondamental (L2)', 3, 6, TRUE),
    (md5('ua-ue-' || 'UE-GE-L2-S4')::uuid, 'UE-GE-L2-S4', 'Systèmes électriques (L2)', 4, 6, TRUE),
    (md5('ua-ue-' || 'UE-GE-L3-S5')::uuid, 'UE-GE-L3-S5', 'Génie électrique fondamental (L3)', 5, 6, TRUE),
    (md5('ua-ue-' || 'UE-GE-L3-S6')::uuid, 'UE-GE-L3-S6', 'Systèmes électriques (L3)', 6, 6, TRUE),
    (md5('ua-ue-' || 'UE-GESTION-L1-S1')::uuid, 'UE-GESTION-L1-S1', 'Gestion des organisations (L1)', 1, 6, TRUE),
    (md5('ua-ue-' || 'UE-GESTION-L1-S2')::uuid, 'UE-GESTION-L1-S2', 'Outils de gestion (L1)', 2, 6, TRUE),
    (md5('ua-ue-' || 'UE-GESTION-L2-S3')::uuid, 'UE-GESTION-L2-S3', 'Gestion des organisations (L2)', 3, 6, TRUE),
    (md5('ua-ue-' || 'UE-GESTION-L2-S4')::uuid, 'UE-GESTION-L2-S4', 'Outils de gestion (L2)', 4, 6, TRUE),
    (md5('ua-ue-' || 'UE-GESTION-L3-S5')::uuid, 'UE-GESTION-L3-S5', 'Gestion des organisations (L3)', 5, 6, TRUE),
    (md5('ua-ue-' || 'UE-GESTION-L3-S6')::uuid, 'UE-GESTION-L3-S6', 'Outils de gestion (L3)', 6, 6, TRUE),
    (md5('ua-ue-' || 'UE-HISTOIRE-L1-S1')::uuid, 'UE-HISTOIRE-L1-S1', 'Histoire et sociétés (L1)', 1, 6, TRUE),
    (md5('ua-ue-' || 'UE-HISTOIRE-L1-S2')::uuid, 'UE-HISTOIRE-L1-S2', 'Méthodes de l''historien (L1)', 2, 6, TRUE),
    (md5('ua-ue-' || 'UE-HISTOIRE-L2-S3')::uuid, 'UE-HISTOIRE-L2-S3', 'Histoire et sociétés (L2)', 3, 6, TRUE),
    (md5('ua-ue-' || 'UE-HISTOIRE-L2-S4')::uuid, 'UE-HISTOIRE-L2-S4', 'Méthodes de l''historien (L2)', 4, 6, TRUE),
    (md5('ua-ue-' || 'UE-HISTOIRE-L3-S5')::uuid, 'UE-HISTOIRE-L3-S5', 'Histoire et sociétés (L3)', 5, 6, TRUE),
    (md5('ua-ue-' || 'UE-HISTOIRE-L3-S6')::uuid, 'UE-HISTOIRE-L3-S6', 'Méthodes de l''historien (L3)', 6, 6, TRUE),
    (md5('ua-ue-' || 'UE-INFO-L1-S1')::uuid, 'UE-INFO-L1-S1', 'Fondamentaux de l''informatique (L1)', 1, 6, TRUE),
    (md5('ua-ue-' || 'UE-INFO-L1-S2')::uuid, 'UE-INFO-L1-S2', 'Outils et communication (L1)', 2, 6, TRUE),
    (md5('ua-ue-' || 'UE-INFO-L2-S3')::uuid, 'UE-INFO-L2-S3', 'Fondamentaux de l''informatique (L2)', 3, 6, TRUE),
    (md5('ua-ue-' || 'UE-INFO-L2-S4')::uuid, 'UE-INFO-L2-S4', 'Outils et communication (L2)', 4, 6, TRUE),
    (md5('ua-ue-' || 'UE-LANGUES-L1-S1')::uuid, 'UE-LANGUES-L1-S1', 'Langues et littératures (L1)', 1, 6, TRUE),
    (md5('ua-ue-' || 'UE-LANGUES-L1-S2')::uuid, 'UE-LANGUES-L1-S2', 'Expression et traduction (L1)', 2, 6, TRUE),
    (md5('ua-ue-' || 'UE-LANGUES-L2-S3')::uuid, 'UE-LANGUES-L2-S3', 'Langues et littératures (L2)', 3, 6, TRUE),
    (md5('ua-ue-' || 'UE-LANGUES-L2-S4')::uuid, 'UE-LANGUES-L2-S4', 'Expression et traduction (L2)', 4, 6, TRUE),
    (md5('ua-ue-' || 'UE-LANGUES-L3-S5')::uuid, 'UE-LANGUES-L3-S5', 'Langues et littératures (L3)', 5, 6, TRUE),
    (md5('ua-ue-' || 'UE-LANGUES-L3-S6')::uuid, 'UE-LANGUES-L3-S6', 'Expression et traduction (L3)', 6, 6, TRUE),
    (md5('ua-ue-' || 'UE-MATH-L1-S1')::uuid, 'UE-MATH-L1-S1', 'Mathématiques fondamentales (L1)', 1, 6, TRUE),
    (md5('ua-ue-' || 'UE-MATH-L1-S2')::uuid, 'UE-MATH-L1-S2', 'Méthodes mathématiques (L1)', 2, 6, TRUE),
    (md5('ua-ue-' || 'UE-MATH-L2-S3')::uuid, 'UE-MATH-L2-S3', 'Mathématiques fondamentales (L2)', 3, 6, TRUE),
    (md5('ua-ue-' || 'UE-MATH-L2-S4')::uuid, 'UE-MATH-L2-S4', 'Méthodes mathématiques (L2)', 4, 6, TRUE),
    (md5('ua-ue-' || 'UE-MATH-L3-S5')::uuid, 'UE-MATH-L3-S5', 'Mathématiques fondamentales (L3)', 5, 6, TRUE),
    (md5('ua-ue-' || 'UE-MATH-L3-S6')::uuid, 'UE-MATH-L3-S6', 'Méthodes mathématiques (L3)', 6, 6, TRUE),
    (md5('ua-ue-' || 'UE-MED-A1-S1')::uuid, 'UE-MED-A1-S1', 'Sciences médicales fondamentales (A1)', 1, 6, TRUE),
    (md5('ua-ue-' || 'UE-MED-A1-S2')::uuid, 'UE-MED-A1-S2', 'Corps humain et santé (A1)', 2, 6, TRUE),
    (md5('ua-ue-' || 'UE-MED-A2-S3')::uuid, 'UE-MED-A2-S3', 'Sciences médicales fondamentales (A2)', 3, 6, TRUE),
    (md5('ua-ue-' || 'UE-MED-A2-S4')::uuid, 'UE-MED-A2-S4', 'Corps humain et santé (A2)', 4, 6, TRUE),
    (md5('ua-ue-' || 'UE-MED-A3-S5')::uuid, 'UE-MED-A3-S5', 'Sciences médicales fondamentales (A3)', 5, 6, TRUE),
    (md5('ua-ue-' || 'UE-MED-A3-S6')::uuid, 'UE-MED-A3-S6', 'Corps humain et santé (A3)', 6, 6, TRUE),
    (md5('ua-ue-' || 'UE-MED-A4-S7')::uuid, 'UE-MED-A4-S7', 'Sciences médicales fondamentales (A4)', 7, 6, TRUE),
    (md5('ua-ue-' || 'UE-MED-A4-S8')::uuid, 'UE-MED-A4-S8', 'Corps humain et santé (A4)', 8, 6, TRUE),
    (md5('ua-ue-' || 'UE-MED-A5-S10')::uuid, 'UE-MED-A5-S10', 'Corps humain et santé (A5)', 10, 6, TRUE),
    (md5('ua-ue-' || 'UE-MED-A5-S9')::uuid, 'UE-MED-A5-S9', 'Sciences médicales fondamentales (A5)', 9, 6, TRUE),
    (md5('ua-ue-' || 'UE-PHYSIQUE-L1-S1')::uuid, 'UE-PHYSIQUE-L1-S1', 'Physique fondamentale (L1)', 1, 6, TRUE),
    (md5('ua-ue-' || 'UE-PHYSIQUE-L1-S2')::uuid, 'UE-PHYSIQUE-L1-S2', 'Mesures et optique (L1)', 2, 6, TRUE),
    (md5('ua-ue-' || 'UE-PHYSIQUE-L2-S3')::uuid, 'UE-PHYSIQUE-L2-S3', 'Physique fondamentale (L2)', 3, 6, TRUE),
    (md5('ua-ue-' || 'UE-PHYSIQUE-L2-S4')::uuid, 'UE-PHYSIQUE-L2-S4', 'Mesures et optique (L2)', 4, 6, TRUE),
    (md5('ua-ue-' || 'UE-PHYSIQUE-L3-S5')::uuid, 'UE-PHYSIQUE-L3-S5', 'Physique fondamentale (L3)', 5, 6, TRUE),
    (md5('ua-ue-' || 'UE-PHYSIQUE-L3-S6')::uuid, 'UE-PHYSIQUE-L3-S6', 'Mesures et optique (L3)', 6, 6, TRUE),
    (md5('ua-ue-' || 'UE-RES-L3-S5')::uuid, 'UE-RES-L3-S5', 'Réseaux et systèmes (L3)', 5, 6, TRUE),
    (md5('ua-ue-' || 'UE-RES-L3-S6')::uuid, 'UE-RES-L3-S6', 'Projet réseaux (L3)', 6, 6, TRUE)
ON CONFLICT (id) DO UPDATE SET code = EXCLUDED.code, title = EXCLUDED.title,
    semester = EXCLUDED.semester, credits = EXCLUDED.credits;

UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-AGRI-L1-S1')::uuid, coefficient = 2 WHERE code = 'AGRI-L1-01';
UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-AGRI-L1-S1')::uuid, coefficient = 2 WHERE code = 'AGRI-L1-02';
UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-AGRI-L1-S2')::uuid, coefficient = 1 WHERE code = 'AGRI-L1-03';
UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-AGRI-L2-S3')::uuid, coefficient = 2 WHERE code = 'AGRI-L2-01';
UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-AGRI-L2-S3')::uuid, coefficient = 2 WHERE code = 'AGRI-L2-02';
UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-AGRI-L2-S4')::uuid, coefficient = 1 WHERE code = 'AGRI-L2-03';
UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-AGRI-L3-S5')::uuid, coefficient = 2 WHERE code = 'AGRI-L3-01';
UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-AGRI-L3-S5')::uuid, coefficient = 2 WHERE code = 'AGRI-L3-02';
UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-AGRI-L3-S6')::uuid, coefficient = 1 WHERE code = 'AGRI-L3-03';
UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-DEV-L3-S5')::uuid, coefficient = 2 WHERE code = 'DEV-L3-01';
UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-DEV-L3-S5')::uuid, coefficient = 2 WHERE code = 'DEV-L3-02';
UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-DEV-L3-S6')::uuid, coefficient = 1 WHERE code = 'DEV-L3-03';
UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-DEV-M1-S7')::uuid, coefficient = 2 WHERE code = 'DEV-M1-01';
UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-DEV-M1-S7')::uuid, coefficient = 2 WHERE code = 'DEV-M1-02';
UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-DEV-M1-S8')::uuid, coefficient = 1 WHERE code = 'DEV-M1-03';
UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-DEV-M2-S9')::uuid, coefficient = 2 WHERE code = 'DEV-M2-01';
UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-DEV-M2-S9')::uuid, coefficient = 2 WHERE code = 'DEV-M2-02';
UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-DEV-M2-S10')::uuid, coefficient = 1 WHERE code = 'DEV-M2-03';
UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-DROIT-PRIVE-L1-S1')::uuid, coefficient = 2 WHERE code = 'DROIT-PRIVE-L1-01';
UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-DROIT-PRIVE-L1-S1')::uuid, coefficient = 2 WHERE code = 'DROIT-PRIVE-L1-02';
UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-DROIT-PRIVE-L1-S2')::uuid, coefficient = 1 WHERE code = 'DROIT-PRIVE-L1-03';
UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-DROIT-PRIVE-L2-S3')::uuid, coefficient = 2 WHERE code = 'DROIT-PRIVE-L2-01';
UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-DROIT-PRIVE-L2-S3')::uuid, coefficient = 2 WHERE code = 'DROIT-PRIVE-L2-02';
UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-DROIT-PRIVE-L2-S4')::uuid, coefficient = 1 WHERE code = 'DROIT-PRIVE-L2-03';
UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-DROIT-PRIVE-L3-S5')::uuid, coefficient = 2 WHERE code = 'DROIT-PRIVE-L3-01';
UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-DROIT-PRIVE-L3-S5')::uuid, coefficient = 2 WHERE code = 'DROIT-PRIVE-L3-02';
UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-DROIT-PRIVE-L3-S6')::uuid, coefficient = 1 WHERE code = 'DROIT-PRIVE-L3-03';
UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-DROIT-PUBLIC-L1-S1')::uuid, coefficient = 2 WHERE code = 'DROIT-PUBLIC-L1-01';
UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-DROIT-PUBLIC-L1-S1')::uuid, coefficient = 2 WHERE code = 'DROIT-PUBLIC-L1-02';
UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-DROIT-PUBLIC-L1-S2')::uuid, coefficient = 1 WHERE code = 'DROIT-PUBLIC-L1-03';
UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-DROIT-PUBLIC-L2-S3')::uuid, coefficient = 2 WHERE code = 'DROIT-PUBLIC-L2-01';
UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-DROIT-PUBLIC-L2-S3')::uuid, coefficient = 2 WHERE code = 'DROIT-PUBLIC-L2-02';
UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-DROIT-PUBLIC-L2-S4')::uuid, coefficient = 1 WHERE code = 'DROIT-PUBLIC-L2-03';
UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-DROIT-PUBLIC-L3-S5')::uuid, coefficient = 2 WHERE code = 'DROIT-PUBLIC-L3-01';
UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-DROIT-PUBLIC-L3-S5')::uuid, coefficient = 2 WHERE code = 'DROIT-PUBLIC-L3-02';
UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-DROIT-PUBLIC-L3-S6')::uuid, coefficient = 1 WHERE code = 'DROIT-PUBLIC-L3-03';
UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-ECO-L1-S1')::uuid, coefficient = 2 WHERE code = 'ECO-L1-01';
UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-ECO-L1-S1')::uuid, coefficient = 2 WHERE code = 'ECO-L1-02';
UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-ECO-L1-S2')::uuid, coefficient = 1 WHERE code = 'ECO-L1-03';
UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-ECO-L2-S3')::uuid, coefficient = 2 WHERE code = 'ECO-L2-01';
UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-ECO-L2-S3')::uuid, coefficient = 2 WHERE code = 'ECO-L2-02';
UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-ECO-L2-S4')::uuid, coefficient = 1 WHERE code = 'ECO-L2-03';
UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-ECO-L3-S5')::uuid, coefficient = 2 WHERE code = 'ECO-L3-01';
UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-ECO-L3-S5')::uuid, coefficient = 2 WHERE code = 'ECO-L3-02';
UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-ECO-L3-S6')::uuid, coefficient = 1 WHERE code = 'ECO-L3-03';
UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-ELEVAGE-L1-S1')::uuid, coefficient = 2 WHERE code = 'ELEVAGE-L1-01';
UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-ELEVAGE-L1-S1')::uuid, coefficient = 2 WHERE code = 'ELEVAGE-L1-02';
UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-ELEVAGE-L1-S2')::uuid, coefficient = 1 WHERE code = 'ELEVAGE-L1-03';
UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-ELEVAGE-L2-S3')::uuid, coefficient = 2 WHERE code = 'ELEVAGE-L2-01';
UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-ELEVAGE-L2-S3')::uuid, coefficient = 2 WHERE code = 'ELEVAGE-L2-02';
UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-ELEVAGE-L2-S4')::uuid, coefficient = 1 WHERE code = 'ELEVAGE-L2-03';
UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-ELEVAGE-L3-S5')::uuid, coefficient = 2 WHERE code = 'ELEVAGE-L3-01';
UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-ELEVAGE-L3-S5')::uuid, coefficient = 2 WHERE code = 'ELEVAGE-L3-02';
UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-ELEVAGE-L3-S6')::uuid, coefficient = 1 WHERE code = 'ELEVAGE-L3-03';
UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-ENS-MATH-L1-S1')::uuid, coefficient = 2 WHERE code = 'ENS-MATH-L1-01';
UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-ENS-MATH-L1-S1')::uuid, coefficient = 2 WHERE code = 'ENS-MATH-L1-02';
UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-ENS-MATH-L1-S2')::uuid, coefficient = 1 WHERE code = 'ENS-MATH-L1-03';
UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-ENS-MATH-L2-S3')::uuid, coefficient = 2 WHERE code = 'ENS-MATH-L2-01';
UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-ENS-MATH-L2-S3')::uuid, coefficient = 2 WHERE code = 'ENS-MATH-L2-02';
UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-ENS-MATH-L2-S4')::uuid, coefficient = 1 WHERE code = 'ENS-MATH-L2-03';
UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-ENS-MATH-L3-S5')::uuid, coefficient = 2 WHERE code = 'ENS-MATH-L3-01';
UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-ENS-MATH-L3-S5')::uuid, coefficient = 2 WHERE code = 'ENS-MATH-L3-02';
UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-ENS-MATH-L3-S6')::uuid, coefficient = 1 WHERE code = 'ENS-MATH-L3-03';
UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-GC-L1-S1')::uuid, coefficient = 2 WHERE code = 'GC-L1-01';
UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-GC-L1-S1')::uuid, coefficient = 2 WHERE code = 'GC-L1-02';
UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-GC-L1-S2')::uuid, coefficient = 1 WHERE code = 'GC-L1-03';
UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-GC-L2-S3')::uuid, coefficient = 2 WHERE code = 'GC-L2-01';
UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-GC-L2-S3')::uuid, coefficient = 2 WHERE code = 'GC-L2-02';
UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-GC-L2-S4')::uuid, coefficient = 1 WHERE code = 'GC-L2-03';
UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-GC-L3-S5')::uuid, coefficient = 2 WHERE code = 'GC-L3-01';
UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-GC-L3-S5')::uuid, coefficient = 2 WHERE code = 'GC-L3-02';
UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-GC-L3-S6')::uuid, coefficient = 1 WHERE code = 'GC-L3-03';
UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-GE-L1-S1')::uuid, coefficient = 2 WHERE code = 'GE-L1-01';
UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-GE-L1-S1')::uuid, coefficient = 2 WHERE code = 'GE-L1-02';
UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-GE-L1-S2')::uuid, coefficient = 1 WHERE code = 'GE-L1-03';
UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-GE-L2-S3')::uuid, coefficient = 2 WHERE code = 'GE-L2-01';
UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-GE-L2-S3')::uuid, coefficient = 2 WHERE code = 'GE-L2-02';
UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-GE-L2-S4')::uuid, coefficient = 1 WHERE code = 'GE-L2-03';
UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-GE-L3-S5')::uuid, coefficient = 2 WHERE code = 'GE-L3-01';
UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-GE-L3-S5')::uuid, coefficient = 2 WHERE code = 'GE-L3-02';
UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-GE-L3-S6')::uuid, coefficient = 1 WHERE code = 'GE-L3-03';
UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-GESTION-L1-S1')::uuid, coefficient = 2 WHERE code = 'GESTION-L1-01';
UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-GESTION-L1-S1')::uuid, coefficient = 2 WHERE code = 'GESTION-L1-02';
UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-GESTION-L1-S2')::uuid, coefficient = 1 WHERE code = 'GESTION-L1-03';
UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-GESTION-L2-S3')::uuid, coefficient = 2 WHERE code = 'GESTION-L2-01';
UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-GESTION-L2-S3')::uuid, coefficient = 2 WHERE code = 'GESTION-L2-02';
UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-GESTION-L2-S4')::uuid, coefficient = 1 WHERE code = 'GESTION-L2-03';
UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-GESTION-L3-S5')::uuid, coefficient = 2 WHERE code = 'GESTION-L3-01';
UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-GESTION-L3-S5')::uuid, coefficient = 2 WHERE code = 'GESTION-L3-02';
UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-GESTION-L3-S6')::uuid, coefficient = 1 WHERE code = 'GESTION-L3-03';
UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-HISTOIRE-L1-S1')::uuid, coefficient = 2 WHERE code = 'HISTOIRE-L1-01';
UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-HISTOIRE-L1-S1')::uuid, coefficient = 2 WHERE code = 'HISTOIRE-L1-02';
UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-HISTOIRE-L1-S2')::uuid, coefficient = 1 WHERE code = 'HISTOIRE-L1-03';
UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-HISTOIRE-L2-S3')::uuid, coefficient = 2 WHERE code = 'HISTOIRE-L2-01';
UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-HISTOIRE-L2-S3')::uuid, coefficient = 2 WHERE code = 'HISTOIRE-L2-02';
UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-HISTOIRE-L2-S4')::uuid, coefficient = 1 WHERE code = 'HISTOIRE-L2-03';
UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-HISTOIRE-L3-S5')::uuid, coefficient = 2 WHERE code = 'HISTOIRE-L3-01';
UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-HISTOIRE-L3-S5')::uuid, coefficient = 2 WHERE code = 'HISTOIRE-L3-02';
UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-HISTOIRE-L3-S6')::uuid, coefficient = 1 WHERE code = 'HISTOIRE-L3-03';
UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-INFO-L1-S1')::uuid, coefficient = 2 WHERE code = 'INFO-L1-01';
UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-INFO-L1-S1')::uuid, coefficient = 2 WHERE code = 'INFO-L1-02';
UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-INFO-L1-S2')::uuid, coefficient = 1 WHERE code = 'INFO-L1-03';
UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-INFO-L1-S1')::uuid, coefficient = 2 WHERE code = 'INFO-L1-11';
UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-INFO-L1-S1')::uuid, coefficient = 2 WHERE code = 'INFO-L1-12';
UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-INFO-L1-S2')::uuid, coefficient = 1 WHERE code = 'INFO-L1-13';
UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-INFO-L2-S3')::uuid, coefficient = 2 WHERE code = 'INFO-L2-01';
UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-INFO-L2-S3')::uuid, coefficient = 2 WHERE code = 'INFO-L2-02';
UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-INFO-L2-S4')::uuid, coefficient = 1 WHERE code = 'INFO-L2-03';
UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-INFO-L2-S3')::uuid, coefficient = 2 WHERE code = 'INFO-L2-11';
UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-INFO-L2-S3')::uuid, coefficient = 2 WHERE code = 'INFO-L2-12';
UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-INFO-L2-S4')::uuid, coefficient = 1 WHERE code = 'INFO-L2-13';
UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-LANGUES-L1-S1')::uuid, coefficient = 2 WHERE code = 'LANGUES-L1-01';
UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-LANGUES-L1-S1')::uuid, coefficient = 2 WHERE code = 'LANGUES-L1-02';
UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-LANGUES-L1-S2')::uuid, coefficient = 1 WHERE code = 'LANGUES-L1-03';
UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-LANGUES-L2-S3')::uuid, coefficient = 2 WHERE code = 'LANGUES-L2-01';
UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-LANGUES-L2-S3')::uuid, coefficient = 2 WHERE code = 'LANGUES-L2-02';
UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-LANGUES-L2-S4')::uuid, coefficient = 1 WHERE code = 'LANGUES-L2-03';
UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-LANGUES-L3-S5')::uuid, coefficient = 2 WHERE code = 'LANGUES-L3-01';
UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-LANGUES-L3-S5')::uuid, coefficient = 2 WHERE code = 'LANGUES-L3-02';
UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-LANGUES-L3-S6')::uuid, coefficient = 1 WHERE code = 'LANGUES-L3-03';
UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-MATH-L1-S1')::uuid, coefficient = 2 WHERE code = 'MATH-L1-01';
UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-MATH-L1-S1')::uuid, coefficient = 2 WHERE code = 'MATH-L1-02';
UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-MATH-L1-S2')::uuid, coefficient = 1 WHERE code = 'MATH-L1-03';
UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-MATH-L2-S3')::uuid, coefficient = 2 WHERE code = 'MATH-L2-01';
UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-MATH-L2-S3')::uuid, coefficient = 2 WHERE code = 'MATH-L2-02';
UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-MATH-L2-S4')::uuid, coefficient = 1 WHERE code = 'MATH-L2-03';
UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-MATH-L3-S5')::uuid, coefficient = 2 WHERE code = 'MATH-L3-01';
UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-MATH-L3-S5')::uuid, coefficient = 2 WHERE code = 'MATH-L3-02';
UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-MATH-L3-S6')::uuid, coefficient = 1 WHERE code = 'MATH-L3-03';
UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-MED-A1-S1')::uuid, coefficient = 2 WHERE code = 'MED-A1-01';
UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-MED-A1-S1')::uuid, coefficient = 2 WHERE code = 'MED-A1-02';
UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-MED-A1-S2')::uuid, coefficient = 1 WHERE code = 'MED-A1-03';
UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-MED-A2-S3')::uuid, coefficient = 2 WHERE code = 'MED-A2-01';
UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-MED-A2-S3')::uuid, coefficient = 2 WHERE code = 'MED-A2-02';
UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-MED-A2-S4')::uuid, coefficient = 1 WHERE code = 'MED-A2-03';
UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-MED-A3-S5')::uuid, coefficient = 2 WHERE code = 'MED-A3-01';
UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-MED-A3-S5')::uuid, coefficient = 2 WHERE code = 'MED-A3-02';
UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-MED-A3-S6')::uuid, coefficient = 1 WHERE code = 'MED-A3-03';
UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-MED-A4-S7')::uuid, coefficient = 2 WHERE code = 'MED-A4-01';
UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-MED-A4-S7')::uuid, coefficient = 2 WHERE code = 'MED-A4-02';
UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-MED-A4-S8')::uuid, coefficient = 1 WHERE code = 'MED-A4-03';
UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-MED-A5-S9')::uuid, coefficient = 2 WHERE code = 'MED-A5-01';
UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-MED-A5-S9')::uuid, coefficient = 2 WHERE code = 'MED-A5-02';
UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-MED-A5-S10')::uuid, coefficient = 1 WHERE code = 'MED-A5-03';
UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-PHYSIQUE-L1-S1')::uuid, coefficient = 2 WHERE code = 'PHYSIQUE-L1-01';
UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-PHYSIQUE-L1-S1')::uuid, coefficient = 2 WHERE code = 'PHYSIQUE-L1-02';
UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-PHYSIQUE-L1-S2')::uuid, coefficient = 1 WHERE code = 'PHYSIQUE-L1-03';
UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-PHYSIQUE-L2-S3')::uuid, coefficient = 2 WHERE code = 'PHYSIQUE-L2-01';
UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-PHYSIQUE-L2-S3')::uuid, coefficient = 2 WHERE code = 'PHYSIQUE-L2-02';
UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-PHYSIQUE-L2-S4')::uuid, coefficient = 1 WHERE code = 'PHYSIQUE-L2-03';
UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-PHYSIQUE-L3-S5')::uuid, coefficient = 2 WHERE code = 'PHYSIQUE-L3-01';
UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-PHYSIQUE-L3-S5')::uuid, coefficient = 2 WHERE code = 'PHYSIQUE-L3-02';
UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-PHYSIQUE-L3-S6')::uuid, coefficient = 1 WHERE code = 'PHYSIQUE-L3-03';
UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-RES-L3-S5')::uuid, coefficient = 2 WHERE code = 'RES-L3-01';
UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-RES-L3-S5')::uuid, coefficient = 2 WHERE code = 'RES-L3-02';
UPDATE course SET teaching_unit_id = md5('ua-ue-' || 'UE-RES-L3-S6')::uuid, coefficient = 1 WHERE code = 'RES-L3-03';

-- Salles du seed rattachées à leur faculté, amphis partagés à l'université.
UPDATE room SET owning_unit_id = 'ua-sciences' WHERE code LIKE 'UA-SC%';
UPDATE room SET owning_unit_id = 'ua-degs' WHERE code LIKE 'UA-DEGS%';
UPDATE room SET owning_unit_id = 'ua-medecine' WHERE code LIKE 'UA-MED%';
UPDATE room SET owning_unit_id = 'ua-flsh' WHERE code LIKE 'UA-FLSH%';
UPDATE room SET owning_unit_id = 'ua-ens' WHERE code LIKE 'UA-ENS%';
UPDATE room SET owning_unit_id = 'ua-espa' WHERE code LIKE 'UA-ESPA%';
UPDATE room SET owning_unit_id = 'ua-essa' WHERE code LIKE 'UA-ESSA%';
UPDATE room SET owning_unit_id = 'ua-antananarivo' WHERE code LIKE 'UA-EXAM%';

COMMIT;
