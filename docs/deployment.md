# Deployment runbook

DESS runs three environments on one server: `dev`, `test` and `prod`. Only the team and the
professor can reach them, through a private Tailscale network (a "tailnet"). Nothing is exposed
to the Internet.

## Layout

```text
Tailnet (private)
 ├─ serveur-dess   the host: SSH for the team; it also runs the CI runner
 ├─ dess-dev       Tailscale node of the dev environment   (team)
 ├─ dess-test      Tailscale node of the test environment  (team + professor)
 └─ dess           Tailscale node of the prod environment  (team + professor)
```

Each environment is one Docker Compose project (`dess-dev`, `dess-test`, `dess-prod`) built from
[deploy/compose.yaml](../deploy/compose.yaml). It has four services:

| Service | Role |
| --- | --- |
| `postgres` | PostgreSQL 17 with its own volume. No port is published on the host. |
| `migrate` | Flyway. It applies `db-migration/` once, then exits. The app waits for it. |
| `app` | WildFly 42 with the WAR and the `java:/jdbc/DessDS` datasource. |
| `tailscale` | The environment's node. `tailscale serve` gives HTTPS and proxies to `app:8080`. |

The application is at `https://<node>.<tailnet>.ts.net/dess-app/`.

Environments never share a network, a volume, a password or a Tailscale identity.

## Flow

| Event | Environment | How |
| --- | --- | --- |
| Push to `dev` with green CI | `dev` | Automatic |
| Tag `vX.Y.Z-rc.N` with green CI | `test` | Automatic |
| Tag `vX.Y.Z` with green CI | `prod` | After a reviewer approves the `prod` GitHub Environment |

The images are built **once** per commit, on the server, and tagged with the commit id. `test`
and `prod` reuse the images that `dev` built. `prod` refuses a commit that did not pass in `test`.

After each deployment, a smoke test checks `/api/health`, `/login` (HTTP 200) and `/app`
(redirect to sign-in). When it fails, the environment goes back to its previous commit.

## Server

- Ubuntu 24.04, Docker and Tailscale.
- `/usr/local/bin/dess-deploy` is the deployment tool. Source: [deploy/dess-deploy.sh](../deploy/dess-deploy.sh).
- The `deploy` user runs deployments. It is in the `docker` group and has no password.
- The GitHub Actions runner runs on the server as `gh-runner`, with its own rootless Docker. Its
  only privilege is `sudo -u deploy dess-deploy`. See [deploy/runner/README.md](../deploy/runner/README.md).
- `/srv/dess/<env>/.env` holds the secrets of each environment, mode 600. The template is
  [deploy/env.example](../deploy/env.example).
- `/srv/dess/releases/<commit>/` keeps the Compose file of each built commit.
- `/srv/dess/deploy.log` records every deployment.
- `dess-boot.service` runs `dess-deploy boot` after every reboot
  ([deploy/systemd/dess-boot.service](../deploy/systemd/dess-boot.service)). Docker restarts the
  containers without their order, so WildFly could start before PostgreSQL. The service starts
  each deployed environment in order, restarts an unhealthy application and runs the smoke test.
  Until HTTPS is enabled on the tailnet, it also restores plain HTTP on port 80.

## Commands on the server

```bash
sudo -u deploy dess-deploy status            # deployed commit and containers per environment
sudo -u deploy dess-deploy rollback test     # redeploy the previous commit of test
sudo -u deploy dess-deploy up test <commit>  # deploy a built commit by hand
```

Logs of one environment:

```bash
cd /srv/dess/releases/$(cat /srv/dess/dev/deployed)
sudo -u deploy docker compose --env-file /srv/dess/dev/.env logs -f app
```

## Nightly backup check

A backup that was never restored is not a backup. Every night at 02:30,
`dess-backup-check.timer` runs [deploy/dess-backup-check.sh](../deploy/dess-backup-check.sh)
(installed as `/usr/local/bin/dess-backup-check`) for each deployed environment. The script:

1. dumps the database with `pg_dump` into `/srv/dess/backups/<env>/` (mode 700);
2. restores the dump into a throwaway PostgreSQL 17 container with no network;
3. checks the known row, the `admin` account, and compares the number of applied migrations;
4. keeps the last 7 dumps.

If the server was off at 02:30, the check runs at the next boot.

| Where | What you see |
| --- | --- |
| `/srv/dess/backup.log` | One line per environment and run: `ok` with the file and size, or `FAILED` with the reason |
| `systemctl status dess-backup-check` | `failed` when any check failed; `systemctl --failed` lists it |
| `journalctl -u dess-backup-check` | The full output of each run |

Run it by hand:

```bash
sudo systemctl start dess-backup-check     # every deployed environment, as the timer does
sudo -u deploy dess-backup-check test      # one environment
```

The dumps stay on the server, so they do not protect against a disk failure. Copy
`/srv/dess/backups/prod/` to another machine as well.

Install, once:

```bash
sudo install -m 755 deploy/dess-backup-check.sh /usr/local/bin/dess-backup-check
sudo install -m 644 deploy/systemd/dess-backup-check.{service,timer} /etc/systemd/system/
sudo systemctl daemon-reload && sudo systemctl enable --now dess-backup-check.timer
```

## Availability monitoring

Every minute, `dess-monitor.timer` runs [deploy/dess-monitor.sh](../deploy/dess-monitor.sh)
(installed as `/usr/local/bin/dess-monitor`). It requests `/dess-app/api/health` of each deployed
environment through the tailnet, the way a user does.

| File in `/srv/dess/monitor/` | Content |
| --- | --- |
| `<env>.csv` | One line per check: time (UTC), HTTP code, response time in seconds, `up` or `down`. About one week is kept. |
| `<env>.state` | Failures in a row, and whether an alert is open |
| `alerts.log` | Every alert and recovery |

After 3 failed checks in a row, the monitor sends **one** `DOWN` alert. When the environment
answers again, it sends **one** `RECOVERED` notice. An outage gives two messages, not one per
minute. Alerts go to the system journal (`journalctl -t dess-monitor -p err`) and to `alerts.log`.
To receive them elsewhere, put a webhook that accepts a plain-text POST in
`/srv/dess/monitor.env`:

```bash
ALERT_WEBHOOK_URL=https://ntfy.sh/<private-topic>
```

Response times of the last hour, for example:

```bash
tail -n 60 /srv/dess/monitor/prod.csv
```

Install, once:

```bash
sudo install -m 755 deploy/dess-monitor.sh /usr/local/bin/dess-monitor
sudo install -m 644 deploy/systemd/dess-monitor.{service,timer} /etc/systemd/system/
sudo systemctl daemon-reload && sudo systemctl enable --now dess-monitor.timer
```

## One-time setup

### Tailscale (tailnet administrator)

1. In the admin console, enable MagicDNS and HTTPS certificates.
2. Add the tags and access rules to the policy file:

   ```jsonc
   "tagOwners": {
     "tag:dess-server": ["autogroup:admin"],
     "tag:dess-dev":    ["autogroup:admin"],
     "tag:dess-test":   ["autogroup:admin"],
     "tag:dess-prod":   ["autogroup:admin"]
   },
   "grants": [
     // The team reaches every environment and the server.
     { "src": ["autogroup:member"], "dst": ["tag:dess-server", "tag:dess-dev", "tag:dess-test", "tag:dess-prod"], "ip": ["*"] }
   ]
   ```

3. Create one auth key per environment, tagged `tag:dess-dev`, `tag:dess-test` and
   `tag:dess-prod`. Put each key in `TS_AUTHKEY` of the matching `/srv/dess/<env>/.env`. After the
   first start, the node identity lives in the `ts-state` volume and the key is no longer used.
4. Share the `dess-test` and `dess` nodes with the professor's Tailscale account
   (Machines → Share). The professor sees only those two nodes.

### GitHub (repository owner)

1. Register the self-hosted runner: [deploy/runner/README.md](../deploy/runner/README.md).
2. Create the Environments `dev`, `test` and `prod`. Require a reviewer on `prod`.

No secret is needed: the runner deploys on the machine it runs on.

## Limits

- One server means no redundancy. Back up the `prod` database off the server.
- The application has no production hardening. It is only reachable inside the tailnet.
- Accounts `admin` and `professor` are created on first start from the passwords in `.env`.
