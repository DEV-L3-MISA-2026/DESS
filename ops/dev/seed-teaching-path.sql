-- Demo data for the academic teaching path.
--
-- The ids are fixed so that rerunning the script does not duplicate rows. The
-- 9000001-9000003 person ids and the 00000000-0000-4000-8000-00000000d0xx
-- UUIDs are reserved for this local demo.
--
-- The script is run inside one transaction. Every insert is skipped when its
-- row already exists; the final block fails when a fixed id is occupied by a
-- different row, so a rerun cannot silently leave the demo inconsistent.

BEGIN;

-- People: one teacher and two students.
INSERT INTO app_user (id, email, last_name, first_name, role, active)
VALUES
    (9000001, 'demo.teacher@dess.local', 'Demo', 'Teacher', 'TEACHER', TRUE),
    (9000002, 'demo.student1@dess.local', 'Rakoto', 'Aina', 'STUDENT', TRUE),
    (9000003, 'demo.student2@dess.local', 'Rabe', 'Tiana', 'STUDENT', TRUE)
ON CONFLICT (id) DO NOTHING;

INSERT INTO teacher (id, academic_rank)
VALUES (9000001, 'Professor')
ON CONFLICT (id) DO NOTHING;

INSERT INTO student (id, registration_number)
VALUES
    (9000002, 'DEMO-2026-001'),
    (9000003, 'DEMO-2026-002')
ON CONFLICT (id) DO NOTHING;

-- Period, group and course.
INSERT INTO period (id, academic_year, term)
VALUES (9000001, '2026-2027', 1)
ON CONFLICT (id) DO NOTHING;

INSERT INTO student_group
    (id, code, name, owning_unit_id, academic_period_id, active)
VALUES
    ('00000000-0000-4000-8000-00000000d003', 'DEMO-G1', 'Demo group G1',
     'demo-campus', 9000001, TRUE)
ON CONFLICT (id) DO NOTHING;

INSERT INTO course (id, code, title, active)
VALUES
    ('00000000-0000-4000-8000-00000000d004', 'DEMO-CS101',
     'Demo Computer Science', TRUE)
ON CONFLICT (id) DO NOTHING;

-- Group enrollment stores UUID references that are not yet tied to the
-- bigint people and period ids. Use the stable person resource ids and a
-- period-prefixed UUID so the demo stays consistent with the booking slots.
INSERT INTO group_enrollment
    (id, student_id, group_id, academic_period_id, enrolled_at)
VALUES
    ('00000000-0000-4000-8000-00000000d010',
     '2aefa651-f4bc-3111-922a-a9c10f8cdad6',
     '00000000-0000-4000-8000-00000000d003',
     'dc6301f2-1126-3643-a0a3-0f717be6c3a5',
     '2026-09-01T00:00:00Z'),
    ('00000000-0000-4000-8000-00000000d011',
     '2229d13f-1a9f-3a5a-a740-92c9230f88b2',
     '00000000-0000-4000-8000-00000000d003',
     'dc6301f2-1126-3643-a0a3-0f717be6c3a5',
     '2026-09-01T00:00:00Z')
ON CONFLICT (id) DO NOTHING;

-- Offering, group link and teacher assignment.
INSERT INTO course_offering (id, course_id, academic_period_id)
VALUES
    ('00000000-0000-4000-8000-00000000d005',
     '00000000-0000-4000-8000-00000000d004', 9000001)
ON CONFLICT (id) DO NOTHING;

INSERT INTO course_offering_group (course_offering_id, group_id, position)
VALUES
    ('00000000-0000-4000-8000-00000000d005',
     '00000000-0000-4000-8000-00000000d003', 0)
ON CONFLICT (course_offering_id, group_id) DO NOTHING;

INSERT INTO course_offering_teacher (id, course_offering_id, teacher_person_id)
VALUES
    ('00000000-0000-4000-8000-00000000d006',
     '00000000-0000-4000-8000-00000000d005', 9000001)
ON CONFLICT DO NOTHING;

-- Room, session and the booking that holds the room, teacher and group.
INSERT INTO room (id, code, name, capacity)
VALUES
    ('00000000-0000-4000-8000-00000000d002', 'DEMO-101',
     'Demo room 101', 40)
ON CONFLICT (id) DO NOTHING;

INSERT INTO teaching_session
    (id, course_offering_id, room_id, starts_at, ends_at, status, created_by)
VALUES
    ('00000000-0000-4000-8000-00000000d007',
     '00000000-0000-4000-8000-00000000d005',
     '00000000-0000-4000-8000-00000000d002',
     '2026-12-07T09:00:00Z', '2026-12-07T11:00:00Z',
     'ACTIVE', 'seed-teaching-path')
ON CONFLICT (id) DO NOTHING;

INSERT INTO booking
    (id, owner_type, owner_id, starts_at, ends_at, status)
VALUES
    ('00000000-0000-4000-8000-00000000d008', 'SESSION',
     '00000000-0000-4000-8000-00000000d007',
     '2026-12-07T09:00:00Z', '2026-12-07T11:00:00Z',
     'ACTIVE')
ON CONFLICT (id) DO NOTHING;

-- The bare ON CONFLICT also catches the exclusion constraint. The assertion
-- below then fails the transaction when a clashing booking kept a slot out.
INSERT INTO booking_slot
    (id, booking_id, resource_type, resource_id, starts_at, ends_at, status)
VALUES
    ('00000000-0000-4000-8000-00000000d009',
     '00000000-0000-4000-8000-00000000d008', 'ROOM',
     '00000000-0000-4000-8000-00000000d002',
     '2026-12-07T09:00:00Z', '2026-12-07T11:00:00Z',
     'ACTIVE'),
    ('00000000-0000-4000-8000-00000000d00a',
     '00000000-0000-4000-8000-00000000d008', 'PERSON',
     '9105ea2c-b416-3861-afdd-6520c4da4383',
     '2026-12-07T09:00:00Z', '2026-12-07T11:00:00Z',
     'ACTIVE'),
    ('00000000-0000-4000-8000-00000000d00b',
     '00000000-0000-4000-8000-00000000d008', 'STUDENT_GROUP',
     '00000000-0000-4000-8000-00000000d003',
     '2026-12-07T09:00:00Z', '2026-12-07T11:00:00Z',
     'ACTIVE')
ON CONFLICT DO NOTHING;

DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1
        FROM teaching_session
        WHERE id = '00000000-0000-4000-8000-00000000d007'
          AND course_offering_id = '00000000-0000-4000-8000-00000000d005'
          AND room_id = '00000000-0000-4000-8000-00000000d002'
          AND starts_at = '2026-12-07T09:00:00Z'
          AND ends_at = '2026-12-07T11:00:00Z'
          AND status = 'ACTIVE')
    THEN
        RAISE EXCEPTION
            'the demo teaching session id is already used by another row; '
            'delete the conflicting row or choose new demo ids';
    END IF;

    IF NOT EXISTS (
        SELECT 1
        FROM booking
        WHERE id = '00000000-0000-4000-8000-00000000d008'
          AND owner_type = 'SESSION'
          AND owner_id = '00000000-0000-4000-8000-00000000d007'
          AND starts_at = '2026-12-07T09:00:00Z'
          AND ends_at = '2026-12-07T11:00:00Z'
          AND status = 'ACTIVE')
    THEN
        RAISE EXCEPTION
            'the demo booking id is already used by another row; '
            'delete the conflicting row or choose new demo ids';
    END IF;

    IF (
        SELECT count(*)
        FROM booking_slot
        WHERE booking_id = '00000000-0000-4000-8000-00000000d008'
          AND status = 'ACTIVE'
          AND ((resource_type = 'ROOM'
                AND resource_id = '00000000-0000-4000-8000-00000000d002')
            OR (resource_type = 'PERSON'
                AND resource_id = '9105ea2c-b416-3861-afdd-6520c4da4383')
            OR (resource_type = 'STUDENT_GROUP'
                AND resource_id = '00000000-0000-4000-8000-00000000d003'))
    ) <> 3
    THEN
        RAISE EXCEPTION
            'the demo booking is missing a room, teacher or group slot; '
            'another active booking probably holds one of them in the same range';
    END IF;

    IF (
        SELECT count(*)
        FROM group_enrollment
        WHERE group_id = '00000000-0000-4000-8000-00000000d003'
          AND academic_period_id = 'dc6301f2-1126-3643-a0a3-0f717be6c3a5'
    ) <> 2
    THEN
        RAISE EXCEPTION
            'the demo group does not have its two seeded students';
    END IF;
END $$;

COMMIT;

\echo 'Teaching-path demo data is ready:'
SELECT c.code AS course,
       p.academic_year,
       p.term,
       g.code AS group_code,
       r.code AS room_code,
       ts.starts_at,
       ts.ends_at,
       ts.status
FROM teaching_session ts
JOIN course_offering co ON co.id = ts.course_offering_id
JOIN course c ON c.id = co.course_id
JOIN period p ON p.id = co.academic_period_id
JOIN course_offering_group cog ON cog.course_offering_id = co.id
JOIN student_group g ON g.id = cog.group_id
JOIN room r ON r.id = ts.room_id
WHERE ts.id = '00000000-0000-4000-8000-00000000d007';
