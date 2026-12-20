# DESS Component Catalog

This catalog defines the shared patterns for the light, responsive DESS
workspace. It describes their visual purpose and behavior, not JSP fragments,
Java view models, or CSS class names.

## Interaction states

Use only the states that apply to the component.

| State | Requirement |
|---|---|
| Default | Make the component's role and boundary clear. |
| Hover | Use a small visual change for hover-capable pointers; do not shift layout. |
| Pressed | Acknowledge an intentional action without changing its meaning. |
| Focus-visible | Keep keyboard focus clear against the component and its surroundings. |
| Disabled | Use only when a control is unavailable; explain why when useful. |
| Selected/current | Show selection clearly and use the correct semantic state. |
| Invalid | Explain the problem in text and associate it with the control. |

Use aria-current for the current navigation location. A button that expands or
collapses a region uses aria-expanded and aria-controls. Reserve aria-pressed
for a two-state action that does not show or hide a region. Use aria-selected
only for widgets whose semantics support it. These states are not
interchangeable.

## Application shell

### Sidebar

Use a near-white surface with the DESS mark, readable labels, and grouped
primary destinations. Show the active destination with a pale blue surface, a
blue icon and a semibold label.

Render the sidebar and the content as two separate rounded panels on the warm
canvas, with a visible gutter between them. The top bar belongs to the content
panel. On wide screens the rail toggle sits in the sidebar header, next to the
DESS mark; the content panel keeps only page context and account controls.

On wide screens, default to an expanded sidebar and keep a visible toggle in
both expanded and compact modes. Name it `Collapse navigation` while expanded
and `Expand navigation` while compact. Set aria-expanded to match the sidebar
state and aria-controls to the navigation region. In compact mode, every icon
retains an accessible name and gets a tooltip on hover and keyboard focus.

On tablet screens, allow the same expanded or compact modes. On phones, use a
drawer that is closed by default. Its visible toggle is named `Open navigation`
or `Close navigation` according to the action and exposes the drawer state
with aria-expanded and aria-controls. Escape closes the drawer and focus
returns to the opener.

### Global bar

Reserve the global bar for institution context, page title context, and
account-level controls. Keep page actions with the page that owns them. Do not
add notifications, contact details, or selectors without a real DESS task.
Below the desktop width, omit the page title context so the account controls
keep their space; the page header still shows the title.

### Institution banner

Use a wide banner to identify the institution on the overview page. A restrained
blue-to-gold gradient may provide the brand field. Show only available
institution details. Place white text on the blue region and dark text on the
gold region; do not lay text across a gradient without checking contrast.

On narrow screens, stack the identity and secondary details vertically.

### Page header and breadcrumb

Show one page title. Use a short description only when it clarifies the task.
Use breadcrumbs when the page has a meaningful hierarchy. Link navigable
ancestors and present the current location as text.

Put one primary action near the page title when it applies. Keep filters and
secondary actions near the content they affect.

## Overview components

### Summary card

Use a pale blue, gold, sage, or green tint to distinguish a small set of useful
counts. Each card has a prominent number, a plain label, and a relevant scope
or detail link. Add a small icon only when it helps identify the measure; do
not repeat icons as decoration. The label carries the meaning without the icon
or color.

Use up to four cards in one row on a wide desktop and up to two columns on a
tablet. Show fewer when that is all the real data supports. On a phone, use a
single column unless labels remain readable in two columns. Never shrink the
type or add filler cards to preserve a grid.

Show a comparison delta only when the previous period is defined and the
underlying values are comparable. State the comparison period in the card.
Use a direction marker plus text; green or gold color alone must not indicate
whether a value improved.

### Dashboard module

Group related data in a white panel with a light shadow and rounded corners.
Use a two-column layout for complementary lists, tables, or results when both
remain readable. Stack the modules on narrow screens.

### Chart and result summary

Use a chart only when it helps compare real values. Include date or period
filters where the dataset supports them. Include the same information in text
or a compact table; color alone must not distinguish outcomes. Do not render
an empty chart or comparison with invented data.

## Data and forms

### Data table

Use descriptive column headings, consistent alignment, and readable row
grouping. Show sort state accessibly. Add filters and pagination when they
help the user work with the dataset.

On narrow screens, keep horizontal scrolling inside the table region or show
a readable list alternative. Only make an overflowing region focusable when
keyboard scrolling is needed, and give that region an accessible name.

### Pagination

Show the current page, total pages or result count, previous/next controls, and
page size only when useful. Implemented as `pagination.jspf`: the page model
exposes `hasPrevious`, `pageLabel`, `hasNext`, `previousUrl` and `nextUrl`.
Pagination links keep the active search and filters.

### Filter bar

Keep common filters visible. Put infrequent filters behind a clearly named
control. Show active filters and provide a simple way to clear them. Preserve
filters when users return from a related action.

### Form field and validation

Give each field a visible label or accessible name. Mark required fields
consistently and explain the convention once. Put guidance and errors beside
the relevant field. Preserve safe entered values after a failed submission.

For several errors, show a summary near the form start and link each item to
its field. A native select suits a short list; use searchable selection only
when the larger list makes it necessary and the interaction remains
accessible.

### Search select
A combobox that loads its options from the server as the user types (`GET /api/search/<scope>?q=...&limit=...`), implemented once in `WEB-INF/views/components/search-select.jspf` with page-scoped vanilla JavaScript. The page never preloads the catalogue: an empty query returns no row, results are capped, and choosing a row writes a hidden input that the form posts, so server-side validation is unchanged. States: typing hint, searching, no match, failure, and clear. Keyboard: arrows move, Enter chooses, Escape closes. Always pair the icon-free listbox with a visible label; never use the typed text as the only value. In a form row, set the optional `searchClass` to `grow` so the field takes the free width like a growing native field. The component wires itself again on the `dess:content` event, so it keeps working after a soft form swaps the page.

### Date picker
Date first, times second. At step 3 of the exam scheduling wizard, after
exam and candidates, the wizard picks one Madagascar
local day (`Indian/Antananarivo`) in a month grid (past days and weekends
disabled, today ringed, chosen day accented with dark text and bold), then the
start and end times from labelled hour and minute selects. The page states
that times are Madagascar local time. The visible controls write the canonical
`yyyy-MM-ddTHH:mm` hidden inputs in local time; the server converts them to
UTC for storage and re-checks the past, weekend and ordering rules. Native
`datetime-local` inputs stay in a `noscript` block so the form still works
without JavaScript. Time selects use a quarter-hour step and invalid
options disappear, they are not merely disabled: end options are strictly
after the start, start options strictly before the end, minutes included.
Changing one side adjusts the other to the nearest valid quarter hour when
needed, without losing date, room or people criteria. A retained
non-quarter minute stays as an extra option. Displayed exam times are
Madagascar local time too.

### Date/time fields
Use explicit labels and unambiguous date/time formats. Exam and scheduling
pages state Madagascar local time (`Indian/Antananarivo`) beside the fields;
storage stays in UTC.

### Ranked invigilator choice
After room and time, invigilators are ranked cards, never a bare list:
free teachers first by lightest day load, then teachers already
invigilating another exam in the same room, then blocked teachers with
the other room or course and the local time named. Each card shows the
state in words, the reason, and the day load in sessions and total time.
Blocked teachers cannot be newly chosen. A kept choice that became
blocked after a slot change stays visible and checked so it can be
removed explicitly, never dropped silently. Search and a chosen counter
stay available, and touch targets stay at least 44 px.

### Exam seating plan
Show the room as it is: board at the front, door, aisles, rows, and one
desk-and-chair icon per seat with its number, the occupant initials and name,
and the real level or group label when one is known. Free, occupied, blocked,
proposed and selected seats differ by text label, border style and outline,
never by color alone. Group colors come from the `--dess-seat-*` tokens and
always sit next to the group name in the legend and on the seat.

The plan stays flexible. One session or one level shows no legend and no
level-alternation control. A room without a defined architecture uses a
simple default plan and says so, with a link to define the real architecture.
Rows may have different lengths, aisles may sit after any column, and blocked
seats keep their number. Manual assignment by click or keyboard is always
available and takes priority; automatic filling is optional, shows a preview
first, and cancelling the preview changes nothing. When several exam
sessions share one room at overlapping times, the plan is common to all of
them, with counters per level and in total, a candidate search that
highlights the seat, and a printable plan plus a list per level.

The same plan renders read only in the professor session detail: seats are
labelled blocks instead of buttons, the candidate search and the printable
plan and list stay, and no assignment control is shown. A student never
sees this plan; the student sees only their own seat number.

### Empty state

Say what is missing or why there are no matches. Offer the next useful action
when the user is allowed to take it. Keep the explanation concise.

## Feedback and confirmation

### Alert and status badge

Use text to explain the result. Use color and shape as additional signals.
Status names and meanings belong to the relevant page or domain, not to one
universal list. Map a status to a semantic color only when that meaning is
clear.

### Confirmation dialog

Use a modal for a short, consequential decision, not a multi-step workflow.
Name the affected object and consequence. Keep focus inside while the modal is
open, provide a cancel path, and return focus to the control that opened it.
A destructive action must not receive initial focus.

## Scheduling patterns

These patterns apply when a timetable workflow is in scope.

- Keep the selected group or teacher, room, date range, and filters visible.
- Each event identifies its time and the resource relevant to the current view.
- A conflict notice names the resource and overlapping time. Include details
  about the other session only when the user may see them.
- Never present an attempted or conflicted booking as confirmed.
- On a phone, provide a chronological list grouped by day.

## Naming and implementation

Suggested JSP fragments/tag files:
```text
WEB-INF/views/components/
├── head.jspf
├── sidebar.jsp
├── topbar.jsp
├── breadcrumb.jspf
├── page-header.jspf
├── flash.jsp
├── status-badge.jspf
├── empty-state.jspf
├── pagination.jspf
└── validation-summary.jspf
```

### Page view models

Application pages expose one `page` request attribute built under
`com.dess.platform.web.view`. A page view carries the shell (`PageChrome`), the
count labels, the empty states, the badges and typed rows. The JSP reads
`${page.*}` and keeps markup only; it does not build labels or choose badge
tones.

`Views.render` also sets the flat shell attributes, so the institution editor,
login and error pages keep working. Hrefs inside a view model are
application-relative. `Views.render` adds the context path for shell values and
`empty-state.jspf` adds it for empty-state actions.

Suggested CSS organization:
- `tokens.css`: canonical variables.
- `layout.css`: shell, sidebar, navbar, content layout.
- `components.css`: reusable controls and patterns.
- `pages.css`: narrowly scoped page-specific layout.

Do not create a shared component that hides fundamentally different behavior behind many boolean flags. Prefer a small set of composable, understandable components.
