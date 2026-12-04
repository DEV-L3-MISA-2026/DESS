# DESS Page Specifications

These are functional UI specifications for the first release. They define expected user-facing behavior, not database schemas or final backend contracts.

## 1. Overview dashboard

### Purpose
Give staff a concise view of the current academic context and actions requiring attention.

### Content
- Current academic year/period.
- Upcoming teaching sessions or examinations.
- Pending tasks relevant to the current user's permissions.
- Scheduling conflicts requiring attention.
- Useful counts only when they help a decision.

### Behavior
- Each summary links to the corresponding filtered list.
- Do not show fabricated metrics or placeholder charts in production.
- Empty states explain when no upcoming events or pending actions exist.

### Implementation status
The page shows the counts the module services can provide and the next six
active bookings, earliest first, with UTC times and the resources each booking
reserves. The counts use linked summary tiles with a decorative icon; a
permission-aware quick-actions panel links to the create forms the account may
use. The current period, pending tasks and scheduling conflicts remain
roadmap items: the academic module has no notion of a current period, and no
task or conflict query exists. Do not fake those blocks.

## 2. Institution structure

### Purpose
Browse and maintain the institution's organizational hierarchy.

### Main view
- Tree or hierarchical list of organizational units.
- Unit name and type.
- Parent relationship.
- Active/inactive state.
- Create, edit, view, and deactivate actions according to permissions.

### XML configuration
- Provide an import action.
- Show validation results before applying changes.
- Distinguish XML/schema errors from semantic/business validation errors.
- Show the affected units and explain invalid parent-child relationships.
- Require confirmation before applying a valid import.

### Setup assistant
`/app/institution/setup` creates the institution on first launch and edits its
architecture later. Five steps: institution details, unit types (optionally from
a bundled template), the relation matrix (one checkbox per parent and child type,
never on the diagonal), the first top-level units, and a review that lists the
changes and every rule problem before the final button applies them. Nothing is
saved before that button. A type or relation that existing units use is marked,
and its removal is refused on the review step. The assistant needs
`institution:write`.

### Implementation status
The page shows, in this order and always expanded: unit types, allowed
relations, the hierarchy with the details of the selected unit, and the
institution settings. Links at the top lead to each section. Below 720px the
hierarchy diagram becomes an indented list with the same actions, and the
legend says so. Feedback appears in
the section it concerns.

The "Import XML" section checks a file before anything changes. The report
separates XML syntax, schema (`institution.xsd`) and business rule problems.
Each problem shows its line and column and the name of the broken rule; a
business rule problem names the unit or type. A valid file lists the changes
and the units added or removed, and is applied only after a confirmation.

The "History" section lists the stored versions with their UTC save time. A
preview lists the units a restore would add back, remove or change, and the
restore asks for a confirmation.

## 3. People

### Purpose
Find and manage students, professors, and staff.

### Main view
- Search by name or institutional identifier.
- Filters appropriate to the selected person type.
- Table columns should include identifier, name, relevant academic/organizational context, and status.
- Profile/detail page for a selected person.

### Behavior
- Make the distinction between a Person record and a login UserAccount clear.
- Do not imply that every person has a login account.
- Account management actions belong to authorized security workflows.

## 4. Academic

### Purpose
Manage academic periods, groups, courses, programs, program versions, and enrollments.

### Main pages
- Academic periods.
- Student groups.
- Courses.
- Course offerings.
- Academic programs and program versions.
- Program enrollments.

### Behavior
- Clearly distinguish a Course (catalog concept) from a CourseOffering (a course delivered in a particular academic context).
- Show relationships and status without requiring users to infer them from IDs.
- Avoid presenting future roadmap features as available in the MVP.

## 5. Scheduling — teaching timetable

### Purpose
Schedule regular teaching sessions and detect resource conflicts.

### Main view
- Weekly or daily calendar on desktop.
- Group, teacher, and room perspectives.
- Filters for academic period, course, group, teacher, and room as applicable.
- List alternative on mobile.

### Create/edit session
Fields:
- Course offering.
- Group.
- Teacher.
- Room.
- Date.
- Start time.
- End time.

### Validation
Check room, teacher, and group overlap. Explain each conflict clearly. A failed validation must not create a confirmed booking.

### Implementation status
The page is currently a room register with a read-only booking list. Rooms can
be created. Each booking shows its owner, the reserved resources (room codes),
the UTC time range and the status.

The weekly or daily calendar, the group, teacher and room perspectives, the
filters, the create/edit session form and the on-page conflict explanation are
roadmap items. They need course offerings, student groups, teaching sessions and
a conflict query that the backend does not have yet. Until then the page must
not imply that a timetable or a booking action exists. Exam sessions already
create bookings through the scheduling service.

## 6. Examinations

### Purpose
Create assessments, manage exam sessions, and identify eligible candidates.

### Main pages
- Assessment list.
- Assessment detail.
- Exam session list/calendar.
- Candidate/eligibility view.

### Exam session
Capture the assessment, date, start/end time, room, supervisors, and candidate scope as required by the domain model.

### Behavior
- Reuse the same scheduling concepts and conflict feedback used by teaching timetable.
- Make candidate eligibility visible before finalizing the session.
- Do not silently include ineligible candidates.

### Implementation status
Exam sessions persist and `/app/exam-sessions` can schedule, search, replace
invigilators and cancel them. The schedule form offers the known assessment
definitions and the list resolves each stored id to its title, marking an id
with no definition as unknown. `/app/examinations` is a read-only session list
with UTC times.

The assessment list and creation form are at `/app/assessments`. It lists each
definition with its course, type, maximum score, duration and status. A failed
creation returns HTTP 400 with the entered values and a field-error summary.
Accounts with only the read permission see the list without the form, and the
server refuses their POST. The assessment detail page, the candidate/eligibility
view and a session calendar remain roadmap items; eligibility exists in the
application layer but has no page yet.

## 7. Results

### Purpose
Record, validate, and consult assessment results.

### Main view
- Assessment and session context.
- Candidate list.
- Mark/result entry where permitted.
- Draft/submitted/validated state as supported by backend workflow.

### Behavior
- Clearly identify the assessment, course, period, and candidate.
- Validate input on the server.
- Make the difference between saving a draft and validating/publishing results explicit.
- Do not introduce averages, weighting, ranking, or retake workflows unless they are explicitly included in the release scope.

### Implementation status
`/app/results` lists each exam session with the number of results recorded for
its assessment, using `ResultService`. The page never shows a mark that was not
stored.

`/app/results/entry?sessionId=…` is the bulk entry page. It lists every
candidate linked to the session, the assessment maximum score and the existing
result if there is one. A candidate who is no longer eligible stays visible with
the reason and has no inputs. The form saves all rows in one request; each row
is saved on its own, so a rejected row keeps the rows already saved. Rows left
as "Not entered" are skipped, unchanged rows are not sent again, and each row
shows its outcome or error beside the candidate. Entry and correction require
`assessment:write`, and a cancelled session cannot receive results.

`/app/results/detail?id=…` shows one stored result read-only: the assessment,
candidate, status, score and maximum, who entered it and when it was last
updated, followed by the correction trail oldest first. The first previous
value is the mark entered before any correction. Entry and correction remain on
the session entry page; the detail page never edits.

The model stores final results only: there is no draft, submitted or validated
state to display. Those states, averages, weighting and ranking stay out of the
release until they are explicitly added. A candidate-level result list has no
page yet.

## 8. Security

### Purpose
Manage login accounts, roles, and permissions.

### Behavior
- Separate person identity from login account.
- Show role assignments and account status.
- Never display password values or password hashes.
- Enforce all authorization on the server.
- Navigation visibility is only a usability aid, not a security boundary.

### Implementation status
The page leads with the invitation workflow: an email address and a role produce a link the
administrator copies and sends, because the application has no mail server. Accounts are listed
with display name, username, roles and status. Invitations are listed with the invited address,
role, inviter, dates, status, and copy and revoke actions. Creating an account with a password
directly stays available in a collapsed secondary section. The public join page explains an
expired, revoked or already used link instead of showing the form.
