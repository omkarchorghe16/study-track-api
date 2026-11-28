#!/usr/bin/env bash
# Builds the API jar (target/study-track-api-*.jar) that the API Docker image copies.
# Uses Maven on this machine when there is one; otherwise a Maven container, so Java and Maven need not be installed
# (the first run downloads the dependencies into a Docker volume and takes a few minutes).
set -euo pipefail

repo_root="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"

if command -v mvn >/dev/null 2>&1; then
  (cd "$repo_root" && mvn -q -DskipTests package)
elif command -v docker >/dev/null 2>&1; then
  docker run --rm \
    --volume "${repo_root}:/app" \
    --volume study-track-m2:/root/.m2 \
    --workdir /app \
    maven:3.9-eclipse-temurin-21 \
    mvn -q -DskipTests package
else
  printf 'Neither mvn nor docker was found. Install Docker Desktop (https://www.docker.com/products/docker-desktop/).\n' >&2
  exit 1
fi

if ! compgen -G "${repo_root}/target/study-track-api-*.jar" >/dev/null; then
  printf 'The build finished but target/study-track-api-*.jar is missing.\n' >&2
  exit 1
fi
printf 'API jar is ready.\n'
