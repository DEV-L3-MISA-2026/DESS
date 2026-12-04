#!/usr/bin/env bash
#
# Takes a prepared checkout to a running local application in one command.
#
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
# shellcheck source=../lib/env.sh
source "$SCRIPT_DIR/../lib/env.sh"

usage()
{
    cat <<EOF
Usage: $(basename "$0") [run.sh options]

Checks the local prerequisites, then runs ops/wildfly/run.sh --with-db.
Any option is passed to run.sh, for example --skip-build.

Before the first run, copy .env.example to .env and set DESS_DB_PASSWORD
and WILDFLY_HOME. The script never creates or commits .env.

Exit codes: 0 application started, 1 missing prerequisite, 64 usage error.
EOF
}

case "${1:-}" in
    -h|--help)
        usage
        exit 0
        ;;
esac

if [[ ! -f "$DESS_ENV_FILE" ]]
then
    echo "error: .env is missing." >&2
    echo "       cp .env.example .env" >&2
    echo "       Then set DESS_DB_PASSWORD and WILDFLY_HOME in .env." >&2
    exit 1
fi

dess_load_env

missing=""
for command in java mvn docker
do
    if ! command -v "$command" >/dev/null 2>&1
    then
        missing="$missing $command"
    fi
done

if [[ -n "$missing" ]]
then
    echo "error: missing command(s):$missing" >&2
    echo "       Install Java 21, Maven 3.9+ and Docker with Compose." >&2
    exit 1
fi

if [[ -z "${WILDFLY_HOME:-}" ]]
then
    echo "error: WILDFLY_HOME is not set in .env." >&2
    echo "       See README.md for the WildFly copy command." >&2
    exit 1
fi

if [[ ! -x "$WILDFLY_HOME/bin/standalone.sh" ]]
then
    echo "error: WILDFLY_HOME does not point to a WildFly installation: $WILDFLY_HOME" >&2
    exit 1
fi

dess_require_db_password

echo "Starting DESS from $(basename "$DESS_REPO_ROOT")..."
"$DESS_REPO_ROOT/ops/wildfly/run.sh" --with-db "$@"

echo
echo "Bootstrap finished. Application: $(dess_app_url)"
echo "Check it with: ./ops/dev/health.sh"
