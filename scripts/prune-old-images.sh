#!/usr/bin/env bash
# Keeps at most one image older than the current one for an app, counting Docker Compose and Kubernetes together.
# Images that something runs (both modes may be up) are always kept; if only one image is in use, the newest of the
# others stays with it. Everything else of the repository is removed. Used by the deploy scripts.
# Usage: bash scripts/prune-old-images.sh <image-repository> [--dry-run]
set -euo pipefail

if [[ $# -lt 1 || ! $1 =~ ^[a-z0-9][a-z0-9._/-]*$ ]]; then
  printf 'Usage: bash scripts/prune-old-images.sh <image-repository> [--dry-run]\n' >&2
  exit 2
fi
repository="$1"
dry_run="${2:-}"

listing="$(docker images --no-trunc --format '{{.CreatedAt}}|{{.ID}}|{{.Repository}}:{{.Tag}}' "$repository" | sort -r)"
[[ -n "$listing" ]] || exit 0

# What runs now: running containers, this project's stopped ones, and what Kubernetes is told to run.
in_use="$({
  { docker ps --quiet; docker ps --all --quiet --filter label=com.docker.compose.project=study-track; } \
    | while read -r container; do docker inspect --format '{{.Image}}' "$container" 2>/dev/null || true; done
  if command -v kubectl >/dev/null 2>&1; then
    kubectl --context docker-desktop --request-timeout=10s get deployments --namespace dev \
      --output jsonpath='{range .items[*].spec.template.spec.containers[*]}{.image}{"\n"}{end}' 2>/dev/null \
      | while read -r image; do docker image inspect --format '{{.Id}}' "$image" 2>/dev/null || true; done
  fi
} | sort -u)"

ids="$(printf '%s\n' "$listing" | cut -d'|' -f2 | awk '!seen[$0]++')"
kept=0
for id in $ids; do
  if grep -qxF "$id" <<<"$in_use"; then
    kept=$((kept + 1))
  fi
done

for id in $ids; do
  grep -qxF "$id" <<<"$in_use" && continue
  if ((kept < 2)); then
    kept=$((kept + 1))
    continue
  fi
  printf '%s\n' "$listing" | awk -F'|' -v id="$id" '$2 == id { print $3 }' | while read -r reference; do
    [[ "$reference" == *':<none>' ]] && reference="$id"
    if [[ "$dry_run" == "--dry-run" ]]; then
      printf 'Would remove %s\n' "$reference"
    elif docker rmi "$reference" >/dev/null 2>&1; then
      printf 'Removed old image %s\n' "$reference"
    else
      printf 'Could not remove %s (something still holds it)\n' "$reference"
    fi
  done
done

# Compose keeps its container when a rebuilt image holds the same app, so the new ":local" was unused and is gone now.
# The name goes back to the image that runs, which then needs no ":previous" beside it.
image_id() { docker image inspect --format '{{.Id}}' "$1" 2>/dev/null || true; }
if [[ "$dry_run" != "--dry-run" && -z "$(image_id "${repository}:local")" ]]; then
  running="$(docker ps --quiet --filter label=com.docker.compose.project=study-track \
    | while read -r container; do docker inspect --format '{{.Config.Image}} {{.Image}}' "$container" 2>/dev/null || true; done \
    | awk -v name="${repository}:local" '$1 == name { print $2; exit }')"
  if [[ -n "$running" ]] && docker tag "$running" "${repository}:local"; then
    printf 'Named the running image %s again\n' "${repository}:local"
    if [[ "$(image_id "${repository}:previous")" == "$running" ]]; then
      docker rmi "${repository}:previous" >/dev/null
    fi
  fi
fi
