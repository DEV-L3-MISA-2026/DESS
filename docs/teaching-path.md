# Teaching path

The teaching path connects a course to the groups that attend it and to the dated
class meetings. It is owned by the `academic` module.

```text
Course ──┐
         ├── CourseOffering ── teacher (Person) ── TeachingSession
Period ──┤                         │                     │
         └── StudentGroup ─────────┘                     │
                                                          v
                                              BookingService (scheduling)
                                                          │
                                    room + teachers + groups for one range
```

## Model

| Type | Meaning |
| --- | --- |
| `CourseOffering` | A delivery of one course to one or more student groups in one academic period. |
| `TeachingAssignment` | One professor assigned to an offering. |
| `CoursePrerequisite` | A course that another course requires, with a minimum grade. |
| `TeachingSession` | One dated class meeting of an offering, in a room, with a status and an audit trail. |

Rules enforced in the domain, the service and the database:

- An offering has at least one group, never lists the same group twice, and every
  group belongs to the offering's period.
- A professor is assigned at most once to the same offering.
- A prerequisite points from a course to a different course. A course never
  requires itself, and the minimum grade is a non-negative decimal with at most
  two decimal places.
- The prerequisite graph is acyclic. The service walks the existing graph before
  an insert and refuses an edge that would close a direct or indirect cycle.
- A session range is half open, `[startsAt, endsAt)`, and stored in UTC.
- A session is `ACTIVE` or `CANCELLED`. A cancelled session always names who
  cancelled it and when; an active one never does.
- A cancelled session keeps its row, so the timetable history is not lost.

## Tables

Flyway creates the schema in
`db-migration/src/main/resources/db/migration/V20261203_2100__academic_teaching_path.sql`.
The prerequisite table is added by
`V20261207_1300__academic_course_prerequisite.sql`.

| Table | Purpose |
| --- | --- |
| `course_offering` | Course and period of an offering. |
| `course_offering_group` | Ordered groups of an offering; the primary key stops a repeated group. |
| `course_offering_teacher` | Professors assigned to an offering. The legacy V1 `teaching_assignment` table is untouched. |
| `course_prerequisite` | A course, the course it requires and the minimum grade. The pair is the primary key; the database refuses a self-reference and a negative grade. |
| `teaching_session` | Dated session, room, status and cancellation audit. |

Teacher ids are the numeric Person ids of the people module. Room ids carry no
foreign key, like exam sessions: scheduling owns the room table and the booking
service validates the reservation.

## Application services

- `CourseOfferingService` checks the course, the period and every group, then
  stores the offering and its groups.
- `TeachingAssignmentService` checks that the person exists and has a teacher
  profile, rejects a duplicate assignment, and can remove one.
- `TeachingSessionService` requires at least one assigned teacher, looks up the
  room and the groups, and checks each resource before reserving. It reserves
  the room, every teacher and every group through `BookingService` with owner
  type `SESSION`. The class is transactional, so a failed booking leaves no
  session behind.
- `CoursePrerequisiteService` stores a directed link between two courses after
  checking both courses exist, the link is new, and it does not close a cycle.
  It removes a link and lists the prerequisites of a course with the code and
  title of each required course. `listForCourse` returns
  `CoursePrerequisiteView`, an application type, so the assessment module can
  read prerequisites without importing the academic domain.

The academic module stores the minimum grade as declared. It does not compare
it with a student's result: the project has no normalized grading model yet.
`EligibilityService.prerequisitesOf(assessmentId)` exposes the read to the
assessment module; enforcing the threshold is a later change.

A conflict message names the clashing resource and the owner that holds it, for
example:

```text
teacher 7 is already booked from 2026-11-23 08:00 to 2026-11-23 10:00 UTC by SESSION.
```

Cancelling a session releases its active booking and stores the cancelled
session with its audit fields. The sessions of one offering and the sessions of
one UTC day are the timetable queries (`findByOffering` and `findByDay`).

Rescheduling checks the new room, the teachers and the groups while ignoring the
session's own active booking. When every target resource is free, it cancels the
old booking, creates a new one for the same session, and stores the new room and
range. When any check fails, or when the new range is invalid, the original
booking and session stay unchanged. A cancelled session cannot be moved.

## Demo data

`ops/dev/seed-teaching-path.sh` applies Flyway migrations when the teaching-path
schema is missing and inserts a complete local demo: the period `2026-2027` term
1, the group `DEMO-G1` with two students, the course `DEMO-CS101`, its offering
and teacher assignment, room `DEMO-101`, and one active session from 09:00 to
11:00 UTC on 2026-12-07. The session's booking holds the room, the teacher and the
group.

The rows use fixed ids and every insert is skipped when the row already exists,
so the script is safe to rerun. A final check fails the transaction when a fixed
id belongs to a different row, or when another active booking keeps a room,
teacher or group slot out of the demo.

The demo people are data rows only. The script does not create
`security_account` records, so they cannot sign in.

`group_enrollment.student_id` and `academic_period_id` hold the bigint
`student.id` and `period.id` values. The seed enrolls students 9000002 and
9000003 in period 9000001. The enrollment service checks that the student
exists and that the group belongs to the period. No application page reads
those enrollment rows yet; see issue #21.

## Tests

- `CourseOfferingTest`, `TeachingAssignmentTest`, `CoursePrerequisiteTest` and
  `TeachingSessionTest` cover the domain rules.
- `CourseOfferingServiceImplTest`, `TeachingAssignmentServiceImplTest`,
  `CoursePrerequisiteServiceImplTest` and `TeachingSessionServiceImplTest` cover
  the success path, every failure case, the room, teacher and group conflicts,
  moving a session, a conflicting move that keeps the original booking, direct
  and indirect prerequisite cycles, and duplicate or unknown prerequisite links.
- `CoursePrerequisiteRepositoryTest` and `TeachingPathPersistenceTest` run against
  PostgreSQL with Testcontainers. They prove the stored prerequisite graph, the
  deletion of a link, and that the database refuses a self-reference, a negative
  grade, a missing course and a duplicate pair. `TeachingPathPersistenceTest`
  also proves the stored offering, assignment, cancellation audit, moved session
  and the timetable query, and that the database refuses a repeated group, a
  duplicate assignment and an empty session range.
- `TeachingPathIntegrationTest` runs the whole chain on PostgreSQL through the
  real people, academic and booking services. It creates the period, group,
  students, enrollment, course, offering, teacher and session, checks the three
  booking slots and rejects an overlapping session.

The JSP timetable page is not part of this change; see issue #21 for the UI.
The prerequisite graph has no page yet either: it is an application-layer
feature with a read exposed to the assessment module.
