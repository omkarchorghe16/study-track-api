# StudyTrack API

Spring Boot (Java 21) back end for **StudyTrack**, a study tracker: subjects, topics and Q&A items with rich content and
images, progress and flashcards, a shared catalog, AI explanations and import of Word, PDF, Markdown, text and CSV notes.
The front end is [`study-track-ui`](https://github.com/omkarchorghe16/study-track-ui).

## Quick start

| What | Command | URL |
|---|---|---|
| Everything in one click (Mac) | `Start-StudyTrack-Docker.command` or `Start-StudyTrack-Kubernetes.command` | http://localhost:8080 |
| Create the local database (once) | `bash scripts/create-local-db.sh` | |
| Run the API | `mvn spring-boot:run` | http://localhost:8083/swagger-ui.html |
| Test | `mvn test` | |
| Docs check | `bash scripts/check-docs.sh` | |

## Documentation

Start at [`docs/INDEX.md`](docs/INDEX.md).

| File | What is in it |
|---|---|
| [`docs/code-map.md`](docs/code-map.md) | Controllers, endpoints, tables and migrations |
| [`docs/API_ENDPOINTS.md`](docs/API_ENDPOINTS.md) | API reference ([imports and AI](docs/API_ENDPOINTS_IMPORTS_AND_AI.md)) |
| [`docs/configuration.md`](docs/configuration.md) | Environment variables |
| [`docs/running-and-deploying.md`](docs/running-and-deploying.md) | Local, Docker, Kubernetes and tests |
| [`docs/BUILD_PLAN.md`](docs/BUILD_PLAN.md) | Phases and later ideas |

## Status and known gaps

Build plan phases 1 to 6 are done. Phase 7 (accounts and deployment) is deferred, apart from Docker and local Kubernetes.

- There is no login. Every request acts as user `1`, an admin. Do not expose this API publicly.
- No CI workflow and no coverage gate.
- The catalog's starter answers were drafted by AI and should be reviewed.
- PDF imports read text only, not images.
