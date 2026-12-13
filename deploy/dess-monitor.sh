#!/usr/bin/env bash
#
# Availability probe for the DESS environments on the team server. Installed as
# /usr/local/bin/dess-monitor and run every minute by dess-monitor.timer as the deploy user.
#
# For each deployed environment it requests /dess-app/api/health through the tailnet, the way
# a user reaches it, and appends the result to <env>.csv. After FAIL_THRESHOLD failures in a
# row it raises one alert; when the environment answers again it sends one recovery notice.
# An outage therefore gives two messages, not one per minute.
#
# Alerts go to the system journal (priority err), to alerts.log and, when ALERT_WEBHOOK_URL is
# set in /srv/dess/monitor.env, to that URL as a plain-text POST (ntfy, a chat webhook, ...).
#
# Exit codes: 0 always for a probe run (a down environment is data, not an error), 64 usage error.
#
set -euo pipefail

DESS_ROOT="${DESS_ROOT:-/srv/dess}"
DIR="${DESS_MONITOR_DIR:-$DESS_ROOT/monitor}"
FAIL_THRESHOLD="${FAIL_THRESHOLD:-3}"
# About one week of samples at one per minute.
KEEP_LINES="${KEEP_LINES:-10080}"

cd "$DESS_ROOT"
install -d -m 750 "$DIR"

ALERT_WEBHOOK_URL=""
if [[ -f "$DESS_ROOT/monitor.env" ]]
then
    ALERT_WEBHOOK_URL="$(sed -n 's/^ALERT_WEBHOOK_URL=//p' "$DESS_ROOT/monitor.env" | tail -n 1)"
fi

alert()
{
    local message="$1"
    echo "$(date -u +%FT%TZ) $message" >> "$DIR/alerts.log"
    logger -t dess-monitor -p daemon.err "$message" || true
    if [[ -n "$ALERT_WEBHOOK_URL" ]]
    then
        curl -fsS --max-time 10 -H 'Content-Type: text/plain' --data "$message" \
            "$ALERT_WEBHOOK_URL" >/dev/null || logger -t dess-monitor "webhook failed" || true
    fi
    echo "$message"
}

# MagicDNS suffix of the tailnet, for example tailf98546.ts.net.
tailnet_suffix()
{
    tailscale status --json 2>/dev/null \
        | sed -n 's/.*"MagicDNSSuffix": *"\([^"]*\)".*/\1/p' | head -n 1
}

probe_env()
{
    local env="$1" suffix="$2" url host result code seconds state fails alerted

    if [[ -n "${DESS_MONITOR_URL:-}" ]]
    then
        url="$DESS_MONITOR_URL"
    else
        host="$(sed -n 's/^TS_HOSTNAME=//p' "$DESS_ROOT/$env/.env" | tail -n 1)"
        url="http://$host.$suffix/dess-app/api/health"
    fi

    result="$(curl -s -o /tmp/dess-monitor-$$ -w '%{http_code} %{time_total}' --max-time 10 "$url" || true)"
    code="${result%% *}"
    seconds="${result##* }"
    if [[ "$code" == "200" ]] && grep -q '"UP"' /tmp/dess-monitor-$$ 2>/dev/null
    then
        state="up"
    else
        state="down"
    fi
    rm -f /tmp/dess-monitor-$$

    # History: timestamp, HTTP code, response time in seconds, state.
    echo "$(date -u +%FT%TZ),${code:-000},${seconds:-0},$state" >> "$DIR/$env.csv"
    if (( $(wc -l < "$DIR/$env.csv") > KEEP_LINES + 1000 ))
    then
        tail -n "$KEEP_LINES" "$DIR/$env.csv" > "$DIR/$env.csv.tmp" && mv "$DIR/$env.csv.tmp" "$DIR/$env.csv"
    fi

    fails=0
    alerted="no"
    if [[ -f "$DIR/$env.state" ]]
    then
        read -r fails alerted < "$DIR/$env.state" || true
    fi

    if [[ "$state" == "up" ]]
    then
        if [[ "$alerted" == "yes" ]]
        then
            alert "RECOVERED: DESS $env answers again (HTTP $code in ${seconds}s)."
        fi
        fails=0
        alerted="no"
    else
        fails=$((fails + 1))
        if (( fails >= FAIL_THRESHOLD )) && [[ "$alerted" != "yes" ]]
        then
            alert "DOWN: DESS $env failed $fails checks in a row (last: HTTP ${code:-000}, $url)."
            alerted="yes"
        fi
    fi
    echo "$fails $alerted" > "$DIR/$env.state"
}

envs=("$@")
if (( ${#envs[@]} == 0 ))
then
    for env in dev test prod
    do
        [[ -f "$DESS_ROOT/$env/deployed" ]] && envs+=("$env")
    done
fi

suffix="$(tailnet_suffix)"
for env in "${envs[@]}"
do
    case "$env" in
        dev|test|prod) ;;
        *) echo "error: unknown environment: $env (use dev, test or prod)" >&2; exit 64 ;;
    esac
    probe_env "$env" "$suffix"
done
