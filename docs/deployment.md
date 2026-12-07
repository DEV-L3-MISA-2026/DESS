# Deployment runbook

DESS runs three environments on one server: `dev`, `test` and `prod`. Only the team and the
professor can reach them, through a private Tailscale network (a "tailnet"). Nothing is exposed
to the Internet.

## Layout

```text
Tailnet (private)
 ├─ serveur-dess   the host: SSH for the team and for CI deployments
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
- The CI key in `~deploy/.ssh/authorized_keys` can only run `dess-deploy`
  ([deploy/dess-deploy-ssh.sh](../deploy/dess-deploy-ssh.sh)).
- `/srv/dess/<env>/.env` holds the secrets of each environment, mode 600. The template is
  [deploy/env.example](../deploy/env.example).
- `/srv/dess/releases/<commit>/` keeps the Compose file of each built commit.
- `/srv/dess/deploy.log` records every deployment.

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

## One-time setup

### Tailscale (tailnet administrator)

1. In the admin console, enable MagicDNS and HTTPS certificates.
2. Add the tags and access rules to the policy file:

   ```jsonc
   "tagOwners": {
     "tag:ci":          ["autogroup:admin"],
     "tag:dess-server": ["autogroup:admin"],
     "tag:dess-dev":    ["autogroup:admin"],
     "tag:dess-test":   ["autogroup:admin"],
     "tag:dess-prod":   ["autogroup:admin"]
   },
   "grants": [
     // CI reaches only SSH on the server.
     { "src": ["tag:ci"], "dst": ["tag:dess-server"], "ip": ["22"] },
     // The team reaches every environment and the server.
     { "src": ["autogroup:member"], "dst": ["tag:dess-server", "tag:dess-dev", "tag:dess-test", "tag:dess-prod"], "ip": ["*"] }
   ]
   ```

3. Create one auth key per environment, tagged `tag:dess-dev`, `tag:dess-test` and
   `tag:dess-prod`. Put each key in `TS_AUTHKEY` of the matching `/srv/dess/<env>/.env`. After the
   first start, the node identity lives in the `ts-state` volume and the key is no longer used.
4. Create an OAuth client with the `auth_keys` write scope and tag `tag:ci`, for GitHub Actions.
5. Share the `dess-test` and `dess` nodes with the professor's Tailscale account
   (Machines → Share). The professor sees only those two nodes.

### GitHub (repository owner)

Create the Environments `dev`, `test` and `prod`. Require a reviewer on `prod`. Add:

| Kind | Name | Value |
| --- | --- | --- |
| Secret | `TS_OAUTH_CLIENT_ID` | OAuth client id from Tailscale |
| Secret | `TS_OAUTH_SECRET` | OAuth client secret from Tailscale |
| Secret | `DEPLOY_SSH_KEY` | Private key of the CI deploy key |
| Secret | `DEPLOY_KNOWN_HOSTS` | Output of `ssh-keyscan serveur-dess` from inside the tailnet |
| Variable | `DEPLOY_HOST` | `serveur-dess` (the server's MagicDNS name) |

## Limits

- One server means no redundancy. Back up the `prod` database off the server.
- The application has no production hardening. It is only reachable inside the tailnet.
- Accounts `admin` and `professor` are created on first start from the passwords in `.env`.
