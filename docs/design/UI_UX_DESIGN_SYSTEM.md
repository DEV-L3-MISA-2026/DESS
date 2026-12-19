# DESS Interface Direction

**Status:** Proposed target for the responsive redesign
**Visual references:**

- [Smart Partshala – Modern School Management UI](https://dribbble.com/shots/26325013-Smart-Partshala-Modern-School-Management-UI) for the school-management tone, institution identity, and colored summary cards.
- [RecruitSmart – Compliance Management for School HR Systems](https://dribbble.com/shots/27027875-RecruitSmart-Compliance-Management-for-School-HR-Systems) for the compact navigation rail and dense, status-rich rows.
- [Employee HR Management Dashboard](https://dribbble.com/shots/24249563-Employee-HR-Management-Dashboard-SAAS) for period filters, KPI comparisons, and analytical panels.

This reference sets a clearer visual direction for DESS. It is inspiration for
layout, color, and hierarchy, not a feature specification. The tokens below are synchronized with `tokens.css`; pages adopt the target
as they are reworked, starting with the exam pages.

## Product intent

DESS is a school administration workspace. Staff need to move between
institution structure, people, academic records, scheduling, examinations,
and results. The interface should feel like a modern school product: bright,
welcoming, organized, and quick to scan.

Use the references for a light navigation rail, school identity, colored
summary tiles, dense operational lists, and period-aware analytics. Keep DESS
focused on its own workflows. Do not copy sample identities, figures, billing,
parent communication, recruitment, or compliance features.

## Visual direction

- Use a warm light-gray canvas, white content surfaces, dark text, and a
  blue-and-gold accent palette with sage and green support colors.
- Use a light, collapsible sidebar. Its expanded mode shows icons and labels;
  its compact rail keeps icons and accessible names.
- Keep the active destination clear with a pale blue surface, a blue icon and a
  semibold label. Use the DESS blue/gold palette rather than copying the
  reference's purple accent.
- Give the overview page an institution identity banner with a restrained
  blue-to-gold gradient. Keep text in a color region with sufficient contrast:
  white text on blue and dark text on gold.
- Use a small set of softly tinted summary cards for useful counts. Give each
  a clear value and label; add an icon only when it helps identify that
  measure. Keep card backgrounds pale and text dark.
- Use period filters and comparison deltas on analytics only when DESS has
  valid data for both periods. Label the comparison period beside the metric.
- Use charts for real trends or distributions. Include readable values and a
  text or table summary so the result does not depend on color or shape alone.
- Organize the overview into a summary row and a two-column area for useful
  lists, tables, or results. Use subtle panel shadows and rounded corners to
  define groups.
- Use color to help scan categories, not as decoration or as the only way to
  understand a state.
- Keep management pages table-first. Do not turn every page or section into a
  dashboard card. The exam seating plan is the exception that proves the rule:
  it draws the real room (board, door, aisles, desk icons) because the task is
  spatial, and it keeps a printable list beside the drawing.
- Use icons when they identify a destination or category. Do not add them to
  fill space.

## Responsive behavior

The Dribbble shot shows a desktop-style workspace presented on a tablet; it
does not define a complete mobile layout. Responsive behavior below is a DESS
requirement.

| Viewport | Layout |
|---|---|
| Wide desktop, about 1200px and wider | Expanded light sidebar by default; a visible control collapses it to an icon rail. Up to four summary cards fit in one row; overview analytics use two columns when their contents remain readable. |
| Tablet, about 768–1199px | Sidebar can collapse to the icon rail; summary cards use two columns; stack analytics when their contents become cramped. |
| Phone, under about 768px | Navigation is an off-canvas drawer with a visible show/hide control; use one-column content, stacked identity details, full-width summary cards, and stacked analytics. |

At every width:

- Keep the page title and primary action visible and easy to reach.
- Keep the sidebar toggle visible and keyboard operable. In the icon rail,
  provide a tooltip on hover and focus while retaining each item's accessible
  name.
- Let long tables scroll within their own region or provide a readable list
  alternative. Never create page-level horizontal overflow.
- Keep labels, counts, and status text readable; do not shrink them to fit a
  desktop card grid.
- Make charts stack below their heading and include the same result in text.
- Do not rely on hover to reveal a necessary action.
- Preserve keyboard access and visible focus when navigation collapses.

The listed widths are review checkpoints, not rigid breakpoints. Adjust the
layout where the content stops fitting cleanly.

## DESS data boundaries

- Show only counts and results the application can provide. Do not add
  placeholder charts or invented activity to imitate the reference.
- Use academic activity, bookings, assessments, and results in overview
  modules. Do not add billing or parent messaging, which are outside DESS
  scope.
- Show institution identity from available institution data. Do not assume
  contact details or logos exist.
- Show a period-over-period delta only when compared periods have comparable,
  stored values. Omit the delta when history is missing; do not substitute
  zero or a fabricated trend.
- A status must remain understandable without color.

## How to use these documents

| Document | Owns |
|---|---|
| [DESIGN_TOKENS.md](DESIGN_TOKENS.md) | Proposed visual values and their intended use |
| [COMPONENT_CATALOG.md](COMPONENT_CATALOG.md) | Shared component purpose, content, and interaction |
| [PAGE_SPECIFICATIONS.md](PAGE_SPECIFICATIONS.md) | User-facing requirements and release boundaries by page |
| [UX_RULES.md](UX_RULES.md) | Review and acceptance checklist |

Keep product design separate from Java architecture, servlet behavior, JSP
view models, database rules, and authorization implementation. When a page
requirement is unclear, record the decision needed instead of filling the gap
with a generic dashboard pattern.
