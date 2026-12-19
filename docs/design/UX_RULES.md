# DESS UX Review Checklist

Review pages against the visual direction in
[UI_UX_DESIGN_SYSTEM.md](UI_UX_DESIGN_SYSTEM.md), shared patterns in
[COMPONENT_CATALOG.md](COMPONENT_CATALOG.md), target values in
[DESIGN_TOKENS.md](DESIGN_TOKENS.md), and page requirements in
[PAGE_SPECIFICATIONS.md](PAGE_SPECIFICATIONS.md).

## Visual hierarchy

- [ ] The page has a clear identity, title, and current academic context.
- [ ] The light navigation, blue/gold accent, and softly tinted summary cards
      are used consistently.
- [ ] The overview's counts and widgets use real DESS data.
- [ ] Period comparisons use comparable values and name the comparison period.
- [ ] The sidebar show/hide control is visible and its expanded/collapsed state
      is understandable.
- [ ] Compact navigation icons retain accessible names and visible tooltips on
      both hover and keyboard focus.
- [ ] Data pages use tables or lists where comparison matters; card styling
      does not fragment every field or row.
- [ ] Text remains readable on white, pale card tints, and the blue/gold
      identity banner.

## Task and feedback

- [ ] The primary action and its outcome are clear.
- [ ] Empty data, no search results, errors, and unavailable actions are
      distinguishable.
- [ ] Validation explains what needs correction and preserves safe input.
- [ ] Success appears only after the server confirms the change.
- [ ] Consequential actions name the affected object and consequence.
- [ ] Status and selection are not communicated by color alone.
- [ ] Dates, times, and time zones are unambiguous. Exam times read as
      Madagascar local time and say so; storage stays in UTC.
- [ ] A shared exam room shows every overlapping session in one plan, with
      the level or group named in text beside its color.
- [ ] Room choice shows ranked availability cards with the state in words
      and a day timeline, never a bare select, and alternative slots fill
      the form without saving.
- [ ] The simple seating case (one session, one level, unknown group, or no
      defined room architecture) shows no multi-level controls and invents
      no level label.
- [ ] Automatic seat filling previews before it applies, and cancelling the
      preview changes nothing. Manual seats survive an automatic refill.
- [ ] A student sees only their own seat number, never the other candidates
      or the full room plan, and an unpublished result shows no score and
      no result status.
- [ ] A non-administrator professor lands in the professor exam space, sees
      only sessions they invigilate, and cannot open another professor's
      session or an administrative route by direct address.

## Accessibility

- [ ] Landmarks and headings express the page structure.
- [ ] Every control has a visible label or accessible name.
- [ ] Actions work with a keyboard and focus remains visible and unobscured.
- [ ] Text, controls, focus indicators, and status graphics are checked against
      their actual adjacent colors.
- [ ] Dialog focus stays inside while open and returns to its trigger when
      closed.
- [ ] Important asynchronous changes are announced to assistive technology.
- [ ] Motion respects the user's reduced-motion setting.
- [ ] Touch targets meet the DESS 44px target where practical.

WCAG 2.2 AA and DESS usability targets are separate checks. WCAG 2.5.8 AA uses
24 by 24 CSS pixels with exceptions. A 44px target is the DESS design target;
44 by 44 is the enhanced target-size criterion in 2.5.5 AAA. Focus Appearance
(2.4.13) is Level AAA, not the AA focus requirement.

## Responsive behavior

Review at representative wide desktop, tablet, and phone widths. The
approximate 1200px and 768px thresholds in the design direction are starting
points; adjust when the content stops fitting.

- [ ] No page-level horizontal overflow occurs.
- [ ] Navigation remains reachable after it collapses.
- [ ] The sidebar rail and phone drawer both work with a keyboard; closing the
      phone drawer returns focus to its opener.
- [ ] The overview summary cards reflow without shrinking their text.
- [ ] Analytics filters, charts, legends, and comparison labels remain visible
      when panels stack.
- [ ] Wide tables scroll inside their own region or have a readable alternative.
- [ ] Scheduling has a chronological list alternative.
- [ ] Charts and result summaries remain understandable when stacked.
- [ ] Dialogs fit the viewport and work with a keyboard.

## Trust and access

- [ ] The server validates and authorizes every protected action.
- [ ] Untrusted content is safely encoded.
- [ ] State-changing forms use CSRF protection.
- [ ] A conflict or failed save is never presented as confirmed.
- [ ] Repeated submission cannot cause a harmful duplicate action.

Automated markup checks catch common omissions. They do not verify color
contrast, screen-reader behavior, focus order, responsive layout, or whether
the page communicates the right thing. Include manual review in accessibility
work.

## Review severity

- **Critical:** security issue, data corruption risk, inaccessible core
  action, or misleading confirmed scheduling state.
- **Major:** broken core workflow, missing validation, unusable responsive
  layout, or inconsistent behavior that can cause user error.
- **Minor:** visual inconsistency, spacing issue, unclear copy, or a
  non-blocking accessibility improvement.

## Hierarchy, eligibility and requests

- Never show a course in Mes cours unless the professor is assigned to
  teach that offering. Direct URLs to other courses are refused server side.
- Always show the faculty, mention and parcours path next to a taught
  course and next to a session request, so the professor and the
  administrator see where the exam belongs.
- A pending session request must say clearly that nothing is reserved yet.
- Candidate lists for a session or a request contain eligible students
  only, and the server rechecks eligibility on every write.
- The Université d Antananarivo template is a test model, labelled as
  such, with fictional students and professors. It is installed only in
  explicit demo mode.
