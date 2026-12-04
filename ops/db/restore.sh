#!/usr/bin/env bash
#
# Restores a dump written by ops/db/backup.sh into the configured database.
# The restore drops and recreates the objects stored in the dump, so it asks
# for confirmation unless --yes is given.
#
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
# shellcheck source=../lib/env.sh
source "$SCRIPT_DIR/../lib/env.sh"

usage()
{
    cat <<EOF
Usage: $(basename "$0") [--yes] <dump-file>

Restores a custom-format dump into ${DESS_DB_NAME:-dess} on the configured host.
Existing objects are dropped first. Pass --yes to skip the confirmation
prompt; use it only in a scripted local check.

Exit codes: 0 success, 1 failure, 64 usage error.
EOF
}

confirmed="false"
dump_file=""

while (( $# > 0 ))
do
    case "$1" in
        --yes)
            confirmed="true"
            ;;
        -h|--help)
            usage
            exit 0
            ;;
        -*)
            usage >&2
            exit 64
            ;;
        *)
            if [[ -n "$dump_file" ]]
            then
                usage >&2
                exit 64
            fi
            dump_file="$1"
            ;;
    esac
    shift
done

if [[ -z "$dump_file" ]]
then
    usage >&2
    exit 64
fi
if [[ ! -f "$dump_file" ]]
then
    echo "error: dump file not found: $dump_file" >&2
    exit 1
fi

dess_load_env
dess_require_db_password

if [[ "$confirmed" != "true" ]]
then
    echo "This drops the current objects in $DESS_DB_NAME on $DESS_DB_HOST:$DESS_DB_PORT"
    echo "and restores them from $dump_file."
    read -r -p "Continue? [y/N] " answer
    case "$answer" in
        y|Y|yes|YES)
            ;;
        *)
            echo "Restore cancelled."
            exit 1
            ;;
    esac
fi

if dess_db_ready
then
    if ! command -v pg_restore >/dev/null 2>&1
    then
        echo "error: pg_restore is not installed." >&2
        exit 1
    fi

    echo "Restoring $dump_file into $DESS_DB_NAME at $DESS_DB_HOST:$DESS_DB_PORT..."
    PGPASSWORD="$DESS_DB_PASSWORD" pg_restore \
        --host "$DESS_DB_HOST" \
        --port "$DESS_DB_PORT" \
        --username "$DESS_DB_USER" \
        --dbname "$DESS_DB_NAME" \
        --clean --if-exists \
        --no-owner --no-privileges \
        "$dump_file"
else
    container="$(dess_db_container || true)"
    if [[ -z "$container" ]]
    then
        echo "error: cannot reach $DESS_DB_HOST:$DESS_DB_PORT and no local Compose container was found." >&2
        exit 1
    fi
    if ! docker inspect -f '{{.State.Running}}' "$container" 2>/dev/null | grep -q true
    then
        echo "error: container $container is not running." >&2
        exit 1
    fi

    echo "Restoring $dump_file inside container $container..."
    docker exec -i -e PGPASSWORD="$DESS_DB_PASSWORD" "$container" \
        pg_restore --username "$DESS_DB_USER" --dbname "$DESS_DB_NAME" \
        --clean --if-exists --no-owner --no-privileges < "$dump_file"
fi

echo "Restore finished."
echo "Check a known row, for example:"
echo "  PGPASSWORD=... psql -h $DESS_DB_HOST -p $DESS_DB_PORT -U $DESS_DB_USER -d $DESS_DB_NAME -c 'select count(*) from app_user;'"
