#!/usr/bin/env bash
#
# Checks the application health endpoint and the database connection.
#
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
# shellcheck source=../lib/env.sh
source "$SCRIPT_DIR/../lib/env.sh"

usage()
{
    cat <<EOF
Usage: $(basename "$0") [--app|--db] [-h|--help]

Without an option, checks both the application and the database. Prints one
line per check and exits 1 when a check fails.

Exit codes: 0 all checks pass, 1 one check failed, 64 usage error.
EOF
}

check_app="true"
check_db="true"

while (( $# > 0 ))
do
    case "$1" in
        --app)
            check_db="false"
            ;;
        --db)
            check_app="false"
            ;;
        -h|--help)
            usage
            exit 0
            ;;
        *)
            usage >&2
            exit 64
            ;;
    esac
    shift
done

dess_load_env

status=0

if [[ "$check_app" == "true" ]]
then
    url="$(dess_app_url)api/health"
    body_file="$(mktemp)"
    trap 'rm -f "$body_file"' EXIT

    if code="$(curl --silent --show-error --max-time 5 \
            --output "$body_file" --write-out '%{http_code}' "$url" 2>/dev/null)" \
        && [[ "$code" == "200" ]] && grep -q '"status"[[:space:]]*:[[:space:]]*"UP"' "$body_file"
    then
        echo "application: UP (HTTP 200, $url)"
    else
        echo "application: DOWN ($url, HTTP ${code:-000})"
        status=1
    fi
fi

if [[ "$check_db" == "true" ]]
then
    if dess_db_ready
    then
        echo "database: UP ($DESS_DB_NAME at $DESS_DB_HOST:$DESS_DB_PORT)"
    else
        container="$(dess_db_container || true)"
        if [[ -n "$container" ]] \
            && docker exec -e PGPASSWORD="$DESS_DB_PASSWORD" "$container" \
                pg_isready --username "$DESS_DB_USER" --dbname "$DESS_DB_NAME" >/dev/null 2>&1
        then
            echo "database: UP inside container $container (published port unreachable)"
        else
            echo "database: DOWN ($DESS_DB_NAME at $DESS_DB_HOST:$DESS_DB_PORT)"
            status=1
        fi
    fi
fi

exit "$status"
