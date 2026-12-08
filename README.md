<p align="center">
  <img src="dess-app/src/main/webapp/assets/img/app-icon-192.png" alt="DESS app icon" width="96" height="96">
</p>

# DESS - academic management app

DESS manages the academic activities of one institution. It is a Jakarta EE application that
runs locally on WildFly with PostgreSQL. The institution structure is stored in XML. The
interface is a set of JSP pages served by Java servlets: an authenticated application shell with
working people, academic, scheduling, assessment and security pages, plus the institution graph
editor.

There is no separate REST application programming interface (API) and no React frontend. The
servlet and JSP layers are the interface. The plan is in [docs/PMP.md](docs/PMP.md); the
architecture summary is in [docs/architecture_farany.md](docs/architecture_farany.md). The UI/UX
baseline is in [docs/design/](docs/design/).

## Current status

| Area | State |
| --- | --- |
| Institution module | Working: XML config, validation, graph editor and export. |
| Security module | Working for local use: PBKDF2 passwords, login, roles, CSRF checks, request filtering and email invitations. Accounts and invitations are stored in PostgreSQL. |
| People, academic, scheduling | Working through JSP pages and JPA: people directory with edit and deactivation, periods, programs, groups, courses, offerings, teaching sessions, rooms and bookings. |
| Assessment | Working through the application layer, JSP pages and JPA: assessment definitions, eligibility, bulk result entry and correction, and exam sessions with seating and invigilation. |
| JPA entities | Implemented for people, academic, scheduling, assessment and security. Flyway owns the schema. |
| Web interface | JSP pages under `WEB-INF/views/` served by Java servlets, plus the institution editor. |
| HTTP endpoints | `/api/health` and the JSON auth endpoints remain as small technical endpoints. There is no domain REST API. |
| Design system | Baseline in `docs/design/`; implemented on the application pages and the institution page. |

## Documentation

| File | What it covers |
| --- | --- |
| [COLLABORATORS.md](COLLABORATORS.md) | Team, ownership, branches and working rules. |
| [AGENTS.md](AGENTS.md) | Rules for AI coding agents. |
| [docs/security-module.md](docs/security-module.md) | Security module layout and current gaps. |
| [docs/institution-dependency-graph.md](docs/institution-dependency-graph.md) | Institution module dependencies. |
| [docs/phase-1-history.md](docs/phase-1-history.md) | Phase 1 record: commits, pull requests and branch lifecycle. |
| [docs/ROADMAP.md](docs/ROADMAP.md) | Delivery lifecycle, MVP schedule and milestone horizons. |
| [docs/PMP.md](docs/PMP.md) | Two-week MVP plan. |
| [docs/architecture_farany.md](docs/architecture_farany.md) | Architecture summary. |
| [docs/teaching-path.md](docs/teaching-path.md) | Course offerings, teaching assignments and teaching sessions. |
| [docs/operations.md](docs/operations.md) | Local bootstrap, health, logs, backup and release rehearsal. |
| [docs/design/](docs/design/) | UI/UX design system, tokens, components, page specifications and UX rules. |

## Repository layout

```text
DESS/
├── COLLABORATORS.md           # Team and branch rules
├── AGENTS.md                  # Guide for AI agents
├── README.md
├── dess-app/                  # WAR deployed to WildFly
│   ├── src/main/java/com/dess/
│   │   ├── institution/       # XML configuration, validation and graph
│   │   ├── security/          # Accounts, roles, filters and servlets
│   │   ├── people/            # JPA entities and services
│   │   ├── academic/          # JPA entities and services
│   │   ├── assessment/        # Assessment definitions, eligibility, results and exams
│   │   ├── scheduling/        # Rooms, bookings and availability
│   │   └── shared/
│   └── src/main/webapp/
│       ├── index.jsp          # Institution graph editor
│       ├── export.jsp         # Configuration download
│       └── WEB-INF/views/     # Application pages and shared fragments
├── db-migration/              # Flyway migrations
├── docs/                      # Architecture, module notes and design system
│   └── design/                # UI/UX baseline
├── ops/
│   ├── db/                    # Flyway, backup and restore helpers
│   ├── dev/                   # Bootstrap, health, logs and release rehearsal
│   ├── lib/                   # Shared shell helpers
│   ├── postgres/              # Local PostgreSQL Compose file
│   └── wildfly/               # WildFly run and stop scripts
└── .env.example               # Local configuration template
```

The `.agents/` and `.opencode/agents/` directories hold local agent skills and subagents. They
are ignored by Git and do not ship with the repository.

## Stack

- Java 21 and Jakarta EE 11.
- WildFly 42.
- CDI for dependency injection.
- JSP with JSTL and Expression Language for the current frontend.
- Bootstrap 5, custom CSS and vanilla JavaScript for the design baseline.
- PostgreSQL for operational data.
- Flyway for database migrations.
- JUnit 5 for tests.
- Maven for the build.

JPA is configured and used by the people, academic and scheduling modules. Hibernate is
supplied by WildFly. Do not bundle a second Hibernate version.

## Prerequisites

- Java 21 and Maven 3.9 or newer.
- WildFly 42.
- PostgreSQL 17, either installed locally or started with the bundled Compose file.
- Docker with Compose when you use the bundled PostgreSQL container.

The WildFly `standalone/` directory must be writable by the user who runs the scripts. If
`WILDFLY_HOME` points to a system installation owned by another user, copy it and use the copy:

```bash
cp -a /opt/wildfly-42.0.0.Final ~/wildfly-42
```

Then set `WILDFLY_HOME=$HOME/wildfly-42` in `.env`.

## Configuration

Copy the template and edit the values. The real `.env` is ignored by Git.

```bash
cp .env.example .env
```

| Variable | Default | Purpose |
| --- | --- | --- |
| `DESS_DB_HOST` | `localhost` | PostgreSQL host |
| `DESS_DB_PORT` | `5432` | PostgreSQL port |
| `DESS_DB_NAME` | `dess` | Database name |
| `DESS_DB_USER` | `dess` | Database user |
| `DESS_DB_PASSWORD` | none | Database password; required by migrations and datasource setup |
| `WILDFLY_HOME` | none | WildFly installation directory |
| `WILDFLY_PORT_OFFSET` | `0` | Shifts every WildFly port; `100` moves HTTP 8080 to 8180 and management 9990 to 10090 |
| `POSTGRES_JDBC_VERSION` | `42.7.15` | Optional JDBC driver version for the WildFly module installer |
| `DESS_ADMIN_PASSWORD` | none | Password of the initial `admin` account. No account is created when it is unset |
| `DESS_PROFESSOR_PASSWORD` | none | Password of the initial `professor` account. No account is created when it is unset |
| `DESS_INSTITUTION_CONFIG` | `config/institution.xml` | Institution XML file used by the graph editor |

The initial accounts are seeded into the `security_account` table only on first start, when the
table is empty. A restart keeps the stored accounts and their passwords. To seed again, delete the
rows from `security_account` and restart with the variables set.

For local testing, seed one account per role with:

```bash
./ops/dev/seed-accounts.sh                  # generate two passwords
./ops/dev/seed-accounts.sh admin123 prof123  # use known passwords
```

The helper writes `DESS_ADMIN_PASSWORD` and `DESS_PROFESSOR_PASSWORD` to `.env` only. It does
not commit passwords and does not create accounts by itself: restart WildFly so the application
reads the new values.

The scripts load `.env` from the repository root. Variables already exported in the shell are
used when `.env` does not define them.

## Quick start

```bash
cp .env.example .env
# edit DESS_DB_PASSWORD and WILDFLY_HOME in .env

./ops/dev/bootstrap.sh
```

`bootstrap.sh` checks the prerequisites and runs the full local setup in one command. The
underlying script is still available when you need its options:

```bash
./ops/wildfly/run.sh --with-db
```

Operations commands for health, logs, backup, restore and release rehearsal are documented in
[docs/operations.md](docs/operations.md).

If port 8080 is already used by another local service, set a port offset in `.env`:

```bash
WILDFLY_PORT_OFFSET=100
```

Then run the script again:

```bash
./ops/wildfly/run.sh --with-db
# application: http://localhost:8180/dess-app/
```

`run.sh` does these steps:

1. Starts the local PostgreSQL container when `--with-db` is used and the database host is local.
2. Builds `dess-app/target/dess-app.war`.
3. Applies pending Flyway migrations.
4. Installs the PostgreSQL JDBC module in WildFly when needed.
5. Starts WildFly in the background when it is not already running.
6. Configures the `java:/jdbc/DessDS` datasource and tests it.
7. Deploys the WAR with `deploy --force`.

The application is available at <http://localhost:8080/dess-app/> (port 8080 plus
`WILDFLY_PORT_OFFSET`). The root URL redirects to the sign-in page; after signing in, the
overview page is at `/app` and the institution graph editor is at `/`.

Sign in with `admin` or `professor` and the passwords you put in `.env`. When no password is
configured, the login page explains which variables to set. An administrator can invite a
student, professor or administrator from `/app/security`, then send the generated `/join` link.

Stop WildFly and the local database:

```bash
./ops/wildfly/stop.sh --with-db
```

Omit `--with-db` when PostgreSQL is external.

### Run options

| Option | Effect |
| --- | --- |
| `--with-db` | Start the PostgreSQL Compose container when `DESS_DB_HOST` is `localhost` or `127.0.0.1` |
| `--skip-build` | Reuse the existing WAR |
| `--skip-migrate` | Deploy without running Flyway |
| `-h`, `--help` | Show usage |

WildFly runs in the background. Its console output goes to `.run/wildfly.out`; the server log
stays in `$WILDFLY_HOME/standalone/log/server.log`.

### Option: the whole stack in Docker Compose

The native path above stays the default. To run PostgreSQL, Flyway and WildFly in containers
instead, with no local WildFly installation:

```bash
mvn -B -ntp -pl dess-app -am package -DskipTests   # build dess-app/target/dess-app.war
docker compose up -d --build                        # http://localhost:8080/dess-app/
```

[compose.yaml](compose.yaml) reads `.env`; set `DESS_DB_PASSWORD` and the two account passwords.
It mounts the WAR into WildFly and reads the migrations from the working tree. After a new build,
run `docker compose restart app`. `DESS_HTTP_PORT` changes the published port. The database is
separate from the native one, and `docker compose down -v` deletes it.

Build the WAR before the first `up`: without it, Docker mounts an empty folder and WildFly
deploys nothing.

## Application pages and access control

Every page except the login page, the join page, the error pages and `/api/health` requires a
session. The shared shell is made of JSP fragments under `WEB-INF/views/components/`, and each
page declares the JSTL core library once.

| Route | Page | Who may open it |
| --- | --- | --- |
| `/login` | Sign in | Everyone |
| `/join` | Create an account from an invitation link | Everyone with a valid token |
| `/logout` | Ends the session (POST with a CSRF token) | Signed-in users |
| `/` and `/index.jsp` | Institution structure editor | Signed-in users with `institution:read`; only administrators can change it |
| `/app` | Overview with counts | Signed-in users |
| `/app/people` | Student and teacher lists, create form | Administrators and professors; only administrators can create |
| `/app/academic` | Periods, programs and courses | Signed-in users with `academic:read`; only administrators can create |
| `/app/scheduling` | Rooms and bookings | Signed-in users with `scheduling:read`; only administrators can create |
| `/app/security` | Accounts and invitations | Administrators only |
| `/api/health` | Technical health check | Everyone |
| `/api/auth/login` | JSON login for technical clients | Everyone |
| `/api/auth/logout`, `/api/auth/password` | JSON session endpoints | Signed-in users |

Behaviour:

- Passwords are stored as PBKDF2 hashes with a per-account salt. The session holds the account
  id, username, display name and roles, never the password hash.
- `SecurityFilter` redirects anonymous page requests to `/login` and keeps the original path in
  `next`. Requests under `/api/` receive a JSON `401` instead of a redirect.
- `CsrfFilter` runs before `SecurityFilter` and rejects any POST without a valid token with
  `403`. Every POST form in the application carries `csrfToken`.
- The session id is changed after sign-in, cookies are HTTP-only and the session expires after
  30 minutes.
- The sidebar hides links the signed-in role cannot open: students see no People or Security
  link. That is navigation only; the server enforces the same permission on every request.
- Accounts can be created from an invitation link or directly by an administrator. An invitation
  link expires after seven days and can be revoked.
- The institution editor requires `institution:write` for every non-GET request. Professors see a
  read-only page and receive `403` for a write attempt, including paths that map to the editor
  through a path parameter or an encoded segment.
- A failed sign-in returns `401` and a generic message. Five failures in five minutes lock that
  username and client address for five minutes.

## Institution graph editor

<http://localhost:8080/dess-app/> is a JSP graph editor for the institution module. It is a
development tool, not a production interface.

The page lets you:

- set up the institution on first launch with the setup assistant (`/app/institution/setup`):
  details, unit types (optionally from a template), the relation matrix, the first units, then a
  review before anything is saved. The same assistant edits the architecture later;

- create a named tree, or copy one of the bundled XML examples;
- manage unit types and allowed relations in two panels at the top of the page;
- see the hierarchy as an SVG tree;
- select a unit to edit its code, name, description and custom attribute values;
- move a unit with the parent selector;
- add a child with the `+` control, or a root with `New root unit`;
- activate units, or deactivate them together with their descendants;
- delete leaf units, unit types and allowed relations;
- import an XML file: check it first, read the report (line, column and rule for each problem),
  then apply it after a confirmation;
- see the history of applied configurations (the last 50), preview what restoring one would
  change, and restore it after a confirmation;
- reload the XML file, check the configuration and download it as `CODE.xml`.

Every edit goes through the institution services. The module validates the complete
configuration, including allowed relations, cycles, required attributes and activation rules,
before it saves. A rejected edit is shown in the section it concerns and leaves the old
configuration untouched.

The page requires a signed-in session and every POST form carries a CSRF token. It still
assumes a local WildFly instance bound to localhost. Do not expose it on a network.

To write a configuration file, read the
[institution configuration guide](docs/institution-configuration-guide.md). It describes the
structure, the rules, a complete example and the common errors.

The XML file path is resolved in this order:

1. system property `dess.institution.config`;
2. environment variable `DESS_INSTITUTION_CONFIG`;
3. default `config/institution.xml`, relative to the WildFly working directory.

When WildFly is started with `ops/wildfly/run.sh` from the repository root, the default file is
`config/institution.xml` at the repository root. The page shows the resolved absolute path.
Example files stay on the classpath under `dess-app/src/main/resources/examples/` and are copied
to that path only when the module is not initialized. Every write is validated, saved
atomically and preceded by a `.bak` copy of the previous file. A copy of every saved
configuration is also kept in `institution.xml.history/` next to the file (the last 50).

The frontend is a JSP on purpose: the architecture guard forbids servlet and JPA imports in
`src/main/java` for the institution module. `index.jsp` calls the CDI producers of the module
and never uses the XML infrastructure directly. `export.jsp` downloads the current configuration as
XML, named after the institution code. `InstitutionService.exportXml` writes it from memory and
checks it first: business rules, schema, and a lossless read-back. A file that fails a check is
never offered; the editor shows the reason instead.

## Design system

The UI/UX baseline is in [`docs/design/`](docs/design/). Read all five files before any frontend
work.

| File | What it covers |
| --- | --- |
| [UI_UX_DESIGN_SYSTEM.md](docs/design/UI_UX_DESIGN_SYSTEM.md) | Product experience, visual direction and design principles. |
| [DESIGN_TOKENS.md](docs/design/DESIGN_TOKENS.md) | Color, typography, spacing, radius, shadow and layout tokens. |
| [COMPONENT_CATALOG.md](docs/design/COMPONENT_CATALOG.md) | Shared components and their states. |
| [PAGE_SPECIFICATIONS.md](docs/design/PAGE_SPECIFICATIONS.md) | Page layouts and required content. |
| [UX_RULES.md](docs/design/UX_RULES.md) | UX rules and the acceptance checklist. |

The baseline targets Bootstrap 5, custom CSS and vanilla JavaScript. The application pages under
`WEB-INF/views/` and the institution structure page are implemented with it.

Two OpenCode subagents support the work. They are local only: the files are ignored by Git and
are not part of the repository.

- `.opencode/agents/frontend-developer.md` implements pages with the design system.
- `.opencode/agents/ui-reviewer.md` reviews JSP, CSS and JavaScript changes against it.

Use the named tokens and shared components. Do not invent a palette, type scale, spacing scale,
radius or shadow convention. Frontend changes must keep keyboard access, visible focus, contrast,
responsive behavior and loading, empty, error and success states. Do not claim that visual
behavior was verified unless the application was run and the page was inspected.

## Database migrations

Run Flyway at any time:

```bash
./ops/db/migrate.sh            # show status, then apply pending migrations
./ops/db/migrate.sh info       # status only
./ops/db/migrate.sh validate   # check applied migrations
./ops/db/migrate.sh repair     # repair the schema history after a failed migration
./ops/db/migrate.sh clean      # drop every object in the schema (local development only)
```

`clean` is destructive. It drops the application tables and `flyway_schema_history`, so run
`./ops/db/migrate.sh` afterwards to rebuild the schema. It exists for local development only.

To load a complete teaching-path demo, run:

```bash
./ops/dev/seed-teaching-path.sh
```

The script applies Flyway migrations when the teaching-path schema is missing, then inserts one
period, group, two students, course, teacher, offering, assignment, room and session with its
booking. The ids are fixed and the inserts are idempotent, so rerunning the script does not
duplicate rows. See [`docs/teaching-path.md`](docs/teaching-path.md) for the seeded values.

Applied migrations are immutable. Never edit a file that a database has already applied: Flyway
stores a checksum and rejects the changed file with a validation error. Add a new migration
instead. If a local database was already migrated from an older version of the files, run
`./ops/db/migrate.sh clean` once and then `./ops/db/migrate.sh`.

Two migrations must never share a version. `MigrationVersionGuardTest` fails the build before
Flyway runs and names both files when they do. A migration must also sort after every migration
a database has already applied. Flyway refuses an older version at migration time; rename the
new file to a later version when it was never applied, or add a new migration when it was.

Extra arguments are passed to Maven:

```bash
./ops/db/migrate.sh migrate -Dflyway.target=2
```

Manage the optional PostgreSQL container directly:

```bash
docker compose --env-file .env -f ops/postgres/compose.yaml up -d
docker compose --env-file .env -f ops/postgres/compose.yaml stop
```

The container stores data in the `dess-postgres-data` volume. `stop` keeps it; `down` also
keeps the named volume unless you remove it explicitly.

Both `ops/db/migrate.sh` and `ops/wildfly/run.sh` check that a local `DESS_DB_PORT` accepts
connections before Maven or WildFly starts. If the container is healthy but its published port
is unreachable, the check prints the repair command, usually:

```bash
docker network connect postgres_default dess-postgres
```

Set `DESS_SKIP_DB_PORT_CHECK=1` to skip the check when the port is reachable from Java but not
from Bash.

## Tests

Run the suite from the repository root:

```bash
mvn -B -ntp test
```

The suite contains 864 tests: 791 unit tests and 73 PostgreSQL integration tests that use
Testcontainers. The default command runs both. Docker must be running and reachable;
`docker info` should succeed before you start.

The two Maven profiles split the suite when you need one half:

```bash
mvn -B -ntp -Punit-tests test       # 791 tests, no Docker needed
mvn -B -ntp -Pcontainer-tests test  # 73 tests, starts postgres:17-alpine
```

Every container test uses the same fixed image, `postgres:17-alpine`, defined in
`dess-app/src/test/java/com/dess/PostgresTestImage.java`. Change the tag there only.

The MVP journey regression walks institution, people, program enrollment, period, group,
offering, teaching session, assessment, exam session and result on PostgreSQL. Run it alone
with:

```bash
mvn -B -ntp -Pcontainer-tests -Dtest=MvpJourneyIntegrationTest test
```

A failure names the step that broke, for example `MVP journey failed at step "exam session"`.

Without Docker, Testcontainers skips the 19 container classes and the default run reports 73
skipped. A skipped test means the database tests did not run; do not treat that run as
complete.

CI runs the two profiles in separate steps, so a unit-test failure is reported before the
container tests start. The GitHub runner has Docker, so the container tests run there too. The
final `Tests run:` line in each step records the count; a skipped test in a green CI run means
Testcontainers could not start and the database tests did not run.

### Coverage

The test phase instruments the code with JaCoCo and writes an HTML report to
`dess-app/target/site/jacoco/index.html`. It also checks line coverage for every package that
matches `com.dess.*.domain`; each domain package must stay at or above 80%.

```bash
mvn -B -ntp -Punit-tests test   # run the unit tests, write the report and check the threshold
```

The unit suite currently covers 92.4% of the domain lines (764 of 827). The threshold is
deliberately below that so normal changes do not fail the build. A drop below 80% in any domain
package fails the build with `Rule violated for package ...`.

The `container-tests` profile sets `jacoco.skip=true`: it runs only the database tests, so its
coverage would not be comparable.

## Persistence

`dess-app/src/main/resources/META-INF/persistence.xml` declares the JTA persistence unit
`dessPU`:

- datasource `java:/jdbc/DessDS`;
- Hibernate ORM supplied by WildFly;
- schema generation disabled with
  `jakarta.persistence.schema-generation.database.action=none` and
  `hibernate.hbm2ddl.auto=none`.

Entities exist for the people, academic, scheduling, assessment and security modules under their
`infrastructure` packages. Security accounts live in their own `security_account` table, not in
`people.app_user`. Flyway is the only component that changes the database schema.

## Branches and contributions

| Branch | Purpose |
| --- | --- |
| `main` | Release branch. It must always build. Only Sergio can push or merge (enforced by GitHub). |
| `dev` | Integration branch. Direct pushes are allowed. Only Sergio merges pull requests. |
| `feature/<area>-<topic>` | Short branch for one fix or feature. Open a pull request to `dev`. |

Rules:

- Do not push directly to `main`.
- Only Sergio merges pull requests into `main` and `dev`.
- Run `mvn -B -ntp test` before you push.
- Keep `main` and `dev` buildable.
- One review per merge.
- Put migrations in the same change as the feature that needs them.
- Keep secrets out of Git.

GitHub protection is enabled on `main`: only Sergio can push or merge, a pull request and one
review are required, the CI `build` check must pass, and force pushes and deletions are blocked.
`dev` blocks force pushes and deletions but allows direct pushes. Only Sergio merges pull
requests into `dev`; that part is a team rule. See [COLLABORATORS.md](COLLABORATORS.md) for the
full workflow.

## Documentation and comment style

- Use simple English and short sentences.
- Explain an acronym the first time you use it.
- Comments should explain why, not repeat the code.
- Keep docs and comments up to date with the code.
- Use English for code, comments, docs and commit messages.

## Boundaries

- JSP is presentation only. New pages use JSTL and Expression Language under `WEB-INF/views/`.
- Frontend changes follow `docs/design/`. Do not add a framework or build tool without an
  explicit architecture decision.
- Modules call each other through their `application` layer, not through repositories.
- `academic` owns teaching sessions; `assessment` owns exam sessions; `scheduling` owns rooms,
  bookings and conflict checks. Assessment and academic call scheduling to reserve resources.
- `shared` stays small and technical.
- One local WildFly instance and one local PostgreSQL database for this development setup.
- One institution per database. No tenant routing, cloud deployment or microservices in the MVP.
- For production, do not store datasource passwords as plain text in scripts. Use a WildFly
  credential store or deployment secret management.
