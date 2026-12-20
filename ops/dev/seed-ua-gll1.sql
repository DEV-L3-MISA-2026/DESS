-- Donnees de test UA : Mention Informatique, niveau L1 commun.
--
-- Chaine de liaison :
--   unite XML "ua-sciences-info-l1" (NIVEAU)
--     -> student_group INFO-L1-GROUPE-1 (owning_unit_id)
--     -> course_offering -> course INFO-L1-01..03
--     -> assessment sur INFO-L1-01, etudiants eligibles via program_enrollment ACTIVE
--
-- Ids fixes reserves a ce seed local : personnes 9200001-9200003,
-- period/program/program_version 9200001, UUID ...e0xx. Idempotent :
-- chaque insert est ignore si sa ligne existe ; le bloc final echoue si un
-- id fixe est occupe par une autre ligne.

BEGIN;

-- Personnes : un enseignant et deux etudiants.
INSERT INTO app_user (id, email, last_name, first_name, role, active)
VALUES
    (9200001, 'ua.gl.teacher@dess.local', 'Rakoto', 'Hery', 'TEACHER', TRUE),
    (9200002, 'ua.gl.student1@dess.local', 'Ranaivo', 'Miora', 'STUDENT', TRUE),
    (9200003, 'ua.gl.student2@dess.local', 'Andriana', 'Rija', 'STUDENT', TRUE)
ON CONFLICT (id) DO NOTHING;

INSERT INTO teacher (id, academic_rank)
VALUES (9200001, 'Professor')
ON CONFLICT (id) DO NOTHING;

INSERT INTO student (id, registration_number)
VALUES
    (9200002, 'UA-GL-2026-001'),
    (9200003, 'UA-GL-2026-002')
ON CONFLICT (id) DO NOTHING;

-- Periode 2026-2027, semestre 1.
INSERT INTO period (id, academic_year, term, period_type, period_count, label)
VALUES (9200001, '2026-2027', 2, 'SEMESTER', 2, 'Semestre 2')
ON CONFLICT (id) DO NOTHING;

-- Programme Genie Logiciel et sa version 2026.
INSERT INTO academic_program (id, code, name, status)
VALUES (9200001, 'UA-GL', 'Genie Logiciel (exemple)', 'ACTIVE')
ON CONFLICT (id) DO NOTHING;

INSERT INTO program_version
    (id, program_id, code, status, version, min_credits, max_credits, academic_period_id)
VALUES (9200001, 9200001, 'V2026', 'ACTIVE', 0, 0, NULL, 9200001)
ON CONFLICT (id) DO NOTHING;

-- Inscriptions au programme : rend les deux etudiants eligibles.
INSERT INTO program_enrollment
    (id, student_id, program_version_id, start_date, end_date, status)
VALUES
    (9200001, 9200002, 9200001, '2026-09-01', NULL, 'ACTIVE'),
    (9200002, 9200003, 9200001, '2026-09-01', NULL, 'ACTIVE')
ON CONFLICT (id) DO NOTHING;

-- Groupe rattache a l'unite NIVEAU "ua-sciences-info-l1" du XML.
INSERT INTO student_group
    (id, code, name, owning_unit_id, academic_period_id, active)
VALUES
    ('00000000-0000-4000-8000-00000000e001', 'INFO-L1-GROUPE-1', 'Informatique L1, Groupe 1',
     'ua-sciences-info-l1', 9200001, TRUE)
ON CONFLICT (id) DO UPDATE SET code = EXCLUDED.code, name = EXCLUDED.name,
    owning_unit_id = EXCLUDED.owning_unit_id;

-- Les 3 cours du L1 Informatique.
INSERT INTO course (id, code, title, active)
VALUES
    ('00000000-0000-4000-8000-00000000e011', 'INFO-L1-01', 'Algorithmique et programmation', TRUE),
    ('00000000-0000-4000-8000-00000000e012', 'INFO-L1-02', 'Mathématiques discrètes', TRUE),
    ('00000000-0000-4000-8000-00000000e013', 'INFO-L1-03', 'Anglais et communication', TRUE)
ON CONFLICT (id) DO NOTHING;

-- Inscriptions des etudiants dans le groupe.
INSERT INTO group_enrollment
    (id, student_id, group_id, academic_period_id, enrolled_at)
VALUES
    ('00000000-0000-4000-8000-00000000e021',
     9200002,
     '00000000-0000-4000-8000-00000000e001',
     9200001,
     '2026-09-01T00:00:00Z'),
    ('00000000-0000-4000-8000-00000000e022',
     9200003,
     '00000000-0000-4000-8000-00000000e001',
     9200001,
     '2026-09-01T00:00:00Z')
ON CONFLICT (id) DO NOTHING;

-- Une offre par cours, toutes pour le groupe INFO-L1-GROUPE-1.
INSERT INTO course_offering (id, course_id, academic_period_id)
VALUES
    ('00000000-0000-4000-8000-00000000e031',
     '00000000-0000-4000-8000-00000000e011', 9200001),
    ('00000000-0000-4000-8000-00000000e032',
     '00000000-0000-4000-8000-00000000e012', 9200001),
    ('00000000-0000-4000-8000-00000000e033',
     '00000000-0000-4000-8000-00000000e013', 9200001)
ON CONFLICT (id) DO NOTHING;

INSERT INTO course_offering_group (course_offering_id, group_id, position)
VALUES
    ('00000000-0000-4000-8000-00000000e031',
     '00000000-0000-4000-8000-00000000e001', 0),
    ('00000000-0000-4000-8000-00000000e032',
     '00000000-0000-4000-8000-00000000e001', 0),
    ('00000000-0000-4000-8000-00000000e033',
     '00000000-0000-4000-8000-00000000e001', 0)
ON CONFLICT (course_offering_id, group_id) DO NOTHING;

-- Enseignant affecte a l'offre INFO-L1-01.
INSERT INTO course_offering_teacher (id, course_offering_id, teacher_person_id)
VALUES
    ('00000000-0000-4000-8000-00000000e034',
     '00000000-0000-4000-8000-00000000e031', 9200001)
ON CONFLICT DO NOTHING;

-- Salle de 120 places pour les examens du L1.
INSERT INTO room (id, code, name, capacity)
VALUES
    ('00000000-0000-4000-8000-00000000e040', 'UA-SC101',
     'Salle Sciences 101 (exemple)', 120),
    ('00000000-0000-4000-8000-00000000e041', 'UA-DEGS-AMPHI-A',
     'Amphi A DEGS (exemple)', 400),
    ('00000000-0000-4000-8000-00000000e042', 'UA-DEGS-S201',
     'Salle DEGS 201 (exemple)', 80),
    ('00000000-0000-4000-8000-00000000e043', 'UA-SC-AMPHI',
     'Amphi Sciences (exemple)', 350),
    ('00000000-0000-4000-8000-00000000e044', 'UA-SC102',
     'Salle Sciences 102 (exemple)', 60),
    ('00000000-0000-4000-8000-00000000e045', 'UA-MED-AMPHI',
     'Amphi Medecine (exemple)', 300),
    ('00000000-0000-4000-8000-00000000e046', 'UA-FLSH-S11',
     'Salle FLSH 11 (exemple)', 50),
    ('00000000-0000-4000-8000-00000000e047', 'UA-ENS-S05',
     'Salle ENS 05 (exemple)', 40),
    ('00000000-0000-4000-8000-00000000e048', 'UA-ESPA-LABO',
     'Labo ESPA (exemple)', 30),
    ('00000000-0000-4000-8000-00000000e049', 'UA-ESSA-S21',
     'Salle ESSA 21 (exemple)', 60),
    ('00000000-0000-4000-8000-00000000e04a', 'UA-EXAM-01',
     'Salle examen 01 (exemple)', 150),
    ('00000000-0000-4000-8000-00000000e04b', 'UA-EXAM-02',
     'Salle examen 02 (exemple)', 150)
ON CONFLICT (id) DO NOTHING;

-- Une evaluation sur INFO-L1-01, prete pour creer une session d'examen.
INSERT INTO assessment
    (id, course_id, title, type, maximum_score, duration_minutes, active)
VALUES
    ('00000000-0000-4000-8000-00000000e050',
     '00000000-0000-4000-8000-00000000e011',
     'Examen Algorithmique 1 (exemple)', 'EXAM', 20.00, 120, TRUE)
ON CONFLICT (id) DO NOTHING;

DO $$
BEGIN
    IF (SELECT count(*) FROM course_offering
        WHERE id IN ('00000000-0000-4000-8000-00000000e031',
                     '00000000-0000-4000-8000-00000000e032',
                     '00000000-0000-4000-8000-00000000e033')) <> 3
    THEN
        RAISE EXCEPTION 'les trois offres Informatique L1 sont attendues';
    END IF;

    IF NOT EXISTS (
        SELECT 1 FROM student_group
        WHERE id = '00000000-0000-4000-8000-00000000e001'
          AND owning_unit_id = 'ua-sciences-info-l1')
    THEN
        RAISE EXCEPTION 'le groupe doit pointer sur l''unite ua-sciences-info-l1';
    END IF;

    IF (SELECT count(*) FROM group_enrollment
        WHERE group_id = '00000000-0000-4000-8000-00000000e001') <> 2
    THEN
        RAISE EXCEPTION 'le groupe Informatique L1 doit avoir ses deux etudiants';
    END IF;
END $$;

COMMIT;

\echo 'Seed UA Informatique L1 pret :'
SELECT c.code AS cours, g.code AS groupe, g.owning_unit_id AS unite_xml,
       p.academic_year, p.term
FROM course_offering co
JOIN course c ON c.id = co.course_id
JOIN period p ON p.id = co.academic_period_id
JOIN course_offering_group cog ON cog.course_offering_id = co.id
JOIN student_group g ON g.id = cog.group_id
WHERE g.id = '00000000-0000-4000-8000-00000000e001'
ORDER BY c.code;

-- 30 salles supplementaires (total 42).
INSERT INTO room (id, code, name, capacity)
VALUES
    ('00000000-0000-4000-8000-00000000e060', 'UA-DEGS-AMPHI-B',
     'Amphi B DEGS (exemple)', 350),
    ('00000000-0000-4000-8000-00000000e061', 'UA-DEGS-S202',
     'Salle DEGS 202 (exemple)', 70),
    ('00000000-0000-4000-8000-00000000e062', 'UA-DEGS-S203',
     'Salle DEGS 203 (exemple)', 70),
    ('00000000-0000-4000-8000-00000000e063', 'UA-DEGS-S204',
     'Salle DEGS 204 (exemple)', 70),
    ('00000000-0000-4000-8000-00000000e064', 'UA-DEGS-INFO',
     'Salle info DEGS (exemple)', 45),
    ('00000000-0000-4000-8000-00000000e065', 'UA-SC103',
     'Salle Sciences 103 (exemple)', 60),
    ('00000000-0000-4000-8000-00000000e066', 'UA-SC104',
     'Salle Sciences 104 (exemple)', 60),
    ('00000000-0000-4000-8000-00000000e067', 'UA-SC-LABO-PHY',
     'Labo Physique (exemple)', 25),
    ('00000000-0000-4000-8000-00000000e068', 'UA-SC-LABO-CHI',
     'Labo Chimie (exemple)', 25),
    ('00000000-0000-4000-8000-00000000e069', 'UA-SC-LABO-I1',
     'Labo Info L1 (exemple)', 40),
    ('00000000-0000-4000-8000-00000000e06a', 'UA-SC-LABO-I2',
     'Labo Info L2 (exemple)', 40),
    ('00000000-0000-4000-8000-00000000e06b', 'UA-SC-AMPHI-B',
     'Amphi B Sciences (exemple)', 250),
    ('00000000-0000-4000-8000-00000000e06c', 'UA-MED-S12',
     'Salle Medecine 12 (exemple)', 70),
    ('00000000-0000-4000-8000-00000000e06d', 'UA-MED-S13',
     'Salle Medecine 13 (exemple)', 70),
    ('00000000-0000-4000-8000-00000000e06e', 'UA-MED-LABO',
     'Labo Medecine (exemple)', 25),
    ('00000000-0000-4000-8000-00000000e06f', 'UA-FLSH-S12',
     'Salle FLSH 12 (exemple)', 50),
    ('00000000-0000-4000-8000-00000000e070', 'UA-FLSH-S13',
     'Salle FLSH 13 (exemple)', 45),
    ('00000000-0000-4000-8000-00000000e071', 'UA-FLSH-AMPHI',
     'Amphi FLSH (exemple)', 200),
    ('00000000-0000-4000-8000-00000000e072', 'UA-ENS-S06',
     'Salle ENS 06 (exemple)', 40),
    ('00000000-0000-4000-8000-00000000e073', 'UA-ENS-AMPHI',
     'Amphi ENS (exemple)', 150),
    ('00000000-0000-4000-8000-00000000e074', 'UA-ESPA-AMPHI',
     'Amphi ESPA (exemple)', 250),
    ('00000000-0000-4000-8000-00000000e075', 'UA-ESPA-S31',
     'Salle ESPA 31 (exemple)', 50),
    ('00000000-0000-4000-8000-00000000e076', 'UA-ESPA-LABO-E',
     'Labo Electrique ESPA (exemple)', 25),
    ('00000000-0000-4000-8000-00000000e077', 'UA-ESPA-ATELIER',
     'Atelier Genie Civil (exemple)', 35),
    ('00000000-0000-4000-8000-00000000e078', 'UA-ESSA-S22',
     'Salle ESSA 22 (exemple)', 55),
    ('00000000-0000-4000-8000-00000000e079', 'UA-ESSA-LABO',
     'Labo ESSA (exemple)', 25),
    ('00000000-0000-4000-8000-00000000e07a', 'UA-ESSA-AMPHI',
     'Amphi ESSA (exemple)', 180),
    ('00000000-0000-4000-8000-00000000e07b', 'UA-EXAM-03',
     'Salle examen 03 (exemple)', 150),
    ('00000000-0000-4000-8000-00000000e07c', 'UA-EXAM-04',
     'Salle examen 04 (exemple)', 150),
    ('00000000-0000-4000-8000-00000000e07d', 'UA-EXAM-05',
     'Salle examen 05 (exemple)', 100)
ON CONFLICT (id) DO NOTHING;
