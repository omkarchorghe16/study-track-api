# StudyTrack API

Spring Boot (Java 21) back end for **StudyTrack**, a study tracker: keep notes as subjects, topics and
Q&A items with rich content and images, mark topics complete, resume where you left off, review with
flashcards, and import Word/PDF notes that an LLM turns into questions and answers for you to approve.

The Angular front end is [`study-track-ui`](https://github.com/omkarchorghe16/study-track-ui) (port 4201).
The full build plan, schema and endpoint list are in [`docs/BUILD_PLAN.md`](docs/BUILD_PLAN.md).

## Status

| Phase | Scope | State |
|---|---|---|
| 1 | Scaffolding: structure, rules, health, Swagger, Docker, Flyway V1 (`users`) | **done** |
| 2 | Subjects, topics, items (CRUD) | **done** |
| 3 | Media and rich content | **done** |
| 4 | Progress tracking, dashboard numbers, flashcards | **done** |
| 5 | LLM import (Anthropic, OpenAI, Groq, Ollama) and CSV import; questions are saved at once, duplicates skipped | **done** |
| 6 | Search, duplicate check, unused image cleanup (UI: shortcuts, toasts, theme) | **done** |
| 7 | Accounts and deployment | deferred |

There is no login yet. Every request acts as user `1` (`app.current-user-id`), which V1 seeds. Do not
expose this API publicly.

## Endpoints

Base URL `http://localhost:8083`. Details in [`docs/API_ENDPOINTS.md`](docs/API_ENDPOINTS.md).

| Method | Path | Purpose |
|---|---|---|
| GET | `/api/v1/status` | Service name, API version and the current user (also proves the database is reachable) |
| GET | `/api/v1/users/me` | The current user and whether they are a catalog admin |
| GET | `/api/v1/catalog/tracks`, `/catalog/tracks/{id}/subjects`, `/catalog/subjects/{id}/topics` | Browse the shared catalog: tracks, their subjects, a subject's topic tree |
| POST | `/api/v1/catalog/subjects/{id}/enroll` | Copy a catalog subject, its topic tree and its starter questions into the user's own subjects |
| GET | `/api/v1/catalog/template.csv` | Sample catalog CSV (`track,subject,topic_path`) |
| POST | `/api/v1/admin/catalog/import` | Admin only: add tracks, subjects, topics and starter questions from a CSV |
| GET, POST, DELETE | `/api/v1/items/{id}/explanation` | The saved AI explanation of a question (GET never calls the AI); POST returns it or, only when none is saved, writes it with the AI once for all users; DELETE (admin) removes it so it is rewritten |
| POST, GET | `/api/v1/admin/catalog/explanations/prefill`, `.../status` | Admin only: one-off background run that writes the AI explanation of every catalog question that has none, paced for a free key, and its progress |
| GET, POST | `/api/v1/subjects` | List (with topic and item counts) or create subjects |
| GET, PUT, DELETE | `/api/v1/subjects/{id}` | Read, replace or delete a subject (delete cascades) |
| GET | `/api/v1/subjects/{id}/topics` | The subject's topic tree with item counts |
| POST | `/api/v1/topics` | Create a topic (top level or under a parent) |
| GET, PUT, DELETE | `/api/v1/topics/{id}` | Read, replace or delete a topic (delete cascades to subtopics and items) |
| PATCH | `/api/v1/topics/{id}/move` | New parent and sort order |
| GET | `/api/v1/topics/{id}/items?includeSubtopics=&status=&difficulty=&tag=&page=&size=` | One page of a topic's items (with `includeSubtopics=true` also all its subtopics') with the user's status |
| POST | `/api/v1/items` | Create an item |
| POST | `/api/v1/items/duplicate-check` | Items of the subject with the same question (nothing is saved) |
| GET | `/api/v1/items/search?q=&subjectId=&page=&size=` | Full-text search (PostgreSQL `tsvector`, word prefixes) with highlighted snippets |
| GET, PUT, DELETE | `/api/v1/items/{id}` | Read (with previous/next ids), replace or delete an item |
| POST | `/api/v1/media` | Upload an image (multipart `file`, PNG/JPEG/GIF/WebP, ≤5 MB) |
| GET, DELETE | `/api/v1/media/{id}` | Serve or delete an image (`/info` for its details) |
| PATCH | `/api/v1/items/{id}/progress` | Status (not started, learning, done), confidence, bookmark |
| POST, DELETE | `/api/v1/topics/{id}/complete` | Mark or unmark a topic complete |
| POST | `/api/v1/reviews` | Log a flashcard result; the server schedules the next review |
| GET | `/api/v1/reviews/due?subjectId=` | Flashcards due today, then new items |
| GET | `/api/v1/sessions/resume?subjectId=`, PUT `/api/v1/sessions` | Read or save where the user left off |
| GET | `/api/v1/stats/overview` | Dashboard numbers: totals, per subject, due today, streak, 30-day activity |
| POST, GET | `/api/v1/imports` | Start an import (multipart `file` .docx/.pdf/.md/.txt/.csv ≤20 MB + `subjectId`; CSV = question, answer, optional topic, read without an LLM, `202`) or list recent ones |
| GET | `/api/v1/imports/{id}` | Import status and progress (poll while running) |
| GET | `/api/v1/imports/{id}/candidates`, PUT `…/candidates/{cid}` | Review and edit what the LLM found |
| POST | `/api/v1/imports/{id}/approve`, `/reject` | Turn candidates into items (creating topics) or drop them |
| GET, PUT | `/api/v1/settings/llm` | Provider, model, base URL for imports (keys stay in the environment) |
| POST | `/api/v1/settings/llm/test` | Check the connection without generating text |
| GET | `/actuator/health` (`/liveness`, `/readiness`) | Health probes |
| GET | `/swagger-ui.html`, `/v3/api-docs` | Swagger UI and OpenAPI JSON |

### Postman

Import `postman/StudyTrack-API.postman_collection.json` and the environment
`postman/StudyTrack-Local.postman_environment.json`.

## Prerequisites / run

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

### Configuration

Local runs (IDE or `mvn spring-boot:run`) also read `KEY=value` lines from a git-ignored `.env` in the
project folder; real environment variables win. Put `ANTHROPIC_API_KEY` there and restart the API.

| Variable | Default | Purpose |
|---|---|---|
| `POSTGRES_URL` | `jdbc:postgresql://localhost:5432/study_track` | JDBC URL |
| `POSTGRES_USER` / `POSTGRES_PASSWORD` | `study_track` / `admin` | Database login (local only) |
| `SERVER_PORT` | `8083` | HTTP port |
| `FRONTEND_ORIGIN` | `http://localhost:4201` | Allowed CORS origin for `/api/**` |
| `APP_CURRENT_USER_ID` | `1` | User every request acts as until login exists |
| `APP_LOG_LEVEL` | `INFO` | Log level for `com.studytrack.api` |
| `APP_TIME_ZONE` | `America/Chicago` | Zone that decides "today" for due flashcards, streaks and the activity chart (blank = the server's zone) |
| `MEDIA_STORAGE_DIR` | `./data/media` (`/app/data/media` in Docker) | Where uploaded images are stored (git-ignored) |
| `MEDIA_MAX_IMAGE_BYTES` | `5242880` | Largest accepted image (5 MB) |
| `MEDIA_CLEANUP_CRON` / `MEDIA_CLEANUP_GRACE` | `0 30 3 * * *` / `P7D` | When unused images are deleted (`-` = never) and how old they must be |
| `IMPORT_MAX_FILE_BYTES` | `20971520` | Largest document an import accepts (20 MB) |
| `CATALOG_SEED_ON_STARTUP` | `true` | Fills an empty catalog from `src/main/resources/catalog/*.csv` at startup (once) |
| `EXPLANATION_PREFILL_PAUSE` | `PT4S` | Wait after each question of the admin's catalog explanation pre-fill (free keys allow few requests per minute) |
| `EXPLANATION_PREFILL_FAILURE_PAUSE` | `PT30S` | Wait after a failed question |
| `EXPLANATION_MAX_CONSECUTIVE_FAILURES` | `5` | The pre-fill stops after this many failures in a row |
| `IMPORT_WORKER_THREADS` | `2` | Imports processed at the same time |
| `LLM_PROVIDER` | `ANTHROPIC` | Default provider until a user saves settings (`ANTHROPIC`, `OPENAI`, `OLLAMA`) |
| `ANTHROPIC_API_KEY` | (none) | Claude API key. **Environment or `.env` only; never commit it.** |
| `ANTHROPIC_MODEL` / `ANTHROPIC_EFFORT` | `claude-opus-5-5` / `medium` | Default Claude model and `output_config.effort` |
| `OPENAI_API_KEY` / `OPENAI_MODEL` | (none) / `gpt-4o-mini` | OpenAI key and default model |
| `GROQ_API_KEY` / `GROQ_MODEL` | (none) / `openai/gpt-oss-120b` | Groq key (free tier at console.groq.com/keys) and default model; the model must support strict JSON Schema output |
| `GROQ_MAX_CHUNK_TOKENS` / `GROQ_MAX_OUTPUT_TOKENS` | `1500` / `4000` | Groq chunk size and output cap, sized for the free tier's ~8,000 tokens per minute; raise them on a paid tier |
| `OLLAMA_BASE_URL` / `OLLAMA_MODEL` | `http://localhost:11434` / `llama3.1` | Local Ollama server and default model |
| `LLM_TIMEOUT` | `PT5M` | Read timeout of one LLM call |
| `LLM_MAX_CHUNK_TOKENS` / `LLM_MAX_CHUNKS_PER_JOB` | `6000` / `200` | Chunk size and the most LLM calls one import may make |

Imports log the provider, model and token counts per job. Document text, prompts, LLM answers and API
keys are never logged.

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

## Engineering conventions

- Package by feature under `com.studytrack.api`; inside each feature `Controller → Service → Repository/Entity`.
- Flyway owns the schema; Hibernate only validates. Every migration is mirrored in `src/test/resources/test-schema.sql`.
- `LoggingAspect` logs every public controller and service call with duration; `ApiExceptionHandler` maps errors to a JSON `ApiError`.
- Shared rules come from [dev-standards](https://github.com/omkarchorghe16/dev-standards) (`.github/dev-standards.lock`); see `CLAUDE.md`.

## Tests

```bash
mvn test
```

Tests run on H2 in PostgreSQL mode with `test-schema.sql`; they need no local database or network.
H2 has no `tsvector`, so search tests cover the `LIKE` fallback; check full-text search against PostgreSQL
(`mvn spring-boot:run`, then `GET /api/v1/items/search?q=…`) when changing `V8` or `ItemSearchRepository`.
LLM calls use `FakeLlmClientFactory` (integration tests) and `MockRestServiceServer` (client tests), so
`mvn test` never calls a provider.
