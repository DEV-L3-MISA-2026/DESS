#!/usr/bin/env bash
#
# Nightly backup check for the DESS environments on the team server. Installed as
# /usr/local/bin/dess-backup-check and run by dess-backup-check.timer as the deploy user.
#
# For each deployed environment (or the ones named as arguments):
#   1. dump its database with pg_dump (custom format) into /srv/dess/backups/<env>/;
#   2. restore the dump into a throwaway PostgreSQL 17 container with no network;
#   3. check a known row in the restored copy and compare the migration history;
#   4. keep the last KEEP_DUMPS dumps.
# A backup that cannot be restored is not a backup: any failing step fails the run.
#
# Exit codes: 0 every check passed, 1 a check failed, 64 usage error.
#
set -euo pipefail

DESS_ROOT="${DESS_ROOT:-/srv/dess}"
BACKUPS="$DESS_ROOT/backups"
HISTORY="$DESS_ROOT/backup.log"
KEEP_DUMPS="${KEEP_DUMPS:-7}"
RESTORE_IMAGE="postgres:17"

# The known row: the admin account seeded at first start. A test may override the query;
# it must print 1 when the row is present.
CHECK_SQL="${DESS_BACKUP_CHECK_SQL:-select count(*) from security_account where lower(username) = 'admin'}"

cd "$DESS_ROOT"

log()
{
    echo "$*"
}

record()
{
    echo "$(date -u +%FT%TZ) $*" >> "$HISTORY"
}

# Prints one value from an environment's .env file without running the file.
env_value()
{
    sed -n "s/^$2=//p" "$DESS_ROOT/$1/.env" | tail -n 1
}

# Runs one SQL query in a container and prints the bare result.
query()
{
    local container="$1" user="$2" db="$3" sql="$4"
    docker exec "$container" psql -U "$user" -d "$db" -tAq -v ON_ERROR_STOP=1 -c "$sql"
}

check_env()
{
    local env="$1"
    local source="dess-$env-postgres-1"
    local user db stamp dump restore size known history_source history_restored

    user="$(env_value "$env" DESS_DB_USER)"; user="${user:-dess}"
    db="$(env_value "$env" DESS_DB_NAME)"; db="${db:-dess}"
    stamp="$(date -u +%Y%m%dT%H%M%SZ)"
    dump="$BACKUPS/$env/$env-$stamp.dump"
    restore="dess-restore-check-$env"

    if ! docker inspect -f '{{.State.Running}}' "$source" 2>/dev/null | grep -q true
    then
        log "$env: FAILED, database container $source is not running."
        record "$env backup-check FAILED container-not-running"
        return 1
    fi

    # Dumps hold the whole database: only the deploy user may read them.
    install -d -m 700 "$BACKUPS" "$BACKUPS/$env"
    if ! docker exec "$source" pg_dump -U "$user" -d "$db" -Fc > "$dump" || [[ ! -s "$dump" ]]
    then
        rm -f "$dump"
        log "$env: FAILED, pg_dump did not produce a dump."
        record "$env backup-check FAILED dump"
        return 1
    fi
    size="$(du -h "$dump" | cut -f1)"

    history_source="$(query "$source" "$user" "$db" "select count(*) from flyway_schema_history where success")"

    # The copy runs with no network and is removed whatever happens.
    docker rm -f "$restore" >/dev/null 2>&1 || true
    trap 'docker rm -f "'"$restore"'" >/dev/null 2>&1 || true' RETURN
    docker run -d --name "$restore" --network none \
        -e POSTGRES_PASSWORD=restore-check -e POSTGRES_USER="$user" -e POSTGRES_DB="$db" \
        "$RESTORE_IMAGE" >/dev/null

    local ready="false" attempt
    for attempt in $(seq 1 60)
    do
        if docker exec "$restore" pg_isready -U "$user" -d "$db" -q 2>/dev/null \
            && docker exec "$restore" psql -U "$user" -d "$db" -tAqc "select 1" >/dev/null 2>&1
        then
            ready="true"
            break
        fi
        sleep 1
    done
    if [[ "$ready" != "true" ]]
    then
        log "$env: FAILED, the restore container did not start."
        record "$env backup-check FAILED restore-container"
        return 1
    fi

    if ! docker exec -i "$restore" pg_restore -U "$user" -d "$db" --no-owner --exit-on-error < "$dump"
    then
        log "$env: FAILED, pg_restore could not restore $dump."
        record "$env backup-check FAILED restore file=$dump"
        return 1
    fi

    known="$(query "$restore" "$user" "$db" "$CHECK_SQL" 2>/dev/null || echo error)"
    history_restored="$(query "$restore" "$user" "$db" "select count(*) from flyway_schema_history where success" 2>/dev/null || echo error)"

    if [[ "$known" != "1" ]]
    then
        log "$env: FAILED, the known row is missing in the restored copy (query returned '$known')."
        record "$env backup-check FAILED known-row-missing file=$dump"
        return 1
    fi
    if [[ "$history_restored" != "$history_source" ]]
    then
        log "$env: FAILED, $history_restored migrations restored, $history_source expected."
        record "$env backup-check FAILED migration-history file=$dump"
        return 1
    fi

    # Retention: the newest KEEP_DUMPS dumps stay.
    ls -1t "$BACKUPS/$env"/*.dump | tail -n +$((KEEP_DUMPS + 1)) | xargs -r rm -f

    log "$env: OK, $dump ($size) restored; known row present; $history_restored migrations."
    record "$env backup-check ok file=$dump size=$size migrations=$history_restored"
}

envs=("$@")
if (( ${#envs[@]} == 0 ))
then
    for env in dev test prod
    do
        [[ -f "$DESS_ROOT/$env/deployed" ]] && envs+=("$env")
    done
fi

status=0
for env in "${envs[@]}"
do
    case "$env" in
        dev|test|prod) ;;
        *) echo "error: unknown environment: $env (use dev, test or prod)" >&2; exit 64 ;;
    esac
    check_env "$env" || status=1
done

if (( ${#envs[@]} == 0 ))
then
    echo "No deployed environment; nothing to check."
fi
exit "$status"
