# StudyTrack API

Spring Boot (Java 21) back end for **StudyTrack**, a study tracker: topics, subtopics and Q&A items with rich content and
images, progress and flashcards, a shared catalog, AI explanations and import of Word, PDF, Markdown, text and CSV notes.
The front end is [`study-track-ui`](https://github.com/omkarchorghe16/study-track-ui).

## Run it

Start PostgreSQL first. From the `study-track-api` folder:

| Where | Start | App | API docs | API health |
|---|---|---|---|---|
| On your Mac | `bash scripts/start-local.sh local` | http://localhost:4201 | http://localhost:8084/swagger-ui.html | http://localhost:8084/actuator/health |
| Docker | `bash scripts/start-local.sh docker` | http://localhost:8088 | http://localhost:8088/swagger-ui.html | http://localhost:8093/actuator/health |
| Kubernetes (`dev`) | `bash scripts/start-local.sh k8s` | http://localhost:8091 | http://localhost:8091/swagger-ui.html | `kubectl get pods -n dev` |

Stop all three with `bash scripts/start-local.sh stop`; see what runs with `bash scripts/start-local.sh status`.

**There is no login.** Open the app and start using it; you act as user 1, who is an admin.

Pages (add to any app address): `/dashboard`, `/catalog`, `/topics`, `/import`, `/search`, `/settings`, `/admin`, `/practice`, `/saved`.

All three use the `study_track` database on your Mac, the only database there is.

| Also | Command |
|---|---|
| Create the local database (once) | `bash scripts/create-local-db.sh` |
| Test | `mvn test` |
| Docs check | `bash scripts/check-docs.sh` |

## Documentation

Start at [`docs/INDEX.md`](docs/INDEX.md).

| File | What is in it |
|---|---|
| [`docs/architecture.md`](docs/architecture.md) | Diagrams, technologies, data, main flows and decisions |
| [`docs/code-map.md`](docs/code-map.md) | Controllers, endpoints, tables and migrations |
| [`docs/API_ENDPOINTS.md`](docs/API_ENDPOINTS.md) | API reference ([imports and AI](docs/API_ENDPOINTS_IMPORTS_AND_AI.md)) |
| [`docs/configuration.md`](docs/configuration.md) | Environment variables |
| [`docs/running-and-deploying.md`](docs/running-and-deploying.md) | Local, Docker, Kubernetes and tests |
| [`docs/BUILD_PLAN.md`](docs/BUILD_PLAN.md) | Phases and later ideas |
| [`docs/ROADMAP.md`](docs/ROADMAP.md) | To-do list and enterprise gaps |

## Status and known gaps

Build plan phases 1 to 6 are done. Phase 7 (accounts and deployment) is deferred, apart from Docker and local Kubernetes.

- There is no login. Every request acts as user `1`, an admin. Do not expose this API publicly.
- CI (`.github/workflows/ci.yml`) runs the docs check, the tests with an 88% line coverage gate, SpotBugs, and a
  dependency and image scan.
- Many catalog answers were written by AI and published without review before 2026-12-24. New AI-written questions wait
  for an admin's approval. Report or correct wrong ones.
- PDF imports read text only, not images.

## Word `.doc` uploads

Old Word files are converted to `.docx` with LibreOffice before they are kept. The Docker image includes it. When the API
runs straight on a machine (`mvn spring-boot:run`), install LibreOffice and put `soffice` on the `PATH`, or set
`APP_DOCUMENTS_OFFICE_COMMAND` to it; without it, a `.doc` upload is refused with a message.
