# Collaborators

This page explains who owns what, how we work, and how code reaches `main`.
It is based on the two-week MVP plan (`docs/PMP.md`) and the architecture summary
(`docs/architecture_farany.md`).

## Team and ownership

| Person | Main area | What they own |
| --- | --- | --- |
| Sergio | Lead and architecture | Cross-module contracts, architecture decisions, integration and release. Reviews boundary changes. Owns the DEC decisions and the review load in `docs/task-distribution.md`. |
| Ronhy | Institution | Institution model, unit types, hierarchy rules, XML/XSD import and hierarchy tests. New tasks: INST-1 to INST-4 (`docs/task-distribution.md`). |
| Iavo | Platform | Jakarta EE skeleton, CDI and configuration, datasource, migrations, error format, auth and roles, web layer. New tasks: SEC-1 to SEC-5 (`docs/task-distribution.md`). |
| Mikajy | DevOps | CI, local setup, WildFly and PostgreSQL scripts, logs, health checks, backup and restore. New tasks: SH-1, SH-3, SH-4 (`docs/task-distribution.md`). |
| Tanjona | Academic core | People, academic periods, programs, program versions and program enrollment. New tasks: PPL-1 to PPL-6 (`docs/task-distribution.md`). |
| Gilbert | Academic core | Student groups, group enrollment, courses, course offerings, teaching assignments and teaching sessions. New tasks: GRP-1 to GRP-3 (`docs/task-distribution.md`). |
| Fabien | Assessment | Assessment definitions, eligibility and the result model. New tasks: ASM-1 to ASM-3 (`docs/task-distribution.md`). |
| Christian | Assessment | Exam sessions, supervisors and booking integration. New tasks: EXM-1, EXM-2 (`docs/task-distribution.md`). |
| Miranto | Scheduling | Rooms, the booking service, availability and database conflict constraints. New tasks: SCH-1, SCH-2 (`docs/task-distribution.md`). |
| Vahatra | Scheduling and quality | Room capacity, booking pages, integration and concurrency tests. Also implements features, including SH-2 and QUA-1 to QUA-5 (`docs/task-distribution.md`). |

One person owns each entity. Ask the owner before changing its rules or public API.

## GitHub access

Current repository collaborators:

| GitHub handle | Role |
| --- | --- |
| `sergiorandria` | admin |
| `RonhyRaktosMG` | admin |
| `vahatraSylvio23` | admin |
| `Heriandrisoa` | admin |
| `IavoAmbinintsoa` | admin |
| `NiainaGilbert` | admin |
| `Tsifeherana` | admin |
| `Fabien-Halaby` | admin |
| `herimanantsoa51` | admin |
| `Mokabe000` | admin |
| `Adnan-f` | read |

Only Sergio merges pull requests into `main` and `dev`. Other collaborators can push to their
feature branches and may push small changes directly to `dev`.

> `main` is protected on GitHub: only Sergio can push or merge, one review is required, the CI
> `build` check must pass, and force pushes and deletions are blocked. `dev` blocks force
> pushes and deletions but allows direct pushes. The "only Sergio merges pull requests" rule
> for `dev` is a team rule.

## Branches

| Branch | Purpose |
| --- | --- |
| `main` | Release branch. It must always build. Only Sergio can push or merge. |
| `dev` | Integration branch. Direct pushes are allowed. Only Sergio merges pull requests. |
| `feature/<area>-<topic>` | Short branch for one fix or feature. Open a pull request to `dev`. |

Do not push directly to `main`. Only Sergio merges pull requests into `main` and `dev`. Run the
tests before pushing to `dev`.

## How we work

- Keep branches short. Merge at least once a day.
- One review per merge. The module owner reviews routine work. Sergio reviews cross-module
  contracts and architecture changes.
- Keep `main` and `dev` buildable.
- Commit database migrations with the feature that needs them.
- Use PostgreSQL with Testcontainers for booking and recursive-query tests. Do not rely only
  on an in-memory database for those rules. The current unit tests use H2; this is a gap to close.
- Never access another module's repository or tables directly. Use its application interface.
- XML import calls the institution application service. It does not write tables itself.
- Keep secrets out of Git: `.env`, tokens and local configuration stay untracked.

## Definition of done

A feature is done when:

- it works through the application layer;
- it saves its data;
- it validates its input;
- it has success and failure tests;
- it builds on the latest `dev`;
- it runs in the local application;
- its docs and comments are updated.

## Communication

- 10 to 15 minutes at the start of the day: what was done, what is next, blockers.
- 10 to 15 minutes at the end of the day: make sure `dev` builds and the board is current.
- Raise blockers immediately. Do not wait for the next meeting.
- In a pull request, explain what changed, why, and how it was tested.

## Sources

- `docs/PMP.md` - two-week MVP delivery plan (15 November 2026).
- `docs/architecture_farany.md` - architecture summary.
