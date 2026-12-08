#!/usr/bin/env bash
# @brief Give the CI runner a JDK, Maven and the test image without downloading them in a job.
#
# The site link is slow: actions/setup-java downloading a JDK, or Maven downloading the
# dependencies, can exceed the job timeout. This script copies the JDK and Maven out of the
# maven image that the deployments already use, and pulls the Testcontainers image once.
#
# Usage, as root on the server:  bash seed-runner.sh [path-to-a-maven-repository.tar.gz]
set -euo pipefail

RUNNER_USER=gh-runner
RUNNER_HOME=/home/$RUNNER_USER
TOOL=$RUNNER_HOME/actions-runner/_work/_tool
IMAGE=maven:3.9-eclipse-temurin-21
TEST_IMAGE=postgres:17-alpine

if [[ $EUID -ne 0 ]]
then
    echo "run as root" >&2
    exit 1
fi

docker image inspect "$IMAGE" > /dev/null 2>&1 || docker pull "$IMAGE"
java_version="$(docker run --rm --entrypoint sh "$IMAGE" -c 'echo $JAVA_VERSION')"
# setup-java reads the folder names as semantic versions and only takes three numbers:
# jdk-21.0.12.1+1 must become 21.0.12-1, or the version '21' never matches it.
folder="$(echo "$java_version" | sed -E 's/^jdk-//; s/^([0-9]+\.[0-9]+\.[0-9]+)[^+]*\+(.*)$/\1-\2/')"

work="$(mktemp -d)"
trap 'docker rm -f dess-seed > /dev/null 2>&1 || true; rm -rf "$work"' EXIT
docker create --name dess-seed "$IMAGE" > /dev/null
docker cp dess-seed:/opt/java/openjdk "$work/jdk"
docker cp dess-seed:/usr/share/maven "$work/maven"

target="$TOOL/Java_Temurin-Hotspot_jdk/$folder"
rm -rf "$target"
mkdir -p "$target"
mv "$work/jdk" "$target/x64"
touch "$target/x64.complete"
chown -R "$RUNNER_USER:$RUNNER_USER" "$TOOL"

# The workflows call mvn from the PATH.
rm -rf /opt/maven
mv "$work/maven" /opt/maven
ln -sf /opt/maven/bin/mvn /usr/local/bin/mvn

if [[ $# -ge 1 ]]
then
    mkdir -p "$RUNNER_HOME/.m2"
    tar -xzf "$1" -C "$RUNNER_HOME/.m2"
    # These files name the repositories of the other machine. Maven would check every
    # artifact online again; without them it trusts the copies.
    find "$RUNNER_HOME/.m2/repository" \( -name _remote.repositories -o -name '*.lastUpdated' \) -delete
    chown -R "$RUNNER_USER:$RUNNER_USER" "$RUNNER_HOME/.m2"
fi

uid="$(id -u "$RUNNER_USER")"
sudo -u "$RUNNER_USER" XDG_RUNTIME_DIR="/run/user/$uid" \
    DOCKER_HOST="unix:///run/user/$uid/docker.sock" docker pull -q "$TEST_IMAGE"

echo "JDK $java_version in $target; Maven $(/opt/maven/bin/mvn -v 2>/dev/null | head -n 1 || true)"
