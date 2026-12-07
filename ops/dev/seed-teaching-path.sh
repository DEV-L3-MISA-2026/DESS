#!/usr/bin/env bash

set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
# shellcheck source=../lib/env.sh
source "$SCRIPT_DIR/../lib/env.sh"

SQL_FILE="$SCRIPT_DIR/seed-teaching-path.sql"

usage()
{
    cat <<EOF
Usage: $(basename "$0")

Seeds one complete teaching-path demo in the database described by the
DESS_DB_* variables:

  period 2026-2027 term 1
  group DEMO-G1 with two students
  course DEMO-CS101
  offering, teacher assignment and one 09:00-11:00 UTC session on 2026-12-07
  room DEMO-101 and its booking

Pending Flyway migrations are applied when the teaching-path schema is missing,
so a clean database becomes demo-ready with this one command. The data uses
fixed ids and every insert is idempotent, so rerunning the script does not
duplicate rows.

The script uses the local dess-postgres container when it is running, then the
host psql, then a temporary postgres:17 container on the host network.

Examples:
  ./ops/dev/seed-teaching-path.sh
EOF
}

if [[ "${1:-}" == "-h" || "${1:-}" == "--help" ]]
then
    usage
    exit 0
fi

if (( $# > 0 ))
then
    usage >&2
    exit 64
fi

if [[ ! -f "$SQL_FILE" ]]
then
    echo "error: $SQL_FILE is missing." >&2
    exit 1
fi

dess_load_env
dess_require_db_password

export PGPASSWORD="$DESS_DB_PASSWORD"

is_local_database()
{
    case "$DESS_DB_HOST" in
        localhost|127.0.0.1|::1)
            return 0
            ;;
        *)
            return 1
            ;;
    esac
}

# Prefer the bundled container: it uses the same psql version as the server and
# still works when the host cannot reach Docker's published port.
mode=""
if command -v docker >/dev/null 2>&1 \
    && is_local_database \
    && [[ "$(docker inspect -f '{{.State.Running}}' dess-postgres 2>/dev/null || true)" == "true" ]]
then
    published_port="$(docker port dess-postgres 5432/tcp 2>/dev/null \
        | awk -F: 'END { print $NF }' || true)"
    if [[ "$published_port" == "$DESS_DB_PORT" ]]
    then
        mode="container"
    fi
fi

if [[ -z "$mode" ]]
then
    if ! dess_check_local_db_port
    then
        exit 1
    fi

    if command -v psql >/dev/null 2>&1
    then
        mode="host"
    elif command -v docker >/dev/null 2>&1
    then
        mode="temporary"
    else
        echo "error: neither psql nor docker is available to run the seed." >&2
        echo "       Install the PostgreSQL client, or start Docker with the local database." >&2
        exit 1
    fi
fi

run_query()
{
    local query="$1"

    case "$mode" in
        container)
            docker exec -e PGPASSWORD dess-postgres \
                psql -X -q -tA -U "$DESS_DB_USER" -d "$DESS_DB_NAME" -c "$query"
            ;;
        host)
            psql -X -q -tA -h "$DESS_DB_HOST" -p "$DESS_DB_PORT" \
                -U "$DESS_DB_USER" -d "$DESS_DB_NAME" -c "$query"
            ;;
        temporary)
            docker run --rm --network host -e PGPASSWORD postgres:17 \
                psql -X -q -tA -h "$DESS_DB_HOST" -p "$DESS_DB_PORT" \
                -U "$DESS_DB_USER" -d "$DESS_DB_NAME" -c "$query"
            ;;
    esac
}

run_psql_file()
{
    case "$mode" in
        container)
            docker exec -i -e PGPASSWORD dess-postgres \
                psql -X -q -v ON_ERROR_STOP=1 \
                -U "$DESS_DB_USER" -d "$DESS_DB_NAME" < "$SQL_FILE"
            ;;
        host)
            psql -X -q -v ON_ERROR_STOP=1 \
                -h "$DESS_DB_HOST" -p "$DESS_DB_PORT" \
                -U "$DESS_DB_USER" -d "$DESS_DB_NAME" \
                -f "$SQL_FILE"
            ;;
        temporary)
            docker run --rm --network host -e PGPASSWORD \
                -v "$SQL_FILE:/seed-teaching-path.sql:ro" postgres:17 \
                psql -X -q -v ON_ERROR_STOP=1 \
                -h "$DESS_DB_HOST" -p "$DESS_DB_PORT" \
                -U "$DESS_DB_USER" -d "$DESS_DB_NAME" \
                -f /seed-teaching-path.sql
            ;;
    esac
}

echo "Database: $(dess_jdbc_url)"

schema_state="$(run_query "select to_regclass('public.course_offering') is not null")"
if [[ "$schema_state" != "t" ]]
then
    echo "Teaching-path schema not found; applying Flyway migrations."
    "$SCRIPT_DIR/../db/migrate.sh"
fi

run_psql_file
