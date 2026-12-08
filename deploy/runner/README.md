# Self-hosted CI runner

The team server (`serveur-dess`) runs the GitHub Actions jobs of this repository: the `build`
job on every pull request and push, and the deployments after a green push.

## Isolation

The runner executes pull-request code on the machine that also hosts prod. These limits keep
that code away from the environments:

| Measure | Effect |
| --- | --- |
| User `gh-runner`, not in the `docker` group | Jobs cannot use the system Docker daemon that runs dev, test and prod. |
| Rootless Docker for `gh-runner` | Testcontainers and service containers run in a separate daemon with its own images and networks. |
| `DOCKERD_ROOTLESS_ROOTLESSKIT_DISABLE_HOST_LOOPBACK=true` | Job containers cannot reach services on the host loopback. |
| `/etc/sudoers.d/dess-runner` | The only privilege is `sudo -u deploy /usr/local/bin/dess-deploy`, which validates its arguments. |

Only collaborators can push to this private repository. A pull request from a fork would also
run here, so keep forks disabled for this repository.

## Install

Run once as root on the server, from a copy of this folder:

```bash
curl -fsSLO https://raw.githubusercontent.com/moby/moby/docker-v29.1.3/contrib/dockerd-rootless.sh
sudo bash setup-runner.sh ./dockerd-rootless.sh
```

Use the `dockerd-rootless.sh` of the installed Docker version (`docker --version`).

Then give the runner its tools. The site link is slow: a job that downloads the JDK (about
200 MB) or every Maven dependency goes past its 30-minute timeout. `seed-runner.sh` copies the
JDK 21 and Maven out of the `maven:3.9-eclipse-temurin-21` image that the deployments already
use. It puts the JDK where `actions/setup-java` looks first, and pulls the Testcontainers image
into the runner's Docker. You can pass a packed Maven repository from a team member's machine,
copied over the local network:

```bash
tar -czf m2.tar.gz -C ~/.m2 repository     # on a machine that has built the project
sudo bash seed-runner.sh m2.tar.gz          # on the server
```

Run `seed-runner.sh` again after a JDK update of the image.

The runner works in English (`LANG=C.UTF-8` in its `.env`). The server itself is in French,
and some tests compare JDK messages, such as XML parser errors, with their English text.

## Register (repository admin)

1. On GitHub: **Settings → Actions → Runners → New self-hosted runner**, Linux x64.
   Copy the token from the `config.sh` line. It is valid for one hour.
2. On the server:

   ```bash
   cd /home/gh-runner/actions-runner
   sudo -u gh-runner ./config.sh --unattended \
       --url https://github.com/DEV-L3-MISA-2026/DESS \
       --token <TOKEN> --name serveur-dess --labels dess
   sudo ./svc.sh install gh-runner
   sudo ./svc.sh start
   ```

3. The runner appears as **Idle** in Settings → Actions → Runners.

Workflows select it with `runs-on: [self-hosted, linux, dess]`.

## Operate

```bash
sudo /home/gh-runner/actions-runner/svc.sh status
journalctl -u 'actions.runner.*' -f
sudo -u gh-runner XDG_RUNTIME_DIR=/run/user/$(id -u gh-runner) \
    DOCKER_HOST=unix:///run/user/$(id -u gh-runner)/docker.sock docker system df
```

If the runner is offline, every pull request waits for the `build` check. Start the service
again, or switch `runs-on` back to `ubuntu-latest` in a pull request.
