# DESS Page Specifications

This document defines user-facing behavior. It is not a database schema,
server contract, or implementation inventory. Target behavior does not imply
that a feature is already available. Current-boundary notes were carried
forward from the previous version and were not independently verified during
this design refactor.

## Specification coverage

| Area | Specification depth |
|---|---|
| Overview | Defined at a high level |
| Institution structure and setup | Detailed |
| People | Outline; workflows need decisions |
| Academic management | Outline; page-level behavior needs decisions |
| Teaching schedule | Target behavior defined; current page is limited |
| Assessments, exams, and eligibility | Mixed: current behavior and target gaps |
| Results | Current workflow defined; future result states excluded |
| Security | Outline |

When a page is not specified, do not fill the gap with a familiar dashboard
pattern. Record the decision needed and resolve it with the product owner.

## 1. Overview

### Purpose

Give staff a clear view of the institution and academic work that needs
attention.

### Layout and content

- Start with an institution banner showing the institution name and available
  context. Keep it compact enough to leave room for useful analytics.
- Use a collapsible sidebar: expanded with labels on wide screens, a compact
  icon rail when collapsed, and an off-canvas drawer on phones. Keep the
  show/hide control visible and accessible.
- Follow with a row of useful service counts. Each card has an icon, a strong
  count, a direct label, and a link when a relevant list exists.
- Show period-over-period changes only when the data source has comparable
  values. Label the comparison period; omit the delta when history is not
  available.
- Place analytical panels below the count row: a trend or distribution chart
  beside an operational list or table when both fit. Stack them on narrow
  screens and include text summaries for charts.
- Keep the navigation rail light, with a blue active state and a clear
  selected label.
- Do not copy sample figures, billing tables, or contact details from the
  reference. Do not show fabricated metrics or placeholder charts.

### Data behavior

- Show upcoming teaching or exam sessions, the current academic period,
  pending actions, or conflict summaries only when DESS can supply that data.
- Each real summary links to the relevant list or filter.
- Explain when there are no upcoming events or pending actions.

### Current boundary

The previous document records available service counts and the next six active
bookings with their time and reserved resources. It does not record a current
period, task list, or conflict summary. Recheck this snapshot before treating
it as current.

The previous specification does not define historical snapshots for trends.
Do not show percentage changes until comparable history is available.

## 2. Institution structure

### Purpose

Help authorized staff understand and maintain the institution's unit tree.

### Structure page

- Before setup, offer setup to authorized users.
- After setup, the units are a node graph: each node shows the unit name and
  its type, and an edge joins a unit to its parent.
- A "+" button hangs under each node on a short line, and the edges to its
  children start below it. It appears only when the unit's type can contain
  another type. When exactly one type fits, the button names it ("+ Mention")
  and the form has no type choice. A dashed "Add unit" node adds a root unit
  with a top-level type (a type that no other type contains).
- Selecting a node opens a side panel: edit fields and attribute values, or
  delete the unit when it has no children.
- Confirm a reset and explain its effect.
- The graph scrolls inside its own box on narrow screens; the page never
  scrolls sideways. The side panel moves below the graph under 1100px.

### Setup

Two steps for first setup and later structure changes:

1. **Institution:** name, code, and description. First setup may import XML;
   list all import problems and save nothing when validation fails. In edit
   mode, offer XML export.
2. **Structure:** unit types and relations together, as a node graph. Each
   edge is an allowed relation. The "+ Child type" button under a type creates
   a child type and its relation at once; a dashed "Add type" node creates a type without
   parent. Selecting a type opens a side panel: rename it, choose what it can
   contain, define its attributes, or remove it when no unit uses it. A type
   never contains itself, and when A contains B the box for B contains A is
   disabled with the reason. A relation used by units stays ticked and
   disabled. A starter template is offered while no unit exists, and "Clear
   the structure" removes every type and relation to stop using it.

Users never type a code or a key: codes of the institution, types and units,
and attribute keys, are generated from the names, without accents, with a
number added when one is taken. A unit keeps its code when it is renamed.
Attributes are always text. Every name needs at least one letter and may only
use letters, digits, spaces and `' - _ . , ( ) & /`; the module checks this
rule too, so an XML import cannot bypass it.

Keep the draft until final save. Validate the complete structure before
persisting it and show problems on the step. A failed save must leave the
existing configuration intact.

## 3. People

### Purpose

Help staff find and manage students, professors, and other staff.

### Main view
- Search by name or institutional identifier.
- Filters appropriate to the selected person type.
- 25 rows per page; paging keeps the active search and inactive filter.
- Table columns should include identifier, name, relevant academic/organizational context, and status.
- Profile/detail page for a selected person.

### Current outline

- Support search by name or institutional identifier.
- Show relevant academic or organizational context and status.
- Make clear that a person record and a login account are different.
- Keep account actions in the security workflow.

### Decisions still needed

Page-level flows, profile details, create/edit/deactivation behavior, filters,
empty states, and validation outcomes are not specified here. Do not invent
them.

## 4. Academic management

### Purpose

Manage academic periods, groups, courses, offerings, programs, program
versions, and enrollments.

### Current outline

- Distinguish a Course, which describes a reusable subject, from a
  CourseOffering, which describes that course delivered in an academic
  context.
- Show relationships and status in words; do not make users infer them from
  identifiers.
- Keep management pages table-first, with filters and summary cards only when
  they support a real decision.
- Do not present roadmap capabilities as available.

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

### Decisions still needed

Page-level content and workflows for periods, groups, courses, offerings,
programs, versions, and enrollments need separate product decisions. Specify
their empty, error, and success states before redesigning them.

## 5. Teaching schedule

### Purpose

Schedule teaching sessions and detect room, teacher, and group conflicts.

### Target behavior

- Offer group, teacher, and room perspectives where relevant.
- Provide weekly or daily desktop views and a chronological list on phones.
- Make the selected perspective, date range, and filters obvious.
- Show the course offering, group, teacher, room, date, and time that apply.
- Validate resource availability and time range before saving.
- Explain each conflict and offer a correction path when one is clear.
- Never show a failed or unvalidated booking as confirmed.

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

## 6. Assessments and exam sessions

### Purpose

Define assessments, schedule exam sessions, and make candidate eligibility
understandable.

### Assessment list

- Show the course, optional group, assessment type, maximum score, duration,
  and status.
- Support the documented filters for type, course, and group. An unknown
  filter must not silently behave as no filter.
- Create and edit assessments in a clear form. Preserve entered values and
  explain field errors after a failed submission.
- Confirm deactivation and reactivation. Do not imply an assessment can be
  deleted.
- Keep existing results valid when an assessment is deactivated. Do not allow
  the maximum score to be lowered below an existing result.

### Exams hub and pending requests

- Limit what one page does. The exams hub is navigation only: airy cards
  to assessments, session scheduling, sessions, pending requests and
  results, each opening its dedicated page. No list, table, form or
  business section is stacked under the hub cards.
- The pending requests card carries a red count badge for requests in
  the signed in account scope. It opens a dedicated pending requests
  page, never a sidebar entry and never a section under the hub.
- The pending requests page has one job: list pending professor session
  requests as airy cards, professor, exam, hierarchy, local schedule,
  room and status, then open the requested session detail. No table.
- Approval or disapproval with a reason happens only in the requested
  session detail, with the information needed for that decision.

### Exam sessions

- Identify the assessment, date, start and end time, room, supervisors, and
  candidate scope.
- Support scheduling, search, invigilator changes, and cancellation.
- Show an unknown assessment reference clearly instead of presenting a
  misleading title.
- The session list searches by exam, course, room and invigilator, filters by
  status, period, room and exam, shows the next sessions first, paginates,
  and keeps the session identifier secondary and copyable. On phones each
  session is a stacked card with visible actions.
- All exam times are entered and shown in Madagascar local time
  (`Indian/Antananarivo`) and stored in UTC. The page states the timezone.

### Exam detail
- Opening an exam shows its summary (course, group, type, duration, maximum
  score, status) and its own sessions, in start order.
- One primary action plans a new session for this exam, with the exam already
  chosen in the wizard. An exam without sessions shows an empty state with
  that same action.
- The exam list and the exams hub link here. The detail page reads the exam
  definition; it does not edit definitions, eligibility or results.

### Session detail
- One session page shows the exam, room and capacity, local start and end,
  and candidate count, with links back to the exam, the session list, the
  seating plan and the results.
- Candidates and invigilators are editable here with search, counters and
  select-all controls. Invigilators are ranked for this room and time:
  free, already in this room on another exam, then blocked with place and
  local time named. Saving rechecks combined room capacity and the
  invigilator rule.
- Rescheduling is a form (local start, local end, then ranked rooms), not
  drag and drop only. Cancellation asks for confirmation naming the exam.
  A cancelled session is read-only.
- The scheduling wizard order is exam, candidates, room and time,
  invigilators, review. Candidates come before the room so the exact
  student count is known. Invigilators come after room and time, in the
  next-to-last step, because one professor may cover several overlapping
  exams in the same room. Going back keeps candidates, invigilators, room
  and times already chosen. The draft remembers every criterion exactly
  as typed, date, start, end, duration and room included, across back
  navigation, step links, room re-ranking, applied proposals and page
  reload in the same session. No summary block repeats on each step: step
  titles and progress, the exact candidate count at the room step, one
  short room and time line at the invigilator step, and the full recap
  only at review. Changing a criterion re-ranks rooms without clearing
  the others; a kept room that no longer fits is named with its reason
  and the typed times stay. Kept invigilators are ranked again after a
  slot change and blocked ones are named, never dropped silently. There
  is no temporary hold: the room is confirmed only at creation, the
  review step says so, a final room conflict returns to step 3 with every
  criterion kept and alternative slots, and a final invigilator conflict
  returns to step 4.
- Room choice is a visible process, never a bare select, in rescheduling
  and in the wizard room step: pick the date and times first, then rooms
  are ranked as cards (free rooms that fit first, tightest first, then
  shareable with exact seats left, then blocked: class occupation, full,
  too small), each with code, name, usable seats, defined architecture or
  default plan, the state in words and the blocking reason with local
  times. A day timeline bar (gold frame for the requested range, named
  exam and class blocks) plus a text list shows the day; on phones the
  list replaces the bar. Selection is a radio card, click or keyboard,
  and confirmation stays disabled until a fitting room is chosen.
- When no room fits, or on request, up to five concrete alternative
  slots of the same duration are proposed: weekdays, 7:00 to 18:00
  Madagascar local time, never in the past, within 14 days after the
  requested day, each with date, times, room, seats and a short ranking
  reason. One click fills date, times and room in the form and saves
  nothing. Rescheduling excludes the session itself and flags a current
  invigilator who is busy at a proposed slot, unless that exam is in the
  proposed room itself; creation always ranks on the exact candidate
  count chosen at step 2, zero included. Creation proposals rank on room
  and capacity and say invigilators are chosen and checked next; kept
  invigilators from a back navigation are ranked again at step 4.

### Shared room and seating plan
- Several exam sessions at different levels may share one room at overlapping
  times while their combined candidate count fits the room capacity. A
  teaching session in the room stays a conflict. One invigilator may
  cover several overlapping exam sessions in the same room, because they
  supervise the whole room; another room or a teaching session at the
  same time stays blocked with place and time named. Cancelling one
  shared session does not free the invigilator while another session in
  the room still keeps them.
- The seating plan is common to the sessions sharing the room: board, door,
  aisles, rows, desk-and-chair icons, seat numbers, occupant name and real
  level or group label, legend, counters and remaining seats.
- Room architecture is configurable per room (row lengths, aisle positions,
  blocked seats). Without a defined architecture a simple default plan is
  used and labelled as such. Irregular rows and aisles are supported.
- Manual assignment (assign, remove, swap) is always available and
  prioritized. Automatic filling is optional, previews before applying,
  alternates levels only when several levels or sessions are really present,
  and otherwise offers simple alphabetical, spaced or row-by-row modes.
- The simple case stays simple: one session, one level, unknown group or
  default architecture must not add multi-level controls or an invented
  level label.

### Student exam view
- In My exams and in the dashboard next exams, the student sees only their
  own seat number, or a clear "seat not assigned yet" text. The other
  candidates and the full room plan are never shown to a student, even when
  several levels share the room.
- A cancelled future session stays visible with a cancelled status in
  words; a rescheduled session shows its new Madagascar local time.
- Student results show a result only after the whole result set of its
  assessment is published. Before publication there is no score and no
  result status, in the list or in the dashboard count, and the empty state
  says that no result is published yet.

### Professor exam view
- A professor without the administrator role lands in a dedicated exam
  space with its own sidebar menu, never on the administrative overview,
  and the menu does not offer the full people list.
- The home list shows only the sessions this professor invigilates, next
  ones first, with Madagascar local time, room, exam, course, candidate
  count, session status in words and results publication state.
- The session detail is read only: candidates with their seats, the shared
  room plan in icons, a printable plan and seat list, the other
  invigilators, and the publication state of the linked assessment. There
  is no score entry and no publication action, and no course, group or
  teaching session in this space.
- The account is linked to the professor profile by email, like the
  student space. A missing profile shows a clear message. A session this
  professor does not invigilate is refused even by direct address, and a
  non-administrator professor is restricted to this space by route, not
  only by menu.

### Eligibility

- Explain which assessment is being checked and show eligible and ineligible
  students separately, with counts.
- Use the eligibility decision as the source of the result. Show a reason for
  each ineligible student.
- When an assessment names a group, show membership as context; membership
  does not itself change eligibility.
- Course prerequisites are informational unless eligibility rules are
  explicitly changed.
- An inactive assessment makes all students ineligible. An empty student list
  should explain where staff can add students.

### Current boundary

The previous document records eligibility over all students rather than a
session-specific candidate list. The exam detail and session detail pages
above are specified; a session calendar view remains unspecified. Recheck
these details against the approved release scope before implementation.

## 7. Results

### Purpose

Record, correct, and consult final assessment results.

### Current workflow

- The results list identifies each exam session and the number of recorded
  results. Never show a mark that was not stored.
- Bulk entry shows each session candidate, the maximum score, and any existing
  result. Keep an ineligible candidate visible with the reason, but do not
  offer an input for that candidate.
- Show each row's save result or error beside that candidate. A rejected row
  must not hide successful saves on other rows. Skip unchanged and unentered
  values.
- A result detail view is read-only and shows the assessment, candidate,
  status, score, maximum, last editor, update time, and correction history.
- Publishing results asks for confirmation first, naming the exam, the number
  of results and the number of deliveries that will be created, and guards
  against double submission.

### Release boundary

The model stores final results only. Do not show draft, submitted, or validated
states. A candidate-level result list, averages, weighting, ranking, and
retakes are outside the specified release.

## 8. Security

### Purpose

Let administrators manage accounts, roles, and invitations without confusing
accounts with person records.

### Current outline

- Show account display name, username, roles, and status.
- Lead with the invitation flow: an administrator enters an email and role,
  then copies and sends the generated link because the application has no mail
  server.
- Show invitation address, role, inviter, dates, and status, with copy and
  revoke actions.
- Keep direct account creation secondary.
- Explain an expired, revoked, or used invitation link instead of showing the
  join form.
- Do not expose passwords or password hashes.

## Coverage gaps

Authentication pages, person details and editing, and page-level academic
workflows do not yet have complete specifications. Resolve their user-facing
requirements before treating this document as complete application coverage.

## Professor courses and session requests

- Mes cours lists only course offerings where the signed-in professor is an
  assigned teacher, co-teaching included. Each course shows its full
  hierarchy path: university, faculty, mention, parcours, level and group.
- A professor requests a session only for an existing active assessment of
  a taught course. The form proposes the assessment duration as the initial
  end time, editable, ranked available rooms with the day timeline and slot
  proposals, eligible candidates only, and proposed invigilators.
- A pending request reserves nothing. The professor sees Pending, Approved
  or Rejected, with the rejection reason.
- Administrators decide requests under Examens, Demandes de session. They
  can adjust room, time and invigilators before approval. Approval creates
  the real session with every conflict, capacity, shared room, shared
  invigilator, hierarchy and eligibility check. A scoped administrator
  only sees requests inside the assigned unit.
- An assessment cannot be created or edited without a valid hierarchy
  path, and an exam session cannot be created or edited without at least
  one eligible candidate. Refusals name the reason in French and English.
