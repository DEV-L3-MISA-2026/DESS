#!/usr/bin/env bash
#
# Server-side deployment tool for DESS. It is installed as /usr/local/bin/dess-deploy and
# runs as the deploy user. All environments share this host, so the local Docker image
# store acts as the registry: a commit is built once, then the same images move from dev
# to test to prod by tag.
#
#   git archive --format=tar <sha> | ssh deploy@serveur-dess dess-deploy build <sha>
#   ssh deploy@serveur-dess dess-deploy up dev <sha>
#
set -euo pipefail

DESS_ROOT="${DESS_ROOT:-/srv/dess}"
RELEASES="$DESS_ROOT/releases"

# Callers such as the CI runner start this tool from a folder the deploy user cannot read,
# and Docker Compose fails there. Work from the deployment root instead.
cd "$DESS_ROOT"
KEEP_RELEASES=10

usage()
{
    cat <<EOF
Usage: $(basename "$0") <command> [args]

Commands:
  build <sha>        Read a source tar on stdin, build dess-app:<sha> and dess-migrate:<sha>.
  up <env> <sha>     Deploy <sha> to dev, test or prod. Rolls back when the smoke test fails.
  status [env]       Show the deployed commit and container state.
  rollback <env>     Deploy the previous commit of <env> again.
  boot               Start every deployed environment in order and check it (run by systemd).

Exit codes: 0 success, 1 failure, 64 usage error.
EOF
}

die()
{
    echo "error: $*" >&2
    exit 1
}

check_sha()
{
    [[ "$1" =~ ^[0-9a-f]{7,40}$ ]] || die "invalid commit id: $1"
}

check_env()
{
    case "$1" in
        dev|test|prod) ;;
        *) die "unknown environment: $1 (use dev, test or prod)" ;;
    esac
    [[ -f "$DESS_ROOT/$1/.env" ]] || die "$DESS_ROOT/$1/.env is missing"
}

compose()
{
    local env="$1" sha="$2"
    shift 2
    DESS_TAG="$sha" docker compose \
        --env-file "$DESS_ROOT/$env/.env" \
        -f "$RELEASES/$sha/compose.yaml" "$@"
}

cmd_build()
{
    local sha="$1" work
    check_sha "$sha"

    # Build once: test and prod must run the exact images that dev already ran.
    if [[ -f "$RELEASES/$sha/compose.yaml" ]] \
        && docker image inspect "dess-app:$sha" "dess-migrate:$sha" >/dev/null 2>&1
    then
        cat >/dev/null
        echo "Images for $sha already exist; nothing to build."
        return 0
    fi

    work="$(mktemp -d)"
    trap 'rm -rf "$work"' RETURN

    tar -x -C "$work"
    [[ -f "$work/deploy/Dockerfile" ]] || die "the archive has no deploy/Dockerfile"

    docker build -f "$work/deploy/Dockerfile" --target migrate -t "dess-migrate:$sha" "$work"
    docker build -f "$work/deploy/Dockerfile" --target app -t "dess-app:$sha" "$work"

    # Keep the Compose file of this commit, so a rollback also restores its runtime layout.
    mkdir -p "$RELEASES/$sha"
    cp -r "$work/deploy/compose.yaml" "$work/deploy/tailscale" "$RELEASES/$sha/"

    prune_releases
    echo "Built dess-app:$sha and dess-migrate:$sha."
}

prune_releases()
{
    local in_use old
    in_use="$(cat "$DESS_ROOT"/*/deployed "$DESS_ROOT"/*/previous 2>/dev/null || true)"
    for old in $(ls -1t "$RELEASES" | tail -n +$((KEEP_RELEASES + 1)))
    do
        grep -qx "$old" <<<"$in_use" && continue
        rm -rf "${RELEASES:?}/$old"
        docker image rm "dess-app:$old" "dess-migrate:$old" >/dev/null 2>&1 || true
    done
}

# Prints the HTTP status of a path, requested from inside the app container.
http_code()
{
    compose "$1" "$2" exec -T app \
        curl -s -o /dev/null --max-time 10 -w '%{http_code}' "http://localhost:8080/dess-app/$3" || true
}

smoke_test()
{
    local env="$1" sha="$2" health login protected tailnet="down" attempt
    health="$(compose "$env" "$sha" exec -T app \
        curl -fsS --max-time 10 http://localhost:8080/dess-app/api/health 2>/dev/null || true)"
    login="$(http_code "$env" "$sha" login)"
    protected="$(http_code "$env" "$sha" app)"

    # The app is useless if nobody can reach it: the node must be logged in to the tailnet.
    for attempt in 1 2 3 4 5 6
    do
        if compose "$env" "$sha" exec -T tailscale tailscale status --json 2>/dev/null \
            | grep -q '"BackendState": *"Running"'
        then
            tailnet="up"
            break
        fi
        sleep 5
    done

    echo "smoke: health=${health:-none} login=$login protected=$protected tailnet=$tailnet"
    [[ "$health" == *'"UP"'* && "$login" == "200" && "$protected" =~ ^30[1-3]$ && "$tailnet" == "up" ]]
}

cmd_up()
{
    local env="$1" sha="$2" current=""
    check_env "$env"
    check_sha "$sha"
    [[ -f "$RELEASES/$sha/compose.yaml" ]] || die "commit $sha is not built; run build first"
    docker image inspect "dess-app:$sha" >/dev/null 2>&1 || die "image dess-app:$sha is missing"

    if [[ "$env" == "prod" ]] && ! grep -q " test $sha ok$" "$DESS_ROOT/deploy.log" 2>/dev/null
    then
        die "commit $sha never passed in test; deploy it to test first"
    fi

    [[ -f "$DESS_ROOT/$env/deployed" ]] && current="$(cat "$DESS_ROOT/$env/deployed")"

    echo "Deploying $sha to $env (was: ${current:-nothing})."
    if compose "$env" "$sha" up -d --remove-orphans --wait --wait-timeout 300 && smoke_test "$env" "$sha"
    then
        if [[ -n "$current" && "$current" != "$sha" ]]
        then
            echo "$current" > "$DESS_ROOT/$env/previous"
        fi
        echo "$sha" > "$DESS_ROOT/$env/deployed"
        ensure_http_serve "$env" "$sha" || true
        echo "$(date -u +%FT%TZ) $env $sha ok" >> "$DESS_ROOT/deploy.log"
        echo "$env now runs $sha."
        return 0
    fi

    echo "$(date -u +%FT%TZ) $env $sha FAILED" >> "$DESS_ROOT/deploy.log"
    compose "$env" "$sha" logs --tail 80 app migrate >&2 || true
    if [[ -n "$current" && "$current" != "$sha" ]]
    then
        echo "Smoke test failed; rolling $env back to $current." >&2
        compose "$env" "$current" up -d --remove-orphans --wait --wait-timeout 300 || true
    fi
    die "deployment of $sha to $env failed"
}

# Until HTTPS is enabled on the tailnet, the Tailscale container drops its serve config
# at every start. This restores plain HTTP on port 80, which stays inside the tailnet.
ensure_http_serve()
{
    local env="$1" sha="$2"
    if compose "$env" "$sha" exec -T tailscale tailscale serve status 2>&1 | grep -q "No serve config"
    then
        compose "$env" "$sha" exec -T tailscale tailscale serve --bg --tcp 80 tcp://app:8080 >/dev/null
        echo "$env: restored HTTP on port 80 (enable HTTPS on the tailnet to make this unnecessary)."
    fi
}

# After a reboot Docker restarts containers without the Compose order, so WildFly can start
# before PostgreSQL and fail its deployment. Compose restores the order: database, migration,
# then the application, which is restarted when it is not healthy.
cmd_boot()
{
    local env sha failed=0
    for env in dev test prod
    do
        [[ -f "$DESS_ROOT/$env/deployed" ]] || continue
        sha="$(cat "$DESS_ROOT/$env/deployed")"
        echo "== $env ($sha)"

        if ! compose "$env" "$sha" up -d --wait --wait-timeout 300
        then
            echo "$env: not healthy; restarting the application."
            compose "$env" "$sha" restart app
            compose "$env" "$sha" up -d --wait --wait-timeout 300 || true
        fi

        if smoke_test "$env" "$sha"
        then
            ensure_http_serve "$env" "$sha" || true
            echo "$(date -u +%FT%TZ) $env $sha boot-ok" >> "$DESS_ROOT/deploy.log"
        else
            echo "$(date -u +%FT%TZ) $env $sha boot-FAILED" >> "$DESS_ROOT/deploy.log"
            failed=1
        fi
    done
    return "$failed"
}

cmd_status()
{
    local env
    for env in ${1:-dev test prod}
    do
        if [[ -f "$DESS_ROOT/$env/deployed" ]]
        then
            local sha
            sha="$(cat "$DESS_ROOT/$env/deployed")"
            echo "== $env: $sha"
            compose "$env" "$sha" ps --format 'table {{.Service}}\t{{.State}}\t{{.Status}}'
        else
            echo "== $env: not deployed"
        fi
    done
}

cmd_rollback()
{
    local env="$1" previous
    check_env "$env"
    [[ -f "$DESS_ROOT/$env/previous" ]] || die "$env has no previous deployment"
    previous="$(cat "$DESS_ROOT/$env/previous")"
    cmd_up "$env" "$previous"
}

case "${1:-}" in
    build)    [[ $# -eq 2 ]] || { usage >&2; exit 64; }; cmd_build "$2" ;;
    up)       [[ $# -eq 3 ]] || { usage >&2; exit 64; }; cmd_up "$2" "$3" ;;
    status)   cmd_status "${2:-}" ;;
    rollback) [[ $# -eq 2 ]] || { usage >&2; exit 64; }; cmd_rollback "$2" ;;
    boot)     cmd_boot ;;
    -h|--help) usage ;;
    *)        usage >&2; exit 64 ;;
esac
