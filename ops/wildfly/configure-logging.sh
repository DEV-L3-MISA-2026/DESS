#!/usr/bin/env bash
#
# Applies the server.log rotation policy (ops/wildfly/logging.cli) to the running WildFly.
# The change takes effect at once; no restart is needed. Running it again is safe.
#
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
# shellcheck source=../lib/env.sh
source "$SCRIPT_DIR/../lib/env.sh"

dess_load_env

: "${WILDFLY_HOME:?Set WILDFLY_HOME in .env or in the shell (see .env.example)}"

if ! dess_cli --connect --command=":read-attribute(name=server-state)" >/dev/null 2>&1
then
    echo "error: WildFly is not running; start it before configuring the logs." >&2
    exit 1
fi

dess_cli --connect --file="$SCRIPT_DIR/logging.cli" >/dev/null
echo "server.log rotates at 10 MB and keeps 5 old files."
