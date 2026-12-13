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
Show the institution's unit tree and let authorized users change its units.

### Institution page (`/app/institution`)
- Before setup: one button, "Set up the institution". Readers see one line saying
  it is not set up.
- After setup: the unit tree only. Each line shows the unit name and its type.
- Selecting a unit opens a side panel: edit name, code, description and attribute
  values, add a child unit, or delete the unit (refused while it has children).
- "Add unit" adds a root unit. The type list only offers types the parent allows.
- "Edit structure" opens the setup pages. "Reset institution" deletes the whole
  configuration after a confirmation; the file is kept as `institution.xml.bak`.
- No help paragraphs, no footer notes, no history.

### Setup pages (`/app/institution/setup`)
Three steps, used for the first setup and for "Edit structure":

1. Institution: name, code, description. On first setup only, an XML file can be
   imported instead; every problem is listed and nothing is saved if one exists.
   In edit mode the step offers "Download XML".
2. Unit types: add or remove types (a type used by units cannot be removed), and
   the attributes of each type (name, key, value type, required). A template can
   fill the types and relations on first setup.
3. Relations: one checkbox per parent and child type, never on the diagonal.
   Ticking `A contains B` disables `B contains A`. A relation used by units stays
   ticked and disabled. The final button saves the whole draft after full
   validation; problems are listed on this step.

Nothing is saved before the final button. The pages need `institution:write`.

## 3. People

### Purpose
Find and manage students, professors, and staff.

### Main view
- Search by name or institutional identifier.
- Filters appropriate to the selected person type.
- 25 rows per page; paging keeps the active search and inactive filter.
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

### Implementation status
`/app/academic` lists periods, programs and courses, and each program links to
`/app/academic/programs?programId=…`. That page lists the program versions with
their effective dates and status, creates versions, activates a draft version and
archives a version. It also lists the enrollments of the selected version and
enrolls a student in an active version. Every write goes through the academic
application services; the page never changes a status or an enrollment itself.

The same page shows the curriculum of the selected version: its modules (courses)
with their credits, the prerequisites of each course, the credit total and the
declared minimum and maximum. An administrator can add or remove a module and
change the credit range. The academic service refuses a change that would move
the total outside the declared range and the page shows the localized reason.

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
The rooms list shows each room with its next active bookings (time, course or
class, and an explicit "in progress" label) and becomes a labelled stacked list
on small screens. The availability section names the selected room and day,
offers previous/next day links and a date picker, highlights the selected day in
the Monday-to-Saturday calendar and replaces the calendar with a readable list
at 375 px. Selecting a class shows its current teaching sessions with course
code and title, UTC time range, room and cancellation status. The group
perspective is available; teacher perspective, timetable filters and a session
create/edit form remain roadmap work. The menu offers a JSON download of the
rooms, teachers and groups with their busy intervals for a future solver; the
format is documented in `docs/timetable-constraints.md`. Exam sessions continue
to reserve rooms through the scheduling service.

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

The assessment list is at `/app/assessments`. It lists each definition with
its course, class group, type, maximum score, duration and status, and
filters by type, course and class group through the URL
(`?type=EXAM&course=<id>&group=<id>`), so reloading the URL
restores the filters; an unknown filter value matches nothing, and a filtered
empty list offers to clear the filters. There is no period filter: an
assessment has no period link. Creation happens in a dialog opened by the
Create assessment button, not in an inline form. The dialog offers an
optional class group selection ("No class group" is the explicit empty
choice, so creation works before any group exists); the edit dialog offers
the same selection prefilled. An unknown group is a field error and the
dialog reopens with the entered values. Each row offers Edit, in a
prefilled dialog, plus Deactivate or Reactivate behind a confirmation
dialog; an assessment is never deleted, deactivation keeps existing results
and stops new ones, and the maximum score cannot be lowered below the
highest existing result. A failed creation or edit returns HTTP 400 and
reopens the dialog with the entered values and a field-error summary.
Successful actions redirect back to the list, keeping the filters. Accounts
with only the read permission see the list and the filters without the
write buttons or the dialogs, and the server refuses their POST. Each row
also links to the candidate/eligibility view,
`/app/eligibility?assessment=<id>`, readable with `assessment:read`. It
shows the assessment context, including its class group when one is named
and whether each student is a current member of that group, and checks
every student through the eligibility service. Group membership is shown
as information only; it does not change the eligibility outcome. — the candidate source is all students, not a session
candidate list, because sessions usually have no linked candidates yet.
Eligible and ineligible students appear in separate tables with counts; an
ineligible student carries the reason sentence from the single presenter,
and no student is shown eligible unless the service declares it. An
inactive assessment makes every student ineligible, with that reason shown.
Prerequisites of the course are listed as information only; eligibility
does not reject on them yet. With no students, the page explains to add
students in People first. The assessment detail page and a session calendar
remain roadmap items.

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
