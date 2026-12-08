#!/usr/bin/env bash
#
# Installs the self-hosted GitHub Actions runner on the DESS server. Run as root, once.
#
# Isolation: the runner executes pull-request code on the machine that hosts prod, so
#   - it runs as its own user, gh-runner, outside the docker group;
#   - it gets its own rootless Docker daemon, which cannot see the dev, test and prod containers;
#   - its only privilege is "sudo -u deploy dess-deploy", the tool that deploys a built commit.
#
# Usage: setup-runner.sh <dockerd-rootless.sh> [runner-version]
# Registration needs a token from a repository admin; see deploy/runner/README.md.
#
set -euo pipefail

ROOTLESS_SCRIPT="${1:?path to dockerd-rootless.sh}"
RUNNER_VERSION="${2:-2.338.2}"
RUNNER_USER=gh-runner
RUNNER_HOME=/home/$RUNNER_USER
log() { echo "[$(date +%T)] $*"; }

log "packages for rootless Docker"
DEBIAN_FRONTEND=noninteractive apt-get install -y -q -o Acquire::http::Timeout=60 \
    rootlesskit uidmap slirp4netns >/dev/null
install -m 755 "$ROOTLESS_SCRIPT" /usr/local/bin/dockerd-rootless.sh

# Ubuntu 24.04 blocks unprivileged user namespaces unless a profile allows them.
if [[ ! -f /etc/apparmor.d/rootlesskit ]] && ! grep -rqs "/usr/bin/rootlesskit" /etc/apparmor.d/
then
    log "AppArmor profile for rootlesskit"
    cat > /etc/apparmor.d/dess-rootlesskit <<'EOF'
abi <abi/4.0>,
include <tunables/global>

profile dess-rootlesskit /usr/bin/rootlesskit flags=(unconfined) {
  userns,
  include if exists <local/dess-rootlesskit>
}
EOF
    apparmor_parser -r /etc/apparmor.d/dess-rootlesskit
fi

log "user $RUNNER_USER"
if ! id "$RUNNER_USER" >/dev/null 2>&1
then
    useradd --create-home --shell /bin/bash "$RUNNER_USER"
    passwd -l "$RUNNER_USER" >/dev/null
fi
grep -q "^$RUNNER_USER:" /etc/subuid || usermod --add-subuids 300000-365535 "$RUNNER_USER"
grep -q "^$RUNNER_USER:" /etc/subgid || usermod --add-subgids 300000-365535 "$RUNNER_USER"
uid="$(id -u "$RUNNER_USER")"

log "rootless Docker daemon as a user service"
loginctl enable-linger "$RUNNER_USER"
install -d -o "$RUNNER_USER" -g "$RUNNER_USER" "$RUNNER_HOME/.config/systemd/user" "$RUNNER_HOME/.config/docker"
cat > "$RUNNER_HOME/.config/systemd/user/docker.service" <<'EOF'
[Unit]
Description=Rootless Docker for the GitHub Actions runner

[Service]
Environment=PATH=/usr/local/bin:/usr/bin:/bin:/usr/sbin:/sbin
# Containers must not reach services that listen on the host loopback (host PostgreSQL, etc.).
Environment=DOCKERD_ROOTLESS_ROOTLESSKIT_DISABLE_HOST_LOOPBACK=true
ExecStart=/usr/local/bin/dockerd-rootless.sh
Restart=always
Delegate=yes
Type=notify
NotifyAccess=all
KillMode=mixed

[Install]
WantedBy=default.target
EOF
printf '{\n  "log-driver": "local",\n  "log-opts": { "max-size": "10m", "max-file": "3" }\n}\n' \
    > "$RUNNER_HOME/.config/docker/daemon.json"
chown -R "$RUNNER_USER:$RUNNER_USER" "$RUNNER_HOME/.config"

for i in $(seq 1 30); do [[ -d /run/user/$uid ]] && break; sleep 1; done
as_runner() { sudo -u "$RUNNER_USER" XDG_RUNTIME_DIR="/run/user/$uid" "$@"; }
as_runner systemctl --user daemon-reload
as_runner systemctl --user enable --now docker.service
sleep 5
as_runner env DOCKER_HOST="unix:///run/user/$uid/docker.sock" docker info --format 'rootless daemon: {{.ServerVersion}} {{.SecurityOptions}}'

log "deploy permission"
cat > /etc/sudoers.d/dess-runner <<EOF
# The CI runner may deploy a built commit, and nothing else.
$RUNNER_USER ALL=(deploy) NOPASSWD: /usr/local/bin/dess-deploy
EOF
chmod 440 /etc/sudoers.d/dess-runner
visudo -cf /etc/sudoers.d/dess-runner

log "runner $RUNNER_VERSION (slow download)"
dir="$RUNNER_HOME/actions-runner"
install -d -o "$RUNNER_USER" -g "$RUNNER_USER" "$dir"
if [[ ! -x "$dir/config.sh" ]]
then
    archive="actions-runner-linux-x64-$RUNNER_VERSION.tar.gz"
    as_runner curl -fL --retry 5 -C - -o "$dir/$archive" \
        "https://github.com/actions/runner/releases/download/v$RUNNER_VERSION/$archive"
    as_runner tar -xzf "$dir/$archive" -C "$dir"
    rm -f "$dir/$archive"
    "$dir/bin/installdependencies.sh" >/dev/null
fi
# The runner reads .env at start: jobs use the rootless daemon, never the system one.
# Testcontainers mounts the socket into its cleanup container, so it needs the real path.
# The server runs in French; the tests compare JDK messages with their English text.
cat > "$dir/.env" <<EOF
DOCKER_HOST=unix:///run/user/$uid/docker.sock
XDG_RUNTIME_DIR=/run/user/$uid
TESTCONTAINERS_DOCKER_SOCKET_OVERRIDE=/run/user/$uid/docker.sock
LANG=C.UTF-8
LC_ALL=C.UTF-8
EOF
chown "$RUNNER_USER:$RUNNER_USER" "$dir/.env"

log "runner ready to register"
