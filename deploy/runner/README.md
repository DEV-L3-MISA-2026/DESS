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
