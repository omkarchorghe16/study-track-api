# Running and deploying

## Prerequisites and local run

- Java 21, Maven 3.9+
- PostgreSQL on `localhost:5432` (the same server Folio Pro uses; StudyTrack has its own `study_track` database)

```bash
bash scripts/create-local-db.sh      # once: creates role study_track (password admin) and database study_track
mvn spring-boot:run                  # Flyway applies the migrations on start
open http://localhost:8083/swagger-ui.html
```

`scripts/create-local-db.sh` connects as `postgres`, or as your OS user when there is no `postgres`
role (Homebrew PostgreSQL); set `PG_ADMIN_USER`, `POSTGRES_DB`,
`POSTGRES_USER` or `POSTGRES_PASSWORD` to change that.

## Docker and Kubernetes (Mac)

One UI and one API, on your Mac in Docker or in the local Docker Desktop Kubernetes (the `dev` namespace). In every setup the
UI container serves the app and forwards `/api` (and the API docs) to the API, so people use **one address** and there is no
CORS to configure. The UI repository (`study-track-ui`) must sit next to this one.

### One-click start

Pick one; each starts PostgreSQL, the API and the UI and opens the app in your browser.

| How | Kubernetes (Docker Desktop) | Docker Compose |
|---|---|---|
| **Finder**: double-click a file in this folder | `Start-StudyTrack-Kubernetes.command` | `Start-StudyTrack-Docker.command` |
| **IntelliJ**: pick a run configuration in the toolbar and press Run (needs the bundled Shell Script plugin) | `StudyTrack: start in Kubernetes` | `StudyTrack: start in Docker` |
| **Terminal** | `bash scripts/start-local.sh k8s` | `bash scripts/start-local.sh docker` |

Stop it (your data is kept) with `Stop-StudyTrack.command`, the `StudyTrack: stop` run configuration, or
`bash scripts/start-local.sh stop`. `bash scripts/start-local.sh status` shows what is running.

Before the first start: install and open **Docker Desktop**; for the Kubernetes start also turn on Kubernetes (Docker Desktop,
Settings, Kubernetes, Enable Kubernetes, and wait until it is running). Java and Maven are not needed: the API is built in a
Maven container when there is no `mvn`. If macOS refuses a `.command` file, right-click it, choose Open, then Open.

What the first run does: it creates the secrets file (`application-k8s.env` or `.env`, git-ignored, with a random database
password), asks once for your **Groq API key** (optional, free at https://console.groq.com; press Enter to skip, or put
`GROQ_API_KEY` in the environment), builds both images (a few minutes the first time), deploys, waits until everything is
healthy and opens the app. The Kubernetes start shows the app at `http://localhost:8080` through a port-forward: leave that
window open (closing it closes only the address, the app keeps running). If you installed the ingress-nginx controller
(see below) it uses `http://study-track.localhost` instead and needs no open window.

Starting again later without building: `bash scripts/start-local.sh k8s --no-build` (or the `... (no build)` run configuration).

**Docker Desktop's own buttons.** The Docker start creates a Compose project named `study-track`. In Docker Desktop, open
Containers: `study-track` appears as one group with a start and a stop button, so after the first start you can stop and start
it from there (the data stays in volumes). Docker Desktop has no buttons for Kubernetes workloads; for those use the launchers
above. Do not run both at once: they both use port 8080 for the UI.

### Docker Compose (by hand)

| File | Runs | Open |
|---|---|---|
| `compose.stack.yaml` | PostgreSQL, the API **and the UI**, everything in Docker | http://localhost:8080 (API docs: `/swagger-ui.html`) |
| `compose.yaml` | only the API, against a PostgreSQL on your Mac (`host.docker.internal`) | http://localhost:8083 |

```bash
cp .env.example .env                 # set POSTGRES_PASSWORD to a local-only value (and GROQ_API_KEY if you use Groq)
mvn -DskipTests package              # the API image copies this jar
docker compose -f compose.stack.yaml up --build -d
docker compose -f compose.stack.yaml logs -f study-track-api
docker compose -f compose.stack.yaml down        # add -v to also delete the database and uploaded images
```

`UI_PORT` (default 8080) and `UI_CONTEXT` (default `../study-track-ui`) are read from `.env`.

### Kubernetes (Docker Desktop, namespace `dev`, by hand)

What gets deployed: PostgreSQL (a StatefulSet with a 2 Gi volume), the API (one replica, a 1 Gi volume for uploaded
images) and, from the UI repository, the UI and an ingress for `http://study-track.localhost`.

One-time setup:

1. Docker Desktop, Settings, Kubernetes: turn it on, and select the `docker-desktop` context
   (`kubectl config use-context docker-desktop`).
2. Install the ingress controller (Docker Desktop has none): follow the current install steps for Docker Desktop at
   https://kubernetes.github.io/ingress-nginx/deploy/ . Skip this if you use the port-forward below.
3. `cp application-k8s.env.example application-k8s.env` (git-ignored) and set `POSTGRES_PASSWORD`; add `GROQ_API_KEY`
   if you use Groq. It becomes the `study-track-secrets` Secret.

Deploy, and redeploy after a change (one tag per build):

```bash
bash scripts/deploy-local-stack.sh dev-1
```

It builds both images (`mvn package`, then `docker build` here and in `../study-track-ui`), applies PostgreSQL, the API and the
UI, waits for each rollout and smoke-tests them. It refuses any `kubectl` context other than `docker-desktop`.
`bash scripts/deploy-local-k8s.sh <tag>` deploys only the API and PostgreSQL from an image you built yourself.

Open http://study-track.localhost (with the ingress controller), or without it:

```bash
kubectl port-forward --namespace dev service/study-track-ui 8080:80      # http://localhost:8080
kubectl get pods --namespace dev                                         # status
kubectl logs --namespace dev deployment/study-track-api --follow         # API logs
kubectl delete namespace dev                                             # removes everything, data included
```

Notes: the database is the one inside the cluster, not the PostgreSQL on your Mac. Its data and the uploaded images live in
volumes and survive pod restarts and redeploys; deleting the namespace deletes them. The API runs one replica on purpose
(uploaded images are on a volume only one pod can use, and the AI explanation queue is in memory).

## Tests

```bash
mvn test
```

Tests run on H2 in PostgreSQL mode with `test-schema.sql`; they need no local database or network.
H2 has no `tsvector`, so search tests cover the `LIKE` fallback; check full-text search against PostgreSQL
(`mvn spring-boot:run`, then `GET /api/v1/items/search?q=…`) when changing `V8` or `ItemSearchRepository`.
LLM calls use `FakeLlmClientFactory` (integration tests) and `MockRestServiceServer` (client tests), so
`mvn test` never calls a provider.
