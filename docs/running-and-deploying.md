# Running and deploying

## Run it

Start PostgreSQL first, and create the database once with `bash scripts/create-local-db.sh`.

| Where | Start | App | API docs | API health |
|---|---|---|---|---|
| On your Mac | `bash scripts/start-local.sh local` | http://localhost:4201 | http://localhost:8084/swagger-ui.html | http://localhost:8084/actuator/health |
| Docker | `bash scripts/start-local.sh docker` | http://localhost:8088 | http://localhost:8088/swagger-ui.html | http://localhost:8093/actuator/health |
| Kubernetes (`dev`) | `bash scripts/start-local.sh k8s` | http://localhost:8091 | http://localhost:8091/swagger-ui.html | `kubectl get pods -n dev` |

Stop all three with `bash scripts/start-local.sh stop`; see what runs with `bash scripts/start-local.sh status`.

**There is no login.** Open the app and start using it; you act as user 1, who is an admin.

Pages (add to any app address): `/dashboard`, `/catalog`, `/topics`, `/import`, `/search`, `/settings`, `/admin`, `/practice`, `/saved`.

All three use the `study_track` database on your Mac, the only database there is.

## What each mode does

- **local**: builds the API jar, runs it on 8084 and runs `ng serve` on 4201, both in the background (logs and process
  ids in `.run-local/`). Needs Java 21, Maven and Node.js. To run in the foreground instead: `mvn spring-boot:run`
  here and `npm start` in `study-track-ui`.
- **docker**: `compose.stack.yaml` runs the API and the UI. Uploaded images are shared with the local run (`data/media`).
- **k8s**: builds both images and deploys them to namespace `dev` of the `docker-desktop` context (other contexts are
  refused). The UI is a `LoadBalancer` on port 8091, which Docker Desktop publishes on your Mac, so no ingress or
  port-forward is needed. Other devices on your network may be able to reach it, and there is no login. The pods keep
  uploaded images in their own volume: `data/media` is copied in at each start, but images uploaded in Kubernetes are
  not copied back. `k8s --no-build` starts what is already deployed.
- The first Kubernetes start creates `application-k8s.env` (git-ignored) from the example and takes the AI keys from
  `.env`. Edit it to change a value, then start again.
- Each app keeps at most one image older than the current one, counting Docker and Kubernetes together
  (`scripts/prune-old-images.sh`, run by both deploys). When both run, the second image is the other one's build.
- Restarting any API marks imports that are still running in the same database as failed.

## Troubleshooting

| Symptom | Cause and fix |
|---|---|
| `remaining connection slots are reserved` | PostgreSQL (100 connections, shared with other apps) is full. A database tool such as pgAdmin can hold dozens: close it, then start again. |
| Pages load but show errors | The API is not up. Local: `.run-local/api.log`. Docker: `docker compose -f compose.stack.yaml logs study-track-api`. Kubernetes: `kubectl logs -n dev deployment/study-track-api`. |
| A port is taken | `lsof -nP -iTCP:<port> -sTCP:LISTEN` |

## Tests

```bash
mvn test
```

Tests run on H2 in PostgreSQL mode with `test-schema.sql`; they need no local database or network. H2 has no
`tsvector`, so search tests cover the `LIKE` fallback: check full-text search against PostgreSQL when changing `V8` or
`ItemSearchRepository`. LLM calls are faked.

## Dashboard, scans and images

- `docker compose -f observability/compose.yaml up -d`, then open http://localhost:3001. It reads the API on 8084
  and the Docker copy on 8093.
- CI scans dependencies, secrets and the image; `.trivyignore` lists the accepted findings and why.
- Actions → "Publish image" → Run workflow pushes the image to `ghcr.io`. Nothing is deployed from CI.
