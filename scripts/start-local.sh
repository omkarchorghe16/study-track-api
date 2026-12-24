#!/usr/bin/env bash
# Starts, stops or checks StudyTrack on your Mac with one command. Every mode uses the PostgreSQL on your Mac.
#
#   bash scripts/start-local.sh local            API and Angular dev server on your Mac: http://localhost:4201
#   bash scripts/start-local.sh docker           build and run with Docker Compose: http://localhost:8088
#   bash scripts/start-local.sh k8s              build and deploy to Docker Desktop Kubernetes (dev): http://localhost:8091
#   bash scripts/start-local.sh k8s --no-build   start what is already deployed again (fast; no build)
#   add --own-db to docker or k8s for a separate database inside Docker or the cluster, not the one on your Mac
#   bash scripts/start-local.sh stop             stop StudyTrack in all three (data is kept, other apps are not touched)
#   bash scripts/start-local.sh status           what is running
#
# Needs PostgreSQL running with the study_track database (scripts/create-local-db.sh, once), Docker Desktop for
# docker and k8s (with its Kubernetes turned on), and the study-track-ui repository next to this one.
set -euo pipefail

repo_root="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
ui_root="${UI_REPO:-${repo_root}/../study-track-ui}"
image_tag="${IMAGE_TAG:-dev-$(date +%Y%m%d%H%M%S)}"
ui_port="${UI_PORT:-8088}"
namespace="dev"
run_dir="${repo_root}/.run-local"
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
  sed -n '2,15p' "${BASH_SOURCE[0]}" | sed 's/^# \{0,1\}//' >&2
}

ensure_docker() {
  command -v docker >/dev/null 2>&1 || fail "Docker is not installed. Install Docker Desktop: https://www.docker.com/products/docker-desktop/"
  docker info >/dev/null 2>&1 || fail "Docker is not running. Open Docker Desktop, wait until it says the engine is running, then run this again."
}

ensure_ui_repo() {
  [[ -f "${ui_root}/Dockerfile" ]] || fail "The UI repository was not found at ${ui_root}. Clone study-track-ui next to this repository (or set UI_REPO) and pull the latest code."
}

# The value of KEY in .env (empty when there is none), without executing the file.
env_value() {
  [[ -f "$compose_env_file" ]] || return 0
  grep -E "^$1=" "$compose_env_file" | tail -n 1 | cut -d= -f2- || true
}

# Creates the Kubernetes secrets file from the example, taking any AI keys already in .env. Never overwrites it.
ensure_k8s_env_file() {
  [[ -s "$k8s_env_file" ]] && return 0
  (
    umask 077
    GROQ="$(env_value GROQ_API_KEY)" ANTHROPIC="$(env_value ANTHROPIC_API_KEY)" OPENAI="$(env_value OPENAI_API_KEY)" GEMINI="$(env_value GEMINI_API_KEY)" awk '
      BEGIN { FS = OFS = "=" }
      $1 == "GROQ_API_KEY" { print $1, ENVIRON["GROQ"]; next }
      $1 == "ANTHROPIC_API_KEY" { print $1, ENVIRON["ANTHROPIC"]; next }
      $1 == "OPENAI_API_KEY" { print $1, ENVIRON["OPENAI"]; next }
      $1 == "GEMINI_API_KEY" { print $1, ENVIRON["GEMINI"]; next }
      { print }
    ' "${repo_root}/application-k8s.env.example" >"$k8s_env_file"
  )
  printf 'Created %s (git-ignored). Edit it any time to change a value.\n' "$k8s_env_file"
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

exists() {
  kubectl --context docker-desktop get "$1" --namespace "$namespace" >/dev/null 2>&1
}

# Images uploaded in a local or Docker run live in data/media; the pod has its own volume, so copy them in.
copy_media() {
  [[ -d "${repo_root}/data/media" ]] || return 0
  local pod
  pod="$(kubectl get pods --namespace "$namespace" -l app=study-track-api --field-selector=status.phase=Running -o name | head -n 1)"
  [[ -n "$pod" ]] || return 0
  kubectl cp "${repo_root}/data/media/." "${namespace}/${pod#pod/}:/app/data/media" \
    || printf 'Could not copy the uploaded images into the pod; older images may not show there.\n'
}

start_k8s() {
  local build=1 own_db=0 url="http://localhost:8091" option
  for option in "$@"; do
    case "$option" in
      --no-build) build=0 ;;
      --own-db) own_db=1 ;;
      *) fail "Unknown option: ${option}" ;;
    esac
  done
  ensure_docker
  ensure_kubernetes
  ensure_k8s_env_file
  ((own_db)) || ensure_local_postgres
  if ((own_db)); then
    # A copy of the secrets file that points at the in-cluster PostgreSQL; the deploy script reads it.
    export APP_SECRETS_FILE="${repo_root}/application-k8s-owndb.env"
    (umask 077 && sed 's|^POSTGRES_URL=.*|POSTGRES_URL=jdbc:postgresql://study-track-postgres:5432/study_track|' "$k8s_env_file" >"$APP_SECRETS_FILE")
  elif [[ -n "$(env_value LOCAL_DB_PASSWORD)" ]]; then
    # The database on this machine has its own password; the in-cluster one keeps the one in the secrets file.
    export APP_SECRETS_FILE="${repo_root}/application-k8s-hostdb.env"
    (umask 077 && { grep -v '^POSTGRES_PASSWORD=' "$k8s_env_file"; printf 'POSTGRES_PASSWORD=%s\n' "$(env_value LOCAL_DB_PASSWORD)"; } >"$APP_SECRETS_FILE")
  fi
  if ((build)); then
    ensure_ui_repo
    say "Building and deploying to Kubernetes (the first build takes a few minutes)"
    bash "${repo_root}/scripts/deploy-local-stack.sh" "$image_tag"
  else
    say "Starting the deployed app again"
    exists deployment/study-track-api || fail "Nothing is deployed yet. Run it once without --no-build."
    if exists statefulset/study-track-postgres; then
      kubectl scale --namespace "$namespace" statefulset/study-track-postgres --replicas=1
    fi
    kubectl scale --namespace "$namespace" deployment/study-track-api deployment/study-track-ui --replicas=1
    kubectl rollout status --namespace "$namespace" --timeout=300s deployment/study-track-api
    kubectl rollout status --namespace "$namespace" --timeout=300s deployment/study-track-ui
  fi
  wait_for_url "${url}/api/v1/status" 120 || fail "The app did not answer on ${url}. See: kubectl logs -n ${namespace} deployment/study-track-api"
  ((own_db)) || copy_media
  say "StudyTrack is running: ${url}"
  open_in_browser "$url"
}

start_docker() {
  local profile=()
  if [[ "${1:-}" == "--own-db" ]]; then
    export STACK_POSTGRES_URL="jdbc:postgresql://postgres:5432/study_track"
    profile=(--profile bundled-db)
  elif [[ -n "${1:-}" ]]; then
    fail "Unknown option: $1"
  else
    ensure_local_postgres
    STACK_DB_PASSWORD="$(env_value LOCAL_DB_PASSWORD)"
    export STACK_DB_PASSWORD
  fi
  ensure_docker
  ensure_ui_repo
  say "Building the API"
  bash "${repo_root}/scripts/build-api-jar.sh"
  # Keep the images of the last run as ":previous"; anything older is removed after the build.
  local app
  for app in study-track-api study-track-ui; do
    docker tag "${app}:local" "${app}:previous" 2>/dev/null || true
  done
  say "Building and starting the API and the UI (the first build takes a few minutes)"
  (cd "$repo_root" && UI_PORT="$ui_port" docker compose -f "$compose_file" ${profile[@]+"${profile[@]}"} up --build -d)
  docker image prune --force --filter label=com.docker.compose.project=study-track >/dev/null || true
  docker builder prune --all --force --max-used-space 10GB >/dev/null 2>&1 || true
  local url="http://localhost:${ui_port}"
  wait_for_url "${url}/api/v1/status" 240 || fail "The app did not become ready. See: docker compose -f compose.stack.yaml logs study-track-api"
  say "StudyTrack is running: ${url}"
  open_in_browser "$url"
}

port_in_use() {
  lsof -nP -iTCP:"$1" -sTCP:LISTEN >/dev/null 2>&1
}

# Every mode but --own-db needs the PostgreSQL on this Mac. After a crash or restart, Homebrew's PostgreSQL can refuse
# to start because postmaster.pid names a process id that another program has since taken.
ensure_local_postgres() {
  command -v pg_isready >/dev/null 2>&1 || return 0
  pg_isready --quiet --host localhost && return 0
  local data_dir pid waited=0
  data_dir="$(brew --prefix 2>/dev/null)/var/postgresql@16"
  if [[ -f "${data_dir}/postmaster.pid" ]]; then
    pid="$(head -n 1 "${data_dir}/postmaster.pid")"
    if ! ps -p "$pid" -o command= 2>/dev/null | grep -q postgres && ! pgrep -x postgres >/dev/null; then
      say "Moving aside a stale PostgreSQL lock file (process ${pid} is not PostgreSQL)"
      mv "${data_dir}/postmaster.pid" "${data_dir}/postmaster.pid.stale"
    fi
  fi
  brew services start postgresql@16 >/dev/null 2>&1 || true
  until pg_isready --quiet --host localhost; do
    ((waited += 2))
    ((waited < 40)) || fail "PostgreSQL is not running. See $(brew --prefix 2>/dev/null)/var/log/postgresql@16.log"
    sleep 2
  done
}

start_local() {
  ensure_ui_repo
  command -v java >/dev/null 2>&1 || fail "Java 21 is needed for a local run."
  command -v mvn >/dev/null 2>&1 || fail "Maven is needed for a local run."
  command -v npm >/dev/null 2>&1 || fail "Node.js and npm are needed for a local run."
  mkdir -p "$run_dir"
  ensure_local_postgres
  if port_in_use 8084; then
    curl --silent --max-time 3 http://localhost:8084/api/v1/status | grep -q '"study-track-api"' \
      || fail "Port 8084 is used by another program. Stop that program, then run this again."
    say "StudyTrack's API already runs on port 8084; leaving it"
  else
    say "Building and starting the API"
    bash "${repo_root}/scripts/build-api-jar.sh"
    # A copy, so a later build (for Docker or Kubernetes) does not replace the jar this process is reading.
    cp "${repo_root}"/target/study-track-api-*.jar "${run_dir}/api.jar"
    (cd "$repo_root" && exec nohup java -jar "${run_dir}/api.jar" >"${run_dir}/api.log" 2>&1 </dev/null) &
    echo $! >"${run_dir}/api.pid"
  fi
  wait_for_url "http://localhost:8084/actuator/health" 120 || fail "The API did not start. See ${run_dir}/api.log"
  if port_in_use 4201; then
    say "Port 4201 is already in use; leaving what runs there"
  else
    say "Starting the Angular dev server"
    [[ -x "${ui_root}/node_modules/.bin/ng" ]] || (cd "$ui_root" && npm ci --no-audit --no-fund)
    (cd "$ui_root" && exec nohup node_modules/.bin/ng serve --port 4201 --proxy-config proxy.conf.json >"${run_dir}/ui.log" 2>&1 </dev/null) &
    echo $! >"${run_dir}/ui.pid"
  fi
  wait_for_url "http://localhost:4201" 120 || fail "The UI did not start. See ${run_dir}/ui.log"
  say "StudyTrack is running: http://localhost:4201 (logs in ${run_dir})"
  open_in_browser "http://localhost:4201"
}

# stop_local <name> <text expected in the command line>: stops only a process this script started.
stop_local() {
  local pid_file="${run_dir}/$1.pid" pid
  [[ -f "$pid_file" ]] || return 0
  pid="$(cat "$pid_file")"
  if ps -p "$pid" -o command= 2>/dev/null | grep -qF "$2"; then
    kill "$pid"
    printf 'Stopped the local %s (process %s).\n' "$1" "$pid"
  fi
  rm -f "$pid_file"
}

stop_all() {
  stop_local api "${run_dir}/api.jar"
  stop_local ui "ng serve"
  if command -v docker >/dev/null 2>&1 && docker info >/dev/null 2>&1; then
    say "Stopping the Docker Compose app (data is kept)"
    (cd "$repo_root" && docker compose -f "$compose_file" --profile bundled-db stop) || true
  fi
  if command -v kubectl >/dev/null 2>&1; then
    say "Stopping StudyTrack in Kubernetes (data is kept)"
    # Only StudyTrack's own workloads: the namespace is shared with other applications.
    local workload
    for workload in deployment/study-track-ui deployment/study-track-api statefulset/study-track-postgres; do
      if exists "$workload"; then
        kubectl --context docker-desktop scale --namespace "$namespace" "$workload" --replicas=0
      fi
    done
  fi
  printf '\nStopped.\n'
}

show_status() {
  say "Ports"
  local port
  for port in 4201 8084 8088 8091; do
    if port_in_use "$port"; then echo "  $port listening"; else echo "  $port free"; fi
  done
  if command -v docker >/dev/null 2>&1 && docker info >/dev/null 2>&1; then
    say "Docker Compose"
    (cd "$repo_root" && docker compose -f "$compose_file" --profile bundled-db ps) || true
  fi
  if command -v kubectl >/dev/null 2>&1; then
    say "Kubernetes (namespace ${namespace})"
    kubectl --context docker-desktop get pods --namespace "$namespace" 2>/dev/null | grep -E 'NAME|study-track' || true
  fi
}

main() {
  local mode="${1:-k8s}"
  shift || true
  case "$mode" in
    local) start_local ;;
    k8s) start_k8s "$@" ;;
    docker) start_docker "$@" ;;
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
