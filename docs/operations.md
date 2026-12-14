# Operations runbook

This runbook covers the local runtime used for development and release rehearsal. It does not
describe a production deployment: the application has no TLS, no credential store and no
production hardening. The shared dev, test and prod environments on the team server are
described in [deployment.md](deployment.md).

All commands run from the repository root and load `.env` through `ops/lib/env.sh`.

## Prerequisites

- Java 21 and Maven 3.9 or newer.
- WildFly 42 with a writable `standalone/` directory, named by `WILDFLY_HOME`.
- Docker with Compose for the local PostgreSQL container, or another PostgreSQL 17 server.
- `curl` for the health check.
- The PostgreSQL client tools (`pg_dump`, `pg_restore`, `pg_isready`) when the database is not
  the local Compose container.

Create `.env` once:

```bash
cp .env.example .env
# set DESS_DB_PASSWORD and WILDFLY_HOME
```

## Bootstrap from a clean checkout

```bash
./ops/dev/bootstrap.sh
```

The script checks `.env`, Java, Maven, Docker and WildFly. It then runs
`ops/wildfly/run.sh --with-db`: start PostgreSQL, build the WAR, apply Flyway migrations, install
the JDBC driver, start WildFly, configure `java:/jdbc/DessDS` and deploy the application.

The application is at the URL printed by the script, normally
<http://localhost:8080/dess-app/>. With `WILDFLY_PORT_OFFSET=100`, it is
<http://localhost:8180/dess-app/>.

Options are passed to `run.sh`, for example:

```bash
./ops/dev/bootstrap.sh --skip-build
```

Stop the runtime with:

```bash
./ops/wildfly/stop.sh --with-db
```

## Health check

```bash
./ops/dev/health.sh
./ops/dev/health.sh --app
./ops/dev/health.sh --db
```

The check prints one line per target and exits 1 when a target is down. The application check
reads `/api/health` and requires HTTP 200 with `"status":"UP"`.

When the local Compose container is healthy but its published port is unreachable from the host,
the database check still reports `UP inside container <name>`. This is the state the run scripts
detect; see the troubleshooting section.

Exit codes: `0` all checks pass, `1` a check failed, `64` usage error.

## Logs

```bash
./ops/dev/logs.sh                 # last 50 lines of WildFly and PostgreSQL
./ops/dev/logs.sh --app --lines 200
./ops/dev/logs.sh --db --follow
```

- WildFly writes to `$WILDFLY_HOME/standalone/log/server.log`.
- PostgreSQL logs come from the local Compose container. An external database keeps its own
  logs; the script says so instead of inventing a path.
- `--follow` keeps reading. Without `--app` or `--db`, both sources are labelled `[app]` and
  `[db]`.
- The WildFly part first lists `server.log` and its rotated files with their size and date.

Exit codes: `0` success, `1` missing log or runtime error, `64` usage error.

### Rotation and retention

| Log | Rotation | Retention |
| --- | --- | --- |
| WildFly `server.log` | At 10 MB, while the server runs | 5 old files: `server.log.1` (newest) to `server.log.5`. The next rotation deletes the oldest. |
| Containers (dev, test, prod) | Docker `local` driver, at 20 MB | 5 files per container |

So WildFly keeps at most 60 MB of log. How many days that covers depends on the traffic.
[ops/wildfly/logging.cli](../ops/wildfly/logging.cli) defines the policy for both the native
server and the container image. `run.sh` applies it at every start through
`ops/wildfly/configure-logging.sh`. Run that script by hand to apply it to a server that is
already running; no restart is needed.

## Backup and restore

Write a custom-format dump:

```bash
./ops/db/backup.sh
```

The file is `<database>-<UTC timestamp>.dump` in `backups/`, or in `DESS_BACKUP_DIR` when set.
The script uses the local `pg_dump` when the database is reachable and runs `pg_dump` inside the
Compose container otherwise.

Restore a dump:

```bash
./ops/db/restore.sh backups/dess-20261204T120000Z.dump
```

The restore drops the objects stored in the dump before recreating them. It asks for confirmation;
`--yes` skips the prompt for a scripted local check.

Verify the restore with a known row:

```bash
PGPASSWORD="$DESS_DB_PASSWORD" psql \
  -h "$DESS_DB_HOST" -p "$DESS_DB_PORT" -U "$DESS_DB_USER" -d "$DESS_DB_NAME" \
  -c 'select count(*) from app_user;'
```

A local restore check is: dump, record a row count, drop or change that row, restore, and check the
same count. The scripts exit 1 when the dump is empty or the database cannot be reached.

## Release rehearsal

```bash
./ops/dev/release-rehearsal.sh
```

The rehearsal:

1. runs `mvn -B -ntp clean verify`;
2. starts the runtime with `run.sh --skip-build`, adding `--with-db` unless `--skip-db` is set;
3. checks `/api/health`;
4. checks that `/login` returns HTTP 200;
5. checks that `/app` without a session redirects instead of leaking a page;
6. prints an evidence block with the commit, test count, URLs and HTTP codes.

`--skip-tests` builds the WAR without running the suite. Use it only when the suite already ran
on the same commit.

`--skip-db` uses the database already configured in `.env` instead of starting the Compose
container. Use it when PostgreSQL runs on the host or in another container.

The evidence block reports the Surefire summary, including skipped tests. A release rehearsal
should show `Skipped: 0`. When Testcontainers cannot reach Docker, the 73 PostgreSQL tests are
skipped; run `mvn -B -ntp -Pcontainer-tests test` on a host with a reachable Docker daemon
before release.

Attach the evidence block to the release task or pull request. A release is not rehearsed until
the block shows a green health check and the redirect.

## Clean merged branches

Branches that are already merged stay on GitHub and hide the active ones. List them first:

```bash
./ops/dev/prune-branches.sh
```

This is a simulation: it changes nothing. A branch is listed for deletion when every commit is
already in `dev` or `main`, as the same commit or as an equivalent patch. `main`, `dev` and the
bases are never deleted. Check the list, then delete those branches on GitHub:

```bash
./ops/dev/prune-branches.sh --apply
```

A branch merged with "squash and merge" still has its own commits for Git, so the script keeps it
in the active list. Delete it by hand after checking it. `--base BRANCH` changes the bases and
`--remote NAME` the remote.

Exit codes: `0` success, `1` a deletion or a Git command failed, `64` usage error.

## Manually seed a student and a student group

For local development, PostgreSQL can be used directly without Docker. Use the values from `.env`:

```bash
source ops/lib/env.sh
dess_load_env
export PGPASSWORD="$DESS_DB_PASSWORD"
```

Create or update a student and create a group. The example uses period `1`, but verify the periods in your database first:

```sql
SELECT id, academic_year, term FROM period ORDER BY id;
```

A complete local insertion is:

```sql
BEGIN;

WITH wanted(email, last_name, first_name, registration_number) AS (
    VALUES
        ('katsaka@yopmail.com', 'Katsaka', 'Student', 'YOP-2026-001'),
        ('tsaramaso@yopmail.com', 'Tsaramaso', 'Student', 'YOP-2026-002'),
        ('voanjobory@yopmail.com', 'Voanjobory', 'Student', 'YOP-2026-003')
), upserted AS (
    INSERT INTO app_user (email, last_name, first_name, role, active)
    SELECT email, last_name, first_name, 'STUDENT', TRUE
    FROM wanted
    ON CONFLICT (email) DO UPDATE
    SET last_name = EXCLUDED.last_name,
        first_name = EXCLUDED.first_name,
        role = 'STUDENT',
        active = TRUE
    RETURNING id, email
)
INSERT INTO student (id, registration_number)
SELECT upserted.id, wanted.registration_number
FROM upserted
JOIN wanted USING (email)
ON CONFLICT (id) DO UPDATE
SET registration_number = EXCLUDED.registration_number;

INSERT INTO student_group
    (id, code, name, owning_unit_id, academic_period_id, active)
VALUES
    ('10000000-0000-4000-8000-000000000001',
     'YOP-G1', 'Groupe yopmail', 'demo-campus', 1, TRUE)
ON CONFLICT (id) DO UPDATE
SET code = EXCLUDED.code,
    name = EXCLUDED.name,
    owning_unit_id = EXCLUDED.owning_unit_id,
    academic_period_id = EXCLUDED.academic_period_id,
    active = TRUE;

COMMIT;
```

Then join each student to the group:

```sql
BEGIN;

INSERT INTO group_enrollment
    (id, student_id, group_id, academic_period_id, enrolled_at, left_at)
SELECT
    '20000000-0000-4000-8000-000000000001',
    au.id,
    '10000000-0000-4000-8000-000000000001',
    1,
    now(),
    NULL
FROM app_user au
WHERE au.email = 'katsaka@yopmail.com'
ON CONFLICT (student_id, group_id, academic_period_id)
DO UPDATE SET left_at = NULL;

-- Repeat this insert for tsaramaso and voanjobory with distinct UUID ids.
COMMIT;
```

Verify the current members:

```bash
psql -X -h "$DESS_DB_HOST" -p "$DESS_DB_PORT" \
  -U "$DESS_DB_USER" -d "$DESS_DB_NAME" \
  -c "SELECT au.email, sg.code FROM app_user au JOIN student s ON s.id=au.id JOIN group_enrollment ge ON ge.student_id=s.id JOIN student_group sg ON sg.id=ge.group_id WHERE ge.left_at IS NULL ORDER BY au.email;"
```

Apply pending migrations first if `left_at` or `student_group` is missing:

```bash
./ops/db/migrate.sh migrate
```

Do not commit real passwords or personal seed data. These instructions and fixed demo UUIDs are for local development only.

## Troubleshooting

### The database port is unreachable

Symptom: `dess-postgres` is healthy, but `pg_isready -h localhost -p 5433` fails and the
application cannot connect.

The run scripts print the repair commands. In short, the container lost its Docker network:

```bash
docker network connect <project>_default dess-postgres
```

If Docker says the network is already connected, something else owns the port. Recreate the
container; the named volume keeps the data:

```bash
docker compose --env-file .env -f ops/postgres/compose.yaml up -d --force-recreate
```

The backup, restore and health scripts can still work through `docker exec` while the published
port is broken.

### WildFly does not start

Read the last lines of the deployment log:

```bash
./ops/dev/logs.sh --app --lines 100
```

Check that `WILDFLY_HOME` points to a writable installation and that no other process uses the
HTTP or management port. Set `WILDFLY_PORT_OFFSET` in `.env` to shift every port.

### Flyway reports a failed migration

Inspect the status:

```bash
./ops/db/migrate.sh info
```

Do not edit a migration that already ran. Add a new migration with a higher version. `clean` is
destructive and reserved for local development.
