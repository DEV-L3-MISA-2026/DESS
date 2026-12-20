# Decisions log

One row per decision. The reasons come from `README.md`, `AGENTS.md`,
`docs/PMP.md` and the module documents.

| Decision | Why |
|---|---|
| Modular monolith, not microservices | One deployable suits a small team and one institution; `ArchitectureTest` still enforces module boundaries, so the code can be split later. |
| Four layers per module: domain, application, infrastructure, web | Business rules stay independent of JPA, CDI and servlets; infrastructure can change and tests can use fakes. |
| Explicit academic domain model plus a flexible organizational tree | One model covers schools, colleges and training centres without a Java class for every unit type. |
| Institution structure in XML (`config/institution.xml`) | The organizational layout is configuration, not operational data; it is human-editable, validated against an XSD and can be imported or exported. |
| One institution per database | MVP scope: no tenant routing and no cross-institution administration. |
| PostgreSQL 17 as the operational database | It is the relational source of truth; constraints protect data under concurrent requests. |
| Flyway owns the schema; Hibernate only maps it | One reviewable migration history and no schema drift from entity annotations. `hbm2ddl.auto` and schema generation are `none`. |
| Applied migrations are immutable; add a new file instead | Flyway checksums reject edited files, so every environment keeps the same history. |
| Flyway `clean` is enabled for local development only (`cleanDisabled=false`); deployments run only `migrate` | `clean` drops every table and the schema history, so shared environments must never run it. |
| Two migrations may never share a version; the build fails if they do | `MigrationVersionGuardTest` catches Flyway ordering errors before they reach a database. |
| PostgreSQL in Docker is optional; the native WildFly path is the default | The native path is fastest for developers who already have the tools; Compose gives a reproducible stack and an isolated database when needed. |
| The same Compose file serves dev, test and prod, with one project per environment | One deployment definition; separate networks, volumes, secrets and Tailscale identities keep the environments apart. |
| No database port is published in shared environments; access is through Tailscale | Nothing is exposed to the Internet; the private tailnet is the access boundary. |
| WildFly 42 supplies Hibernate; do not bundle another version | This avoids classloader and version conflicts with the application server. |
| Java 21 and Jakarta EE 11 | Java 21 is the current long-term-support release, and WildFly 42 supports Jakarta EE 11. |
| JSP and servlets; no REST domain API and no React | A small team can deliver the workflows with server-rendered pages, with no separate frontend build or API contract to maintain. |
| JSP is presentation only; new pages use JSTL and EL, not scriptlets | Business rules, authorization and database access stay in Java, where they are tested and enforced. |
| New JSP views live under `WEB-INF/views` | Browsers cannot request them directly; every page goes through a servlet that checks authorization. |
| Booking conflicts are checked in the application and enforced by PostgreSQL | The user gets a clear message, and an exclusion constraint stops two concurrent requests from double-booking a resource. |
| The booking contract is frozen; changes need both module owners | Scheduling and assessment can evolve independently against a stable contract; half-open UTC ranges remove boundary and time-zone ambiguity. |
| Assessment owns exam sessions; scheduling owns bookings | Scheduling stays generic and does not depend on assessment; teaching sessions and exams use the same booking service. |
| Academic periods are `(academic year, term)` slots; the same pair is refused, consecutive terms are allowed | This matches how the institution organizes terms without inventing dates; a database unique constraint backs the rule. |
| `StudentGroup` is explicit and is not an organizational unit | A teaching cohort has its own lifecycle and enrollment; mixing it into the institution tree would blur two models. |
| Program versions carry effective dates; curriculum changes are checked against the declared credit range | History stays readable and past enrollments keep their rules; the service refuses a version whose credits fall outside its range. |
| PBKDF2-HMAC-SHA256 with a random salt per account | Slow, salted hashes make stolen password data expensive to crack; no password is stored or shipped in clear. |
| No account or password is seeded; `/setup` creates the first administrator | A fresh database has no default credentials in the repository. |
| The CSRF filter runs before authentication, and every POST needs a token | This stops cross-site form posts from changing data while the user is signed in. |
| Invitations are copyable links, not email | No mail server is needed for local use; the administrator sends the seven-day link through another channel. |
| Sessions expire after 30 minutes and the session id changes at sign-in | This limits the window and the impact of a hijacked session. |
| Tests use in-memory fakes; PostgreSQL with Testcontainers covers database rules | Unit tests stay fast, while real constraints and SQL are tested on the real database. |
| The UI follows the design documents and shared CSS tokens | One palette, type scale, spacing and component set prevents page-by-page drift. |
| No frontend framework or build tool; plain CSS and vanilla JavaScript | The interactions are small; a framework and build pipeline would add cost without removing work. |
| Images are built once per commit; test and prod reuse the dev image | Every environment runs the same artifact, and prod refuses a commit that did not pass test. |
| Deployments: dev on push, test on release-candidate tag, prod on release tag with approval | This gives repeatable releases with a gate before production. |
| Backups are verified by restoring and comparing `flyway_schema_history` | A backup is only useful if it restores; the check proves it instead of trusting the file. |
