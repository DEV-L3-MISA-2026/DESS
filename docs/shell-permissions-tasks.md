# New tasks: shell refonte and permission system

Status: **superseded by `docs/task-distribution.md`** (2026-12-17), which
redistributes these tasks equitably across all ten collaborators. This
document is kept as technical detail for the shell items (S1–S4) and the
permission items (B1–B3, F1–F3), renumbered there as SH, SEC, R and QUA
tasks. Sergio reviews the shell and cross-module work. Iavo (security
owner, see `COLLABORATORS.md`) reviews the permission changes.

This document extends the existing work. It does not replace it:

- The application shell was already refreshed (two-panel shell, collapsible
  sidebar, design system): commit `cf38744`, merged by PR #258. The shell
  tasks below audit that refresh against the design documents and fix the
  remaining gaps. They do not redo it from scratch.
- The permission system already exists: three roles (`ADMIN`, `PROFESSOR`,
  `STUDENT`), per-module `read`/`write` permissions in `RoleCatalog`,
  route-by-route enforcement in `SecurityFilter`, and an `AuthorizationService`.
  The permission tasks below extend it. They do not replace the model, and
  they do not add editable custom roles in the database.

## Workstream 1: shell refonte (Mikajy, Vahatra)

Reference documents, read first: `docs/design/COMPONENT_CATALOG.md`
(application shell section), `docs/design/PAGE_SPECIFICATIONS.md`,
`docs/design/UX_RULES.md` (37-item acceptance checklist), and
`docs/design/DESIGN_TOKENS.md`. No new color, type size, spacing, radius or
shadow may be invented; a token change updates the design documents first.

Files in scope: `WEB-INF/views/components/sidebar.jsp`, `topbar.jsp`,
`page-header.jspf`, `breadcrumb.jspf`, `user-menu.jspf`, and the shell CSS
(`layout.css` and related files in `assets/css/`).

| ID | Task | Acceptance criteria |
|---|---|---|
| S1 | Audit the merged shell refresh against `COMPONENT_CATALOG.md` and the `UX_RULES.md` checklist, in the running application (wide, tablet and phone widths). | Each checklist item is confirmed or listed as a gap, with a screenshot or a keyboard-navigation note. No item is ticked without running the page. |
| S2 | Fix the sidebar gaps found by S1: collapse/expand toggle (accessible name, `aria-expanded`, `aria-controls`), compact rail tooltips and focus, phone drawer (closed by default, Escape closes, focus returns to the opener). | Sidebar works with keyboard only at all three widths; navigation stays reachable in every mode. |
| S3 | Fix the top bar, page header and breadcrumb gaps found by S1. Page actions stay with the page that owns them. | One page title per page; active destination shown in the sidebar; no horizontal scroll. |
| S4 | Fix the shared-component gaps found by S1 on the application pages (summary cards reflow, wide tables scroll in their region, visible focus, `prefers-reduced-motion`). | `UX_RULES.md` responsive and accessibility items pass on the checked pages. |

Branch: `feature/shell-refonte`. One pull request to `dev` per subtask, or one
pull request per subtask group. Reviewer: Sergio.

## Workstream 2: permission system extension (Mikajy, Vahatra)

Model kept as-is: `ADMIN` (all permissions), `PROFESSOR` and `STUDENT`
(read permissions), plus limited per-module roles. Enforcement stays on the
server (`SecurityFilter` per route and method). Hiding a control in a page is
a usability improvement, never the security mechanism.

### Backend tasks

| ID | Task | Acceptance criteria |
|---|---|---|
| B1 | Make the per-module roles usable end to end. Today `RoleCatalog.forModule(...)` exists but nothing calls it: `RoleCatalog.byCode(...)` resolves only the three main roles, and the invitation table accepts only `ADMIN`, `PROFESSOR`, `STUDENT` (`ck_security_account_invitation_role`). | A per-module role code (for example `ACADEMIC_EDITOR`) can be resolved by `byCode`, stored on an account, and granted through an invitation. New Flyway migration for the invitation constraint, committed with the feature. Success and failure tests in `RolePermissionMatrixTest` and the invitation tests. |
| B2 | Confirm with Iavo before B1: the permission codes, the migration, and the exact role list offered in the UI. Iavo owns auth and roles (`COLLABORATORS.md`); ask before changing the schema. | Decision recorded in the pull request description. |
| B3 | Keep one enforcement point: check that every module route still maps to the right permission in `SecurityFilter.requiredPermission(...)`, including the existing servlet-level checks. | Matrix test covers read-only roles (professor, student) on each module route, GET and POST. |

Branch: `feature/permissions-backend`. Reviewer: Iavo, then Sergio.

### Frontend tasks

| ID | Task | Acceptance criteria |
|---|---|---|
| F1 | Hide write actions from read-only roles on the module pages. Today only the sidebar and the dashboard check `sessionUser.isPermitted(...)`; the write forms on the module pages are shown to everyone, and a read-only user discovers the refusal only after submitting (server `403`). Apply the dashboard pattern (`<c:if test="${sessionUser.isPermitted('module:write')}">`, or the admin check) to the create/edit forms and action buttons of: `people/index.jsp`, the `academic/` pages, `scheduling/index.jsp`, `schedule/index.jsp`, `assessments/index.jsp`, `exam-sessions/index.jsp`, both `results/` pages, `seating/index.jsp`, and the institution pages. Public auth pages (`login`, `join`, `setup`) are excluded. | A `PROFESSOR` or `STUDENT` session sees a read-only page with the write actions absent (or clearly explained as unavailable); an `ADMIN` session sees them unchanged. The server still returns `403` on a direct POST: hiding never replaces the filter. |
| F2 | Extend the security page (`/app/security`, `SecurityServlet` actions today: `createAccount`, `invite`, `revoke`) with the operations the service already supports: change an account's roles (`assignRoles`) and deactivate/reactivate an account. Offer the per-module roles from B1 in the role choices. Add the French and English labels in `messages.properties` and `messages_fr.properties`. | An administrator can grant a per-module role and deactivate an account from the page; a non-admin still receives `403`. Success and failure tests for the new servlet actions. |
| F3 | Verify the `403` error page (`WEB-INF/views/errors/error.jsp`) in the running application for a browser request, and the JSON `403` for an `/api/` request. | Both refusals are readable and name the problem; no stack trace or raw status text. |

Branch: `feature/permissions-frontend`. Reviewer: Iavo for the security page,
Sergio for the page patterns.

## Order and dependencies

1. S1 (shell audit) and F1 (hide write actions) are independent and can start
   immediately.
2. B1 depends on the B2 decision with Iavo. F2 depends on B1.
3. S2, S3 and S4 depend on the gaps listed by S1.

## Shared rules for both workstreams

- Work on `feature/*` branches from the latest `dev`; pull requests to `dev`;
  only Sergio merges into `dev` and `main` (see `COLLABORATORS.md`).
- Success and failure tests for every new behavior (`mvn -B -ntp test`).
- Frontend changes are checked in the running application: keyboard, visible
  focus, contrast, responsive layout, and the empty, error and success states.
- The split of the backend/frontend subtasks between Mikajy and Vahatra is
  confirmed at the daily stand-up; both names stay on both workstreams until
  then. One open point is recorded here on purpose, instead of guessed.
- Definition of done: `AGENTS.md` and `COLLABORATORS.md`.
