# Assessment module

Owner: Fabien. Christian owns the exam sessions, the supervisors and
the booking integration.

Sources: `docs/PMP.md` (lot C, MVP path steps 5 and 6, day 7),
`docs/architecture_farany.md` (§5, §10), `COLLABORATORS.md`.

## What the module owns

| Concept | Meaning |
| --- | --- |
| `Assessment` | What is evaluated: an exam, a test or a practical evaluation, with a maximum score. One assessment can be held in several exam sessions. |
| Eligibility | Who may sit an assessment, from the enrollment rules. |
| `Result` | One student's outcome for one assessment, with a score or an absence/excuse status, plus audit fields. |
| `ExamSession` | When and where an assessment is held: a room, a half-open UTC time range, the candidates and the invigilators. |

The module also computes each student's general average in a program
version (ASM-1, see "Program average" below). Ranking is not part of
the project for now.

## Model

- `Assessment`: id (UUID), course id (UUID), student group id
  (UUID, optional), title, type
  (`EXAM`, `TEST`, `PRACTICAL`), maximum score (decimal, greater
  than zero, at most two decimal places), duration in minutes
  (positive integer, see below), active flag, creation time
  in UTC. An assessment is never deleted; it is deactivated.
- `Result`: id (UUID), assessment id, exam session id (optional),
  student person id (numeric id of the people module), score
  (decimal or null), status (`SCORED`, `ABSENT`, `EXCUSED`),
  entered by, entered at, updated at. A `SCORED` result carries a
  score. An `ABSENT` or `EXCUSED` result carries no score.
- `ResultCorrection`: one entry of the correction history of a
  result: the result id, the previous score and status, the new
  score and status, who corrected it (`correctedBy`) and when
  (`correctedAt`). Entries are ordered oldest first. The original
  entered value stays readable as the previous value of the first
  entry of the trail.

## Duration

The duration of an assessment is `durationMinutes`, a positive
integer number of **minutes**. There is one unit only, minutes;
no second unit exists. A missing duration is rejected by the
create command, a zero or negative duration is rejected by the
`Assessment` domain record, both with an `IllegalArgumentException`
that the caller reports as invalid input, never as a server error. The column `assessment.duration_minutes` is guarded by
the database too (`ck_assessment_duration`: greater than zero).
Rows created before the column existed were backfilled with 60
minutes by migration `V20261126_1200`; the column default was
removed in the same migration, so every new assessment must
supply its duration.
- One student has at most one result per assessment. A retake is a
  new assessment, not a second result. The service checks it and the
  database enforces it with a unique constraint on
  (assessment, student).
- `ExamSession`: an assessment id, a room, a half-open UTC time range,
  candidate person ids and invigilator person ids. The domain record
  validates the range, the UTC conversion, duplicate person ids and the
  rule that a person cannot be both a candidate and an invigilator.

## Links to other modules

- The assessment is linked to a course id, checked through
  `CourseService`. Course offerings now exist in the academic
  module, but the assessment link has not moved to an offering yet.
  Until it does, eligibility keeps using the program-enrollment
  rule, and the offering-enrollment check of #111 stays blocked.
- The assessment may also name a class (student group), chosen in
  the Create/Edit assessment dialog and checked through
  `StudentGroupLookup`. The link is optional and nullable
  (migration `V20261208_1200`): assessments created before it
  existed carry no group, and creation is not blocked when no group
  exists yet. Naming a group does not by itself change eligibility,
  and it does not add session candidates; the eligibility page shows
  the group and which students are current members of it, as
  information. This schema/API addition was requested by Fabien and
  is for Sergio to review in the pull request.
- The student is a numeric person id, as in the exam session model.
  Eligibility uses `PeopleService` and `ProgramEnrollmentService`
  only. The module never reads the academic or people tables or
  repositories directly.
- The exam session id on a result is recorded as given. The result
  service does not check it yet; the follow-up should check that the
  session exists, belongs to the assessment and lists the student as a
  candidate.

## Eligibility rules

A student may sit an assessment when:

1. the assessment exists and is active;
2. the student exists as a student;
3. the student has at least one ACTIVE program enrollment.

The program enrollment is the enrollment rule that exists on this
branch. It is a proxy for the offering enrollment until course
offerings exist.

The eligibility API also exposes `prerequisitesOf(assessmentId)`. It
returns the prerequisite courses that the academic module declares for
the assessment's course, with the code, title and minimum grade of each
required course. The check does not reject a student on a prerequisite
yet: the project has no normalized grading model, so comparing a result
with the declared threshold belongs to a later change. The read is the
single source the later rule and the pages will use.

Each failure is reported as a stable code, never as a sentence:
`EligibilityReason` (`ASSESSMENT_INACTIVE`, `STUDENT_NOT_FOUND`,
`NO_ACTIVE_PROGRAM_ENROLLMENT`, `NO_OFFERING_ENROLLMENT`). Tests
assert the code, not the sentence. The English sentence shown to
a user lives in one place only, `EligibilityPresentation`, which
both the page (issue #33) and the message of
`IneligibleCandidateException` (built by the result service from
the same presenter) use, so they can never drift apart. The
presenter lives in the assessment module, not in the web layer, on
purpose: the result service needs the same wording for its
exception message, and the application layer must not depend on
the web layer. Pages must use this presenter and never keep their
own copy of a sentence. All sentences are English; no French
reason is rendered anywhere in the assessment module.

## Result rules

A result is recorded only for an existing assessment and an eligible
student, and only once per assessment and student. The score must be
at least zero and at most the assessment maximum score. A correction
changes the score, the status and the update time. It never changes
who entered the result or when it was entered. Every correction also
appends one entry to the correction trail (table
`assessment_result_correction`, migration `V20261126_1200`) with the
previous score and status, the new score and status, who corrected
it and when. The corrector is required on `CorrectResultCommand`
(`correctedBy`); a correction without a named corrector is rejected.
The trail is read with `ResultService.correctionsFor(resultId)`, and
`ResultService.detail(id)` returns the result with its trail for the
result detail view. Two corrections leave an ordered trail, and the
original value stays readable as the previous value of the first
entry. Correction entries are history: they are never updated.

## Exam sessions

`ExamSession` owns one exam. Sessions are persisted by Flyway-owned
tables (`exam_session`, `exam_session_candidate`,
`exam_session_invigilator`). The `assessment` module reaches them only
through its `ExamSessionRepository` application port and its JPA
adapter. Hibernate never creates or updates the schema.

`ExamSessionServiceImpl` reserves the room and every invigilator through
the frozen scheduling `BookingService` contract. It uses
`ResourceRef.room` and `ResourceRef.personId` so the same person always
maps to the same bookable resource. The service is transactional: a
booking conflict leaves neither a booking nor a session. A conflict
names the resource in an `ExamSessionConflictException` message, so the
web layer can explain it in text.

`withInvigilators` cancels the active booking and reserves a new one with
the replacement list. `withCandidates` only updates the session;
candidate eligibility is checked by the assessment definitions work, not
here.

The `/app/assessments` page lists definitions with their course, type,
maximum score, duration and status, filtered by type and course through the
URL (`?type=EXAM&course=<id>`); an unknown filter value matches nothing and
there is no period filter, because an assessment has no period link. Creation
happens in a dialog opened by the Create assessment button, and each row
offers Edit plus Deactivate or Reactivate. Editing opens the same kind of
dialog, prefilled; it preserves the id, the active flag and the creation
time, validates the course through the academic interface, and refuses a
maximum score lower than the highest existing result, so no stored result
ends up above the maximum. Deactivation asks for confirmation, keeps
existing results and stops new ones; reactivation accepts new results
again. An assessment is never deleted. Reading needs `assessment:read`;
writing needs `assessment:write`, so professors and students see the list
and the filters without the write buttons or the dialogs, and the server
refuses their POST. Each row links to `/app/eligibility?assessment=<id>`
(issue #33), a read-only page that checks every student through
`EligibilityService.check` and shows eligible and ineligible students in
separate tables with counts. The candidate source is all students from
`PeopleService`, not an exam session candidate list, because sessions
usually have no linked candidates yet; a student is shown eligible only
when the service declares it, and ineligible rows carry the
`EligibilityPresentation` reason sentence (issue #112 wording, reused, not
duplicated). Prerequisites are listed as information only. The
offering-enrollment check stays blocked on #111, so eligibility still uses
the program-enrollment rule. A failed creation or edit returns HTTP 400 and reopens the
dialog with the entered values and a field-error summary. A created or
updated definition is stored through the application service before the
page redirects, keeping the filters, so it is visible after a reload.

The `/app/examinations` page stays a read-only list with a link to the
management page. The `/app/results` page lists each session with the number
of results recorded for its assessment and links each active session to
`/app/results/entry`, which enters or corrects one result per linked candidate.
An existing result links to `/app/results/detail?id=…`, which shows the stored
value, who entered it, when it was last updated and every correction in order.
The pages never show a mark that was not stored. The `/app/exam-sessions` page
schedules sessions, finds one by a case-insensitive substring of its id,
replaces invigilators and cancels a session after a confirmation dialog. It shows a session only
after the server stored it. Write actions require `assessment:write`, use
the shared CSRF token, follow Post/Redirect/Get and keep entered values on
validation errors. Cancelling releases the active booking and removes the
session in the same transaction.

## Program average

ASM-1 follows DEC-2. The rules live in `ProgramAverageRules`; the data
are gathered by `ProgramAverageService`. The page is
`/app/results/averages` (permission `assessment:read`; student
accounts stay in their own pages, as the security filter decides).

- Which assessments count: the active, normal assessments of the
  courses that are modules of the program version. An assessment
  limited to a student group counts only for students in that group.
- Every grade is brought to a scale of 20 first, then weighted by the
  credits of its course in the version:
  `sum(grade x credits) / sum(credits)`.
- `ABSENT` and `EXCUSED` count as 0, and their credits stay in the
  divisor.
- A normal assessment and its retakes form one line. The better grade
  counts (option ii, decided at the user's request on 2026-12-19, to
  confirm by Sergio). A worse or absent retake never lowers the grade.
- While one line has no grade at all, there is no average: the state
  is "incomplete", never zero.
- No business rounding and no pass mark. The value keeps 10 decimal
  places; the page shows 2.
- Students whose program enrollment is withdrawn are left out.

## Persistence

- Tables `assessment` and `assessment_result`, created by
  `V20261121_1300__assessment_create_assessment_and_result.sql`.
- Migration `V20261126_1200__assessment_duration_and_result_correction.sql`
  adds `assessment.duration_minutes` (positive minutes, see above)
  and the `assessment_result_correction` table (result id, previous
  and new score/status, corrected by, corrected at, with the same
  score/status coherence checks as `assessment_result` and
  `ON DELETE CASCADE` from the result).
- Tables `exam_session`, `exam_session_candidate` and
  `exam_session_invigilator`, created by
  `V20261121_1200__assessment_exam_session.sql`.
- Flyway owns the schema. The database enforces the one-result rule,
  the score/status coherence and the score lower bound. The score upper
  bound is enforced by the application, which knows the assessment
  maximum.
- Entities are registered in `dessPU` and in the test persistence units.

## Known gaps

- Booking a student group: the `ExamSession` model has no group field
  yet, so only the room and the invigilators are reserved.
- The `/app/results/entry` page enters and corrects results for one session's
  candidates, and `/app/results/detail` opens one stored result with its
  correction trail. There is still no candidate-level result list.
- Integration tests against PostgreSQL through Testcontainers; the
  service tests use in-memory fakes, and the Flyway migration is applied
  separately during local setup.
- The assessment link should move from course id to course offering id.
  Offerings exist, but this link has not moved yet.

## Blocked: issues #106 and #111

Course offerings now exist: `CourseOffering` links a course, a period and
student groups. `Assessment` still stores a `courseId`, not an offering id,
and `AcademicPeriod` still has only an academic year and a term, with no
start or end date. Therefore:

- #106 (assessment date inside its academic period) cannot resolve the
  period from an offering or name its boundaries, because the assessment
  has no offering and the period has no dates.
- #111 (eligibility must check the offering enrollment) cannot require an
  offering enrollment, because the assessment is not linked to an
  offering. The program-enrollment rule stays as the available proxy, and
  `NO_OFFERING_ENROLLMENT` remains a documented placeholder.

Both issues stay open until the assessment-to-offering link and the period
boundaries are decided and implemented. No offering model was invented
inside the assessment module, and the offering-enrollment check was not
faked against `GroupEnrollment`: group enrollment and offering enrollment
are different concepts.
