#!/usr/bin/env bash
#
# Shows the WildFly and PostgreSQL logs used by the local runtime.
#
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
# shellcheck source=../lib/env.sh
source "$SCRIPT_DIR/../lib/env.sh"

usage()
{
    cat <<EOF
Usage: $(basename "$0") [--app|--db] [--lines N] [--follow] [-h|--help]

Prints the last 50 lines of the WildFly server log and the local PostgreSQL
container log. The WildFly part first lists server.log and its rotated files. Use --app or --db to show only one source, --lines N to change
the tail length, and --follow to keep reading.

Exit codes: 0 success, 1 missing log or runtime error, 64 usage error.
EOF
}

show_app="true"
show_db="true"
follow="false"
lines=50

while (( $# > 0 ))
do
    case "$1" in
        --app)
            show_db="false"
            ;;
        --db)
            show_app="false"
            ;;
        --follow)
            follow="true"
            ;;
        --lines)
            shift
            if [[ $# -eq 0 || ! "$1" =~ ^[0-9]+$ ]]
            then
                usage >&2
                exit 64
            fi
            lines="$1"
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

: "${WILDFLY_HOME:?Set WILDFLY_HOME in .env or in the shell (see .env.example)}"
app_log="$WILDFLY_HOME/standalone/log/server.log"
container="$(dess_db_container || true)"

print_app()
{
    echo "== WildFly ($app_log)"
    if [[ ! -f "$app_log" ]]
    then
        echo "error: log file not found: $app_log" >&2
        return 1
    fi
    # Rotated files: server.log.1 is the newest; ops/wildfly/logging.cli sets the policy.
    echo "Files:"
    ls -lh "$app_log"* | awk '{print "  " $5 "\t" $6 " " $7 " " $8 "\t" $NF}'
    tail -n "$lines" "$app_log"
}

print_db()
{
    echo "== PostgreSQL"
    if [[ -z "$container" ]]
    then
        echo "No local Compose PostgreSQL container was found."
        return 0
    fi
    if command -v docker >/dev/null 2>&1 && docker compose version >/dev/null 2>&1
    then
        dess_compose logs --tail "$lines" postgres
    else
        docker logs --tail "$lines" "$container"
    fi
}

if [[ "$follow" == "true" ]]
then
    if [[ "$show_app" == "false" ]]
    then
        print_db
        if [[ -z "$container" ]]
        then
            exit 0
        fi
        exec docker logs --follow --tail "$lines" "$container"
    fi
    if [[ "$show_db" == "false" ]]
    then
        if [[ ! -f "$app_log" ]]
        then
            echo "error: log file not found: $app_log" >&2
            exit 1
        fi
        exec tail -n "$lines" --follow "$app_log"
    fi

    if [[ ! -f "$app_log" ]]
    then
        echo "error: log file not found: $app_log" >&2
        exit 1
    fi

    tail -n "$lines" --follow "$app_log" | sed 's/^/[app] /' &
    app_pid=$!
    if [[ -n "$container" ]]
    then
        docker logs --follow --tail "$lines" "$container" 2>&1 | sed 's/^/[db] /' &
        db_pid=$!
    else
        db_pid=""
    fi
    trap 'kill "$app_pid" ${db_pid:+"$db_pid"} 2>/dev/null || true' INT TERM EXIT
    wait
    exit 0
fi

status=0
if [[ "$show_app" == "true" ]]
then
    print_app || status=1
fi
if [[ "$show_db" == "true" ]]
then
    print_db || status=1
fi
exit "$status"
