#!/usr/bin/env bash
#
# Rehearses a local release: tests, build, migrations, deployment and smoke checks.
#
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
# shellcheck source=../lib/env.sh
source "$SCRIPT_DIR/../lib/env.sh"

usage()
{
    cat <<EOF
Usage: $(basename "$0") [--skip-tests] [--skip-db] [-h|--help]

Runs the Maven verify phase, starts the local runtime with ops/wildfly/run.sh
--skip-build, then checks the health endpoint, the sign-in page and the
redirect of a protected page. Prints an evidence block at the end.

Options:
  --skip-tests    Reuse the build without running the test suite.
  --skip-db       Do not start the bundled PostgreSQL container; use the
                  database already configured in .env.
  -h, --help      Show this help.

Exit codes: 0 rehearsal passed, 1 a step failed, 64 usage error.
EOF
}

run_tests="true"
start_database="true"

while (( $# > 0 ))
do
    case "$1" in
        --skip-tests)
            run_tests="false"
            ;;
        --skip-db)
            start_database="false"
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

if [[ ! -f "$DESS_ENV_FILE" ]]
then
    echo "error: .env is missing; see ./ops/dev/bootstrap.sh --help." >&2
    exit 1
fi

dess_load_env
: "${WILDFLY_HOME:?Set WILDFLY_HOME in .env or in the shell (see .env.example)}"
dess_require_db_password

log_file="$(mktemp)"
trap 'rm -f "$log_file"' EXIT

started_at="$(date -u +%Y-%m-%dT%H:%M:%SZ)"
commit="$(git -C "$DESS_REPO_ROOT" rev-parse --short HEAD 2>/dev/null || echo unknown)"

if [[ "$run_tests" == "true" ]]
then
    echo "== Maven verify"
    if ! (cd "$DESS_REPO_ROOT" && mvn -B -ntp clean verify 2>&1 | tee "$log_file")
    then
        echo "error: the Maven verify phase failed; see $log_file" >&2
        exit 1
    fi
    tests_line="$(grep -E '^\[(INFO|WARNING)\] Tests run:' "$log_file" \
        | grep -v ' -- in ' | tail -n 1 | sed -E 's/^\[(INFO|WARNING)\] //' || true)"
else
    echo "== Maven build without tests"
    if ! (cd "$DESS_REPO_ROOT" && mvn -B -ntp clean package -DskipTests 2>&1 | tee "$log_file")
    then
        echo "error: the Maven package phase failed; see $log_file" >&2
        exit 1
    fi
    tests_line="Tests skipped (--skip-tests)"
fi

echo "== Deploy"
deploy_args=(--skip-build)
if [[ "$start_database" == "true" ]]
then
    deploy_args+=(--with-db)
fi
"$DESS_REPO_ROOT/ops/wildfly/run.sh" "${deploy_args[@]}"

echo "== Smoke checks"
"$SCRIPT_DIR/health.sh"

base="$(dess_app_url)"
login_code="$(curl --silent --show-error --max-time 10 --output /dev/null \
    --write-out '%{http_code}' "${base}login")"
protected_code="$(curl --silent --show-error --max-time 10 --output /dev/null \
    --write-out '%{http_code}' "${base}app")"

if [[ "$login_code" != "200" ]]
then
    echo "error: the sign-in page returned HTTP $login_code" >&2
    exit 1
fi

case "$protected_code" in
    302|303)
        ;;
    *)
        echo "error: /app without a session returned HTTP $protected_code, expected a redirect" >&2
        exit 1
        ;;
esac

finished_at="$(date -u +%Y-%m-%dT%H:%M:%SZ)"

cat <<EOF

== Release rehearsal evidence
started:          $started_at
finished:         $finished_at
commit:           $commit
tests:            ${tests_line:-unknown}
health:           $(dess_app_url)api/health
sign-in page:     HTTP $login_code
protected /app:   HTTP $protected_code (redirect without a session)
database:         $DESS_DB_NAME at $DESS_DB_HOST:$DESS_DB_PORT
EOF
