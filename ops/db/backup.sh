#!/usr/bin/env bash
#
# Writes a timestamped custom-format dump of the configured PostgreSQL database.
# The dump is written to DESS_BACKUP_DIR, or to <repo>/backups by default.
#
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
# shellcheck source=../lib/env.sh
source "$SCRIPT_DIR/../lib/env.sh"

usage()
{
    cat <<EOF
Usage: $(basename "$0") [-h|--help]

Writes a compressed custom-format PostgreSQL dump named
<database>-<UTC timestamp>.dump in DESS_BACKUP_DIR (default: backups/).

The script uses the local pg_dump when the database is reachable. When the
database runs in the bundled Compose container but its published port is not
reachable from the host, it runs pg_dump inside the container instead.

Exit codes: 0 success, 1 failure, 64 usage error.
EOF
}

case "${1:-}" in
    -h|--help)
        usage
        exit 0
        ;;
    "")
        ;;
    *)
        usage >&2
        exit 64
        ;;
esac

dess_load_env
dess_require_db_password

backup_dir="${DESS_BACKUP_DIR:-$DESS_REPO_ROOT/backups}"
mkdir -p "$backup_dir"

timestamp="$(date -u +%Y%m%dT%H%M%SZ)"
backup_file="$backup_dir/${DESS_DB_NAME}-${timestamp}.dump"

if [[ -e "$backup_file" ]]
then
    echo "error: $backup_file already exists." >&2
    exit 1
fi

umask 077

if dess_db_ready
then
    if ! command -v pg_dump >/dev/null 2>&1
    then
        echo "error: pg_dump is not installed." >&2
        echo "       Install the PostgreSQL client tools or set DESS_BACKUP_DIR" >&2
        echo "       to a writable directory and run against the Compose database." >&2
        exit 1
    fi

    echo "Dumping $DESS_DB_NAME from $DESS_DB_HOST:$DESS_DB_PORT..."
    PGPASSWORD="$DESS_DB_PASSWORD" pg_dump \
        --host "$DESS_DB_HOST" \
        --port "$DESS_DB_PORT" \
        --username "$DESS_DB_USER" \
        --dbname "$DESS_DB_NAME" \
        --format=custom \
        --no-owner \
        --no-privileges \
        --file "$backup_file"
else
    container="$(dess_db_container || true)"
    if [[ -z "$container" ]]
    then
        echo "error: cannot reach $DESS_DB_HOST:$DESS_DB_PORT and no local Compose container was found." >&2
        echo "       Start the database with ./ops/wildfly/run.sh --with-db." >&2
        exit 1
    fi
    if ! docker inspect -f '{{.State.Running}}' "$container" 2>/dev/null | grep -q true
    then
        echo "error: container $container is not running." >&2
        exit 1
    fi

    echo "Dumping $DESS_DB_NAME inside container $container..."
    docker exec -e PGPASSWORD="$DESS_DB_PASSWORD" "$container" \
        pg_dump --username "$DESS_DB_USER" --dbname "$DESS_DB_NAME" \
        --format=custom --no-owner --no-privileges > "$backup_file"
fi

if [[ ! -s "$backup_file" ]]
then
    echo "error: the dump is empty: $backup_file" >&2
    exit 1
fi

echo "Backup written: $backup_file"
echo "Restore it with: ./ops/db/restore.sh --yes $backup_file"
