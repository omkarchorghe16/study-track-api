#!/usr/bin/env bash
# Builds the API and the UI images and deploys both, with PostgreSQL, to the local Docker Desktop Kubernetes (namespace dev).
# Usage: bash scripts/deploy-local-stack.sh <local-image-tag>
# Needs the UI repository next to this one (../study-track-ui, or set UI_REPO), docker, kubectl and curl.
# (Maven is not needed on the machine: scripts/build-api-jar.sh falls back to a Maven container.)
set -euo pipefail

if [[ $# -ne 1 || ! $1 =~ ^[A-Za-z0-9_][A-Za-z0-9_.-]{0,127}$ ]]; then
  printf 'Usage: bash scripts/deploy-local-stack.sh <local-image-tag>\n' >&2
  exit 2
fi

for command_name in docker kubectl curl; do
  if ! command -v "$command_name" >/dev/null 2>&1; then
    printf '%s is required.\n' "$command_name" >&2
    exit 1
  fi
done

tag="$1"
repo_root="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
ui_root="${UI_REPO:-${repo_root}/../study-track-ui}"

if [[ ! -f "${ui_root}/Dockerfile" ]]; then
  printf 'The UI repository was not found at %s. Clone study-track-ui next to this repository or set UI_REPO.\n' "$ui_root" >&2
  exit 1
fi

current_context="$(kubectl config current-context)"
if [[ "$current_context" != "docker-desktop" ]]; then
  printf 'Refusing deployment: current kubectl context is %s, expected docker-desktop.\n' "$current_context" >&2
  exit 1
fi

printf '== Building the API image (study-track-api:%s)\n' "$tag"
bash "${repo_root}/scripts/build-api-jar.sh"
docker build -t "study-track-api:${tag}" "$repo_root"

printf '== Building the UI image (study-track-ui:%s)\n' "$tag"
docker build -t "study-track-ui:${tag}" "$ui_root"

printf '== Deploying PostgreSQL and the API\n'
bash "${repo_root}/scripts/deploy-local-k8s.sh" "$tag"

printf '== Deploying the UI\n'
bash "${ui_root}/scripts/deploy-local-k8s.sh" "$tag"

printf '\nDone. Open http://study-track.localhost (needs the ingress-nginx controller), or run:\n'
printf '  kubectl port-forward --namespace dev service/study-track-ui 8080:80   # then http://localhost:8080\n'
