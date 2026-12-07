#!/usr/bin/env bash
#
# Forced command for the CI key in ~deploy/.ssh/authorized_keys. The key may run
# "dess-deploy <args>" and nothing else; dess-deploy validates each argument.
#
set -euo pipefail
set -f

read -r -a args <<<"${SSH_ORIGINAL_COMMAND:-}"

if [[ "${args[0]:-}" != "dess-deploy" ]]
then
    echo "error: this key may only run dess-deploy" >&2
    exit 1
fi

exec /usr/local/bin/dess-deploy "${args[@]:1}"
