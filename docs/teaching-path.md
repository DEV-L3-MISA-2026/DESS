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

## Tests

- `CourseOfferingTest`, `TeachingAssignmentTest` and `TeachingSessionTest` cover
  the domain rules.
- `CourseOfferingServiceImplTest`, `TeachingAssignmentServiceImplTest` and
  `TeachingSessionServiceImplTest` cover the success path, every failure case
  and the room, teacher and group conflicts.
- `TeachingPathPersistenceTest` runs against PostgreSQL with Testcontainers and
  proves the stored offering, assignment, cancellation audit and the timetable
  query. It also proves the database refuses a repeated group, a duplicate
  assignment and an empty session range.

The JSP timetable page is not part of this change; see issues #21 and #41 for
the UI and rescheduling.
