# Shell and page audit, December 2026 (SH-2)

This audit checks the real application against the 37 points of
[`docs/design/UX_RULES.md`](../design/UX_RULES.md) and against the shared components in
[`docs/design/COMPONENT_CATALOG.md`](../design/COMPONENT_CATALOG.md). A point is marked only when
it was really tried.

## How the audit was run

- **Code:** `dev` at `dd08c82` (merge of PR #260), built and deployed with the local Compose stack.
- **Browser:** Chromium 140 (Playwright 1.55), French interface.
- **Widths:** 1280 px (desktop), 768 px (tablet), 375 px (phone).
- **Pages:** the login page and every link in the administrator menu: Overview, Institution
  structure, People, Academic, Exams, Results, Scheduling and Security. The 403 page was opened
  with a student account.
- **Measured by script on every page and width:**
  - page-level horizontal overflow;
  - number of `h1` elements and skipped heading levels;
  - landmarks;
  - controls without an accessible name;
  - controls smaller than 44 px;
  - visible UUIDs, raw message keys and raw ISO date-times;
  - the focus ring on the first 12 Tab stops.
- **Tried by hand, with the keyboard only:**
  - the sidebar and the phone drawer;
  - two dialogs;
  - a POST without a CSRF token;
  - a student account on three protected pages, a protected POST and the search API.
- **Contrast:** computed from the colors in `tokens.css`.

Data on the local database: one institution, three students, one course, one period, one
program, three rooms and four bookings.

Results: **20 pass**, **13 need a fix**, **4 do not apply** (no such feature yet). For each fix,
the table names the branch that fixes it, or says "open".

## Results

### Visual hierarchy

| # | Point | Result | What was seen |
| --- | --- | --- | --- |
| 1 | Clear identity, title and academic context | Pass | Every page has one `h1` and a breadcrumb. The current period is not shown in the page header; the plan does not ask for it. |
| 2 | Light navigation, blue and gold accent, tinted cards | Pass | See [overview](shell-audit-2026-12/overview-1280.png). |
| 3 | Overview counts use real data | Pass | 3 students, 1 course, 1 period, 1 program, 3 rooms and 4 bookings match the database. |
| 4 | Period comparisons name the period | Does not apply | The overview has no comparison. |
| 5 | Sidebar show/hide control is visible, with its state | **Fix** | From 768 px up there is **no button** to collapse the sidebar ([capture](shell-audit-2026-12/no-sidebar-toggle-768.png)). A browser that stored the collapsed state stays stuck in it. The phone button is correct (`aria-expanded`, `aria-controls`). Fixed by `feature/shell-navigation-a11y` (SH-1). |
| 6 | Compact icons keep names and tooltips | **Fix** | The labels and tooltips of the collapsed rail were lost in a merge (`047f05f`). Fixed by `feature/shell-navigation-a11y` (SH-1). |
| 7 | Tables or lists where comparison matters | Pass | All list pages use tables. |
| 8 | Text readable on white, tints, blue and gold | Pass | Text on white 19.2:1, muted text 6.0:1, links 6.6:1, white on blue 6.6:1, text on gold 8.0:1, muted text on pale gold 5.4:1, status texts 5.0 to 6.1:1. |

### Task and feedback

| # | Point | Result | What was seen |
| --- | --- | --- | --- |
| 9 | Primary action and outcome are clear | Pass | Each form has one primary button and a message after the action. The overview still shows the "Quick actions" and "Upcoming bookings" panels; `feature/shell-dashboard-cleanup` (SH-4) removes them. |
| 10 | Empty, no-result, error and unavailable states | Pass | Empty days in the room calendar say "No booking this day". Lists show their count. |
| 11 | Validation explains and keeps safe input | **Fix** | Validation messages are clear, but a refused session plan loses the entered course, room, date and times. Fixed by `feature/scheduling-booking-forms` (SCH-1). |
| 12 | Success only after the server confirms | Pass | Success messages come after the redirect. Soft forms wait for the server answer. |
| 13 | Consequential actions name the object and the consequence | **Fix** | The cancel dialog explains the consequence well, but names the session by its UUID ([capture](shell-audit-2026-12/exam-cancel-dialog-375.png)). Open, for EXM-2. |
| 14 | Status not shown by color alone | Pass | Every badge has a text ("Actif", "Confirmée"). No empty badge on any page. |
| 15 | Dates, times and time zones are clear | **Fix** | Tables say "(UTC)". The exam wizard shows raw times ("2027-01-15T09:00"), and the French week label shows "19 déc..". The week label is fixed by SCH-1. The wizard is open, for EXM-2. |

### Accessibility

| # | Point | Result | What was seen |
| --- | --- | --- | --- |
| 16 | Landmarks and headings show the structure | **Fix** | Every page has one `main`, a `header` and labelled `nav` elements, with no skipped heading level. One broken reference: on Security, the account section has `aria-labelledby="create-account-title"`, but no element has that id. Open. |
| 17 | Every control has a label or an accessible name | Pass | The script flagged fields on People and Security. Checked by hand: all of them have a `<label>`; they sit in a closed `<details>`. |
| 18 | Keyboard works and focus stays visible | **Fix** | The first 12 Tab stops of all 8 pages show the focus ring and stay in view. But the assessment **Edit** button does nothing: a script error ("Cannot set properties of null") stops it. Fixed by `feature/assessment-pages-cleanup` (ASM-3). Moving a booking by drag and drop has no keyboard way; open. |
| 19 | Contrast checked for text, controls, focus and status | **Fix** | Text and control borders pass: control border 3.4:1. The gold accent `#E2991C` on white is only 2.4:1, below 3:1 for a graphic. Check every place where gold alone marks a state. Open; a token change needs Sergio. |
| 20 | Dialog keeps focus and returns it | **Fix** | The exam cancel dialog passes: focus starts on "Keep the session", Tab stays inside, Escape closes it and focus returns to the trigger. The assessment edit dialog never opens (see 18). Fixed by ASM-3. |
| 21 | Important changes are announced | Pass | Messages after an action use `role="status"` or `role="alert"`; the invitation copy uses `aria-live`. Announcement of search suggestions was not tried. |
| 22 | Motion respects reduced motion | Pass | The style sheets contain a `prefers-reduced-motion` rule. |
| 23 | Touch targets of 44 px | **Fix** | Below 44 px on every page: FR and EN (32 px), Sign out (32 px), skip link (42 px), breadcrumb links (20 px) and small table buttons (32 to 40 px). Open; the sizes come from the tokens (`--dess-control-height-sm`), so this needs Sergio. |

### Responsive behavior

| # | Point | Result | What was seen |
| --- | --- | --- | --- |
| 24 | No page-level horizontal overflow | Pass | 0 px of overflow on all 9 pages at the three widths. |
| 25 | Navigation stays reachable when collapsed | Pass | The phone drawer opens from the top bar. On desktop the sidebar stays open, because it cannot be collapsed (see 5). |
| 26 | Rail and drawer work with the keyboard; closing returns focus | **Fix** | Phone drawer: closed at the start; Enter opens it; the page behind becomes `inert`; Tab stays in the drawer; Escape closes it and focus returns to the button ([capture](shell-audit-2026-12/phone-drawer-375.png)). The desktop rail cannot be tried (see 5). Fixed by SH-1. |
| 27 | Summary cards reflow without shrinking their text | **Fix** | At 768 px the card descriptions are cut with an ellipsis ("Annuaire des person…"). Open. |
| 28 | Analytics filters, charts and legends stay visible | Does not apply | No chart in the application. |
| 29 | Wide tables scroll in their own region or have an alternative | Pass | Every table sits in a scrolling wrapper. Several branches also stack them on phones (`table-stack`). |
| 30 | Scheduling has a chronological list | Pass | Below 768 px the class timetable becomes one column, day after day. |
| 31 | Charts and result summaries stay clear when stacked | Does not apply | No chart or result summary yet. |
| 32 | Dialogs fit the viewport and work with the keyboard | Pass | The cancel dialog measures 337 × 391 px in a 375 × 800 window and works with the keyboard. |

### Trust and access

| # | Point | Result | What was seen |
| --- | --- | --- | --- |
| 33 | The server checks every protected action | Pass | A student gets 403 on Security, People and the room form, on a protected POST, and on `/api/search/students` (JSON `FORBIDDEN`). |
| 34 | Untrusted content is encoded | **Fix** | Names such as "###" and very long names show as text. But `fmt:message` with `fmt:param` does not escape its value, and Scheduling passes data through it. Fixed by SCH-1, which also adds a guard test. |
| 35 | Forms use CSRF protection | Pass | A POST without a token, and a POST with a wrong token, both get 403. |
| 36 | A conflict or failed save never looks confirmed | Pass | A refused plan shows an error, and nothing is saved. |
| 37 | Repeated submission cannot cause a harmful duplicate | Does not apply | Double click was not tried. Only 9 of the 68 POST forms use the soft-form guard, which disables the button. The exam wizard could book a room twice after a failed creation; `feature/quality-room-capacity` (QUA-3) fixes that case. To try in QUA-1. |

## Other findings (rules R1 to R5 of the task plan)

| Page | Finding | Status |
| --- | --- | --- |
| Overview | Shows the institution code "EXAMPLE_SCHOOL" (R1). | Open |
| Academic | The course table shows an "Id" column with the UUID ([capture](shell-audit-2026-12/academic-course-id-1280.png)) (R1). | Fixed by `feature/people-pages-cleanup` |
| Exams | Sessions are listed and searched by UUID (R1, R2). | Open, EXM-2 |
| 403 page | Shows "Statut 403" and the English server reason "Forbidden" under the French text ([capture](shell-audit-2026-12/access-denied-403.png)) (R5). | Open |
| Assessments | "Edit", "Deactivate" and "Reactivate" are in English (R5). | Fixed by ASM-3 |
| Security | The role list of the account form shows "Choose a role" twice: the page adds it, and the view list already holds it. | Open |

## Summary of open points

These points have no branch yet:
- 13 and the Exams findings: name exam sessions without their UUID (EXM-2).
- 15: format the exam wizard times (EXM-2).
- 16: the broken `aria-labelledby` on Security.
- 18: give the booking move a keyboard way.
- 19 and 23: the gold contrast and the 32 px control height. Both are token decisions for Sergio.
- 27: the card text is cut at 768 px.
- The R1 and R5 findings above: the institution code on the overview, the 403 page text and the
  repeated "Choose a role" option.
