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
| `TeachingSession` | One dated class meeting of an offering, in a room, with a status and an audit trail. |

Rules enforced in the domain and in the database:

- An offering has at least one group, never lists the same group twice, and every
  group belongs to the offering's period.
- A professor is assigned at most once to the same offering.
- A session range is half open, `[startsAt, endsAt)`, and stored in UTC.
- A session is `ACTIVE` or `CANCELLED`. A cancelled session always names who
  cancelled it and when; an active one never does.
- A cancelled session keeps its row, so the timetable history is not lost.

## Tables

Flyway creates the schema in
`db-migration/src/main/resources/db/migration/V20261203_2100__academic_teaching_path.sql`:

| Table | Purpose |
| --- | --- |
| `course_offering` | Course and period of an offering. |
| `course_offering_group` | Ordered groups of an offering; the primary key stops a repeated group. |
| `course_offering_teacher` | Professors assigned to an offering. The legacy V1 `teaching_assignment` table is untouched. |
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

`group_enrollment.student_id` and `academic_period_id` are UUID columns without
a foreign key to the bigint `student.id` and `period.id` columns
(`V20261123_1500__group_enrollment.sql`). The seed uses the stable person
resource UUID for each student and a `period:<id>` UUID for the period. No
application page reads those enrollment rows yet; see issue #21.

## Tests

- `CourseOfferingTest`, `TeachingAssignmentTest` and `TeachingSessionTest` cover
  the domain rules.
- `CourseOfferingServiceImplTest`, `TeachingAssignmentServiceImplTest` and
  `TeachingSessionServiceImplTest` cover the success path, every failure case,
  the room, teacher and group conflicts, moving a session, and a conflicting move
  that keeps the original booking.
- `TeachingPathPersistenceTest` runs against PostgreSQL with Testcontainers and
  proves the stored offering, assignment, cancellation audit, moved session and
  the timetable query. It also proves the database refuses a repeated group, a
  duplicate assignment and an empty session range.
- `TeachingPathIntegrationTest` runs the whole chain on PostgreSQL through the
  real people, academic and booking services. It creates the period, group,
  students, enrollment, course, offering, teacher and session, checks the three
  booking slots and rejects an overlapping session.

The JSP timetable page is not part of this change; see issue #21 for the UI.
