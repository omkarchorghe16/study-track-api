#!/usr/bin/env bash
# Starts, stops or checks the whole app (PostgreSQL, API and UI) on your Mac with one command.
#
#   bash scripts/start-local.sh k8s              build both images and run everything in Docker Desktop's Kubernetes
#   bash scripts/start-local.sh k8s --no-build   start what is already deployed again (fast; no build)
#   bash scripts/start-local.sh docker           build and run everything with Docker Compose (shows in Docker Desktop)
#   bash scripts/start-local.sh stop             stop both (data is kept)
#   bash scripts/start-local.sh status           what is running
#
# First run: it creates the secrets file with a random database password and asks once for a Groq API key (optional).
# Needs Docker Desktop running (and, for k8s, its Kubernetes turned on) and the study-track-ui repository next to this one.
set -euo pipefail

repo_root="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
ui_root="${UI_REPO:-${repo_root}/../study-track-ui}"
image_tag="${IMAGE_TAG:-dev-local}"
ui_port="${UI_PORT:-8080}"
namespace="dev"
k8s_env_file="${repo_root}/application-k8s.env"
compose_env_file="${repo_root}/.env"
compose_file="${repo_root}/compose.stack.yaml"

say() {
  printf '\n== %s\n' "$*"
}

fail() {
  printf '\nERROR: %s\n' "$*" >&2
  exit 1
}

usage() {
  sed -n '2,12p' "${BASH_SOURCE[0]}" | sed 's/^# \{0,1\}//' >&2
}

ensure_docker() {
  command -v docker >/dev/null 2>&1 || fail "Docker is not installed. Install Docker Desktop: https://www.docker.com/products/docker-desktop/"
  docker info >/dev/null 2>&1 || fail "Docker is not running. Open Docker Desktop, wait until it says the engine is running, then run this again."
}

ensure_ui_repo() {
  [[ -f "${ui_root}/Dockerfile" ]] || fail "The UI repository was not found at ${ui_root}. Clone study-track-ui next to this repository (or set UI_REPO) and pull the latest code."
}

random_password() {
  if command -v openssl >/dev/null 2>&1; then
    openssl rand -hex 12
  else
    LC_ALL=C tr -dc 'a-f0-9' </dev/urandom | head -c 24
  fi
}

# The Groq key comes from GROQ_API_KEY in the environment, else a hidden prompt when a person is at the keyboard.
read_groq_key() {
  if [[ -n "${GROQ_API_KEY:-}" ]]; then
    printf '%s' "$GROQ_API_KEY"
  elif [[ -t 0 ]]; then
    local key=""
    read -r -s -p "Groq API key for the AI explanations (free at console.groq.com; press Enter to skip): " key
    printf '\n' >&2
    printf '%s' "$key"
  fi
}

# write_env_file <example> <target>: copies the example with a random database password and the Groq key, if given.
write_env_file() {
  local example="$1" target="$2" groq_key
  groq_key="$(read_groq_key)"
  PASSWORD="$(random_password)" GROQ="$groq_key" awk '
    BEGIN { FS = OFS = "=" }
    $1 == "POSTGRES_PASSWORD" { print $1, ENVIRON["PASSWORD"]; next }
    $1 == "GROQ_API_KEY" && ENVIRON["GROQ"] != "" { print $1, ENVIRON["GROQ"]; next }
    $1 == "LLM_PROVIDER" && ENVIRON["GROQ"] != "" { print $1, "GROQ"; next }
    { print }
  ' "$example" >"$target"
  chmod 600 "$target"
  printf 'Created %s (a random database password%s). Edit it any time to change a value.\n' "$target" \
    "$([[ -n "$groq_key" ]] && printf ' and your Groq key' || true)"
}

ensure_env_file() {
  local example="$1" target="$2"
  if [[ ! -s "$target" ]]; then
    write_env_file "$example" "$target"
  fi
}

wait_for_url() {
  local url="$1" seconds="$2" waited=0
  until curl --silent --fail --max-time 3 --output /dev/null "$url"; do
    waited=$((waited + 3))
    if ((waited >= seconds)); then
      return 1
    fi
    sleep 3
  done
}

open_in_browser() {
  if command -v open >/dev/null 2>&1; then
    open "$1" || true
  fi
}

ensure_kubernetes() {
  command -v kubectl >/dev/null 2>&1 || fail "kubectl was not found. Turn on Kubernetes in Docker Desktop (Settings, Kubernetes, Enable Kubernetes); it installs kubectl."
  kubectl config get-contexts -o name | grep -qx 'docker-desktop' \
    || fail "There is no docker-desktop Kubernetes context. In Docker Desktop open Settings, Kubernetes, tick Enable Kubernetes and wait until it is running."
  kubectl config use-context docker-desktop >/dev/null
  kubectl cluster-info --request-timeout=10s >/dev/null 2>&1 \
    || fail "Kubernetes in Docker Desktop is not answering yet. Wait until it shows as running (green), then run this again."
}

# Forwards the UI to http://localhost:<ui_port> and keeps running; Ctrl+C stops only the forward, not the app.
forward_ui() {
  local url="http://localhost:${ui_port}"
  kubectl port-forward --address 127.0.0.1 --namespace "$namespace" service/study-track-ui "${ui_port}:80" &
  local forward_pid=$!
  trap 'kill "$forward_pid" 2>/dev/null || true' EXIT
  wait_for_url "${url}/healthz" 60 || fail "The UI did not answer on ${url}. Is port ${ui_port} already used? Set UI_PORT to another port."
  say "StudyTrack is running: ${url}"
  printf 'Leave this window open to keep the address working. Press Ctrl+C to close the address; the app keeps running.\n'
  printf 'Stop the app later with: bash scripts/start-local.sh stop\n'
  open_in_browser "$url"
  wait "$forward_pid" || true
}

start_k8s() {
  local build=1
  [[ "${1:-}" == "--no-build" ]] && build=0
  ensure_docker
  ensure_kubernetes
  ensure_env_file "${repo_root}/application-k8s.env.example" "$k8s_env_file"
  if ((build)); then
    ensure_ui_repo
    say "Building and deploying everything to Kubernetes (the first build takes a few minutes)"
    bash "${repo_root}/scripts/deploy-local-stack.sh" "$image_tag"
  else
    say "Starting the deployed app again"
    kubectl get namespace "$namespace" >/dev/null 2>&1 || fail "Nothing is deployed yet. Run it once without --no-build."
    kubectl scale --namespace "$namespace" statefulset/study-track-postgres --replicas=1
    kubectl rollout status --namespace "$namespace" --timeout=300s statefulset/study-track-postgres
    kubectl scale --namespace "$namespace" deployment/study-track-api deployment/study-track-ui --replicas=1
    kubectl rollout status --namespace "$namespace" --timeout=300s deployment/study-track-api
    kubectl rollout status --namespace "$namespace" --timeout=300s deployment/study-track-ui
  fi
  if wait_for_url "http://study-track.localhost/healthz" 6; then
    say "StudyTrack is running: http://study-track.localhost"
    open_in_browser "http://study-track.localhost"
  else
    forward_ui
  fi
}

start_docker() {
  ensure_docker
  ensure_ui_repo
  ensure_env_file "${repo_root}/.env.example" "$compose_env_file"
  say "Building the API"
  bash "${repo_root}/scripts/build-api-jar.sh"
  say "Building and starting PostgreSQL, the API and the UI (the first build takes a few minutes)"
  (cd "$repo_root" && UI_PORT="$ui_port" docker compose -f "$compose_file" up --build -d)
  local url="http://localhost:${ui_port}"
  wait_for_url "${url}/api/v1/status" 240 || fail "The app did not become ready. See: docker compose -f compose.stack.yaml logs study-track-api"
  say "StudyTrack is running: ${url}"
  printf 'It now shows in Docker Desktop (Containers, "study-track"): use its start and stop buttons from there.\n'
  open_in_browser "$url"
}

stop_all() {
  if command -v docker >/dev/null 2>&1 && docker info >/dev/null 2>&1; then
    say "Stopping the Docker Compose app (data is kept)"
    (cd "$repo_root" && docker compose -f "$compose_file" stop 2>/dev/null) || true
  fi
  if command -v kubectl >/dev/null 2>&1 && kubectl config get-contexts -o name | grep -qx 'docker-desktop' \
    && kubectl --context docker-desktop get namespace "$namespace" >/dev/null 2>&1; then
    say "Stopping the Kubernetes app (data is kept)"
    kubectl --context docker-desktop scale --namespace "$namespace" deployment --all --replicas=0
    kubectl --context docker-desktop scale --namespace "$namespace" statefulset --all --replicas=0
  fi
  printf '\nStopped. Start it again with: bash scripts/start-local.sh k8s --no-build   (or docker)\n'
}

show_status() {
  if command -v docker >/dev/null 2>&1 && docker info >/dev/null 2>&1; then
    say "Docker Compose"
    (cd "$repo_root" && docker compose -f "$compose_file" ps 2>/dev/null) || true
  fi
  if command -v kubectl >/dev/null 2>&1 && kubectl --context docker-desktop get namespace "$namespace" >/dev/null 2>&1; then
    say "Kubernetes (namespace ${namespace})"
    kubectl --context docker-desktop get pods --namespace "$namespace"
  fi
}

main() {
  local mode="${1:-k8s}"
  shift || true
  case "$mode" in
    k8s) start_k8s "$@" ;;
    docker) start_docker ;;
    stop) stop_all ;;
    status) show_status ;;
    -h | --help | help) usage ;;
    *)
      usage
      exit 2
      ;;
  esac
}

if [[ "${BASH_SOURCE[0]}" == "$0" ]]; then
  main "$@"
fi
