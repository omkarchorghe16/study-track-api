---
applyTo: "**"
---

# Project rules: study-track-api

Repository-specific rules. The shared rules in the other `.github/instructions/` files (managed by
dev-standards) also apply; where this file is more specific, it wins. Edit this file here.

## Layout and reference classes

- Base package `com.studytrack.api`, **packaged by feature**: `status`, `user`, and from later phases
  `topic`, `subtopic`, `item`, `media`, `progress`, `importer`, `llm`, `stats`, `search`, `catalog`, `explanation`, `ratelimit`, `document`, `note`. Each feature holds its
  `*Controller`, `*Service`, `*Repository`, `*Entity` and `*Dtos` classes. Controllers call only
  services of their own or another feature, never repositories.
- Cross-cutting code: `config` (`AppProperties`, `LoggingAspect`, `WebConfig`,
  `OpenApiConfiguration`, `CacheConfig`, `RequestLoggingFilter`), `exception/ApiExceptionHandler` with
  `exception/Problems` (the one error body) and `ratelimit/RateLimitFilter` (AI calls and imports).
- After changing an endpoint run `mvn test -Dtest=OpenApiSnapshotTest -Dopenapi.update=true`, then
  `python3 scripts/openapi-to-md.py`, and commit `docs/openapi.json` with `docs/api-reference.md`.
- Match `TopicController` / `TopicService` (CRUD) and `SubtopicService` (tree, ownership through the
  topic). Tests: `TopicIntegrationTest`, `SubtopicIntegrationTest`, `ItemIntegrationTest`,
  `MediaIntegrationTest`, `ProgressIntegrationTest`, `ImportIntegrationTest`, `LlmSettingsIntegrationTest`
  (they create data through the endpoints with `support/StudyApiClient`; import tests build files with
  `support/TestDocuments`), `HtmlSanitizerTest`, `ReviewSchedulerTest`, `StatsServiceTest`,
  `SearchIntegrationTest`, `SnippetBuilderTest`, `DocumentParserTest`, `DocumentChunkerTest`, `AnthropicLlmClientTest` (provider clients with
  `MockRestServiceServer`), `LoggingAspectTest`.
- Ownership: `TopicService.findOwnedTopic`, `SubtopicService.findOwnedSubtopic` and
  `ItemService.findOwnedItem` throw `NoSuchElementException` (404) for records of another user. Other features reach a topic or subtopic
  through these methods, never through another feature's repository.
- Feature dependencies point one way: `progress` uses `item`, `subtopic` and `topic`; `stats` uses
  `topic` and `progress`. `topic`, `subtopic` and `item` never import `progress`: they read progress
  numbers with their own read-only queries over `question_progress`/`subtopic_progress`, and `ItemStatus` lives
  in `item`. `importer` uses `llm`, `media`, `item`, `subtopic` and `topic`; `llm` uses none of them.
  `document` uses `catalog` (`CatalogTopicIndexService`), `topic`, `importer` (parsing only), `media` (image types), `content` and `user`; nothing uses it.
  `search` uses `item` and `topic`; nothing uses `search`. `catalog` uses `topic`, `subtopic`, `item`, `importer`, `llm`, `media`, `content` and `user`; none of them import `catalog`
  (`topics.catalog_topic_id` is a plain column of `TopicEntity`). `content` holds the shared CSV splitter (`CsvRecordSplitter`).
  Keep it that way to avoid circular dependencies.
- `progress/ReviewScheduler` holds the spaced-repetition rule (unit-tested in `ReviewSchedulerTest`);
  change the schedule there only. "Today" comes from `config/StudyCalendar` (`app.time-zone`), never
  from `LocalDate.now()`.
- The project does not use Lombok; write constructors and loggers explicitly.

## Naming exceptions

- JPA entities end in `Entity`: `UserEntity`.
- Use verb + noun method names everywhere (`listTopics`, `createSubtopic`), including
  single-resource services.
- DTO records are grouped in one holder class per feature (`StatusDtos.StatusResponse`).
- `LoggingAspect` matches classes by the `Controller` and `Service` name suffix, so keep those
  suffixes. Class and method names appear in log lines; a rename must be mentioned for anyone
  searching logs.

## Catalog

- `catalog_tracks` / `catalog_topics` / `catalog_subtopics` / `catalog_questions` are shared (subtopics and starter questions). Only an admin
  (`users.is_admin`, checked by `CurrentUser.requireAdmin` in `CatalogAdminService`) changes them, through the CSV
  import (`CatalogImportService`: additive, names matched ignoring case, never deletes). `CatalogSeeder` imports
  `src/main/resources/catalog/*.csv` once into an empty catalog; `CatalogIntegrationTest` imports the shipped files
  and fails on any rejected row, or when a `*-questions.csv` names a track, topic or subtopic the subtopic files lack, so run it
  after editing them. Question text is plain; `CatalogAnswerFormatter` turns it into HTML on enroll.
- A user "adds" a catalog topic with `CatalogService.enrollInTopic`, which copies the tree into `topics` and
  `subtopics` and the starter questions into `questions` (source `CATALOG`, through `ItemService.createCatalogQuestions`); the copy never follows later catalog changes.
- Each role has its own topics (`catalog_topics.track_id`), and two roles may have topics of the same name. Do not
  de-duplicate them: every role stays complete. A second copy of a name in one person's topics carries its role's name.

## Explanations

- `explanation` uses `item`, `topic`, `subtopic`, `catalog` (to list the catalog's questions), `llm` and `user`; none of them import it. One explanation is shared by
  all users (`shared_explanations`, keyed by topic name + question text) and is written by the AI only when none is
  saved, one call at a time, and only for a question the user opens: no bulk or background generation, because the
  owner uses a free API key. The one exception is the admin-started, one-off `CatalogExplanationPrefillService` for the
  catalog's questions (paced, resumable, stops on repeated failures); never start it automatically. Do not add other bulk runs. The learner's answer is never sent to the AI.
- It asks the user's configured provider through `LlmSettingsService.createClient` and `LlmClient.extract`, with its own
  prompt and JSON Schema in `ExplanationPrompt` (change how explanations are written there only). The reply is stored as
  JSON text, never HTML; the Angular app renders it as text.
- The LLM call runs outside any transaction. 409 means the user must fix settings (AI off, key missing), 424 means the
  provider failed or gave no usable answer; both carry a message that is safe to show. Never log prompts or answers.

## Lessons

- `lesson` uses `ai`, `catalog`, `item`, `llm`, `subtopic`, `topic` and `user`; none of them import it. The key of a lesson
  comes from `LessonKeys` only: the catalog topic (or the name of a topic of the user's own) and the subtopic names.
- The app's AI writes a lesson only when a learner asks or an admin rewrites it; no bulk run with it. Content for a whole
  role is written outside the app and saved with `scripts/role-content.py` (skill `role-content`), which never calls an AI
  provider. Its topics, subtopics and questions wait for approval (`awaitApproval=true`); lessons need none.

## Users

- Every user-owned table has a `user_id` column from its first migration.
- Until login is added, services take the user from `CurrentUser.getUserId()`, which reads `AppProperties.currentUserId()`
  (`app.current-user-id`, default 1, seeded by V1). Never accept a user id from request bodies or
  query parameters.

## Persistence

- Flyway owns the schema (`src/main/resources/db/migration`); Hibernate only validates it. Add a new
  `V<n>__<description>.sql` for every schema change and never edit an applied one.
- Since V10 every table is in the `study_track` schema (`hibernate.default_schema`); Flyway's history stays in
  `public`. Migrations and native SQL name tables as `study_track.<table>`, and every new table and column gets
  a `COMMENT ON`. Table names say what they hold (`questions`, `question_progress`, `flashcard_reviews`,
  `resume_points`, `import_drafts`); Java class names predate them (`StudyItemEntity` maps `questions`).
- `questions.topic_id` and `questions.user_id` (V12) always equal the subtopic's topic and its owner. Set them
  only through `StudyItemEntity.placeInSubtopic`, never separately.
- Every migration that changes a table must be mirrored in `src/test/resources/test-schema.sql`, or
  the H2 tests will not match production. Flyway is off in tests.
- The `study_track` database is on the same local PostgreSQL server as Folio Pro but is a separate
  database; never reference Folio tables.
- H2 has no `TEXT` type that Hibernate validates as `VARCHAR`; mirror PostgreSQL `TEXT` columns as
  `VARCHAR(1000000)` in `test-schema.sql`.
- Stored HTML references images as `<img src="/api/v1/media/{id}">`, never base64.
- Every HTML field is cleaned by `content/HtmlSanitizer` before it is saved; a new HTML field must go
  through it too. Change the allowed tags there (and in the UI's `RichContentComponent`) together.
- Uploaded files go through the `media.MediaStorage` interface (`LocalMediaStorage` today, under
  `app.media.storage-dir`). Delete files only after the transaction commits. Detect image types from
  their bytes (`ImageType`), never from the name; SVG stays rejected.
- Search (`search/ItemSearchRepository`) is native SQL: PostgreSQL uses the generated
  `study_track.questions.search_vector` column (V8), which Hibernate does not map and H2 cannot create, so H2 tests
  run the `LIKE` fallback. A new searchable field means a new migration that redefines `search_vector`;
  check search on PostgreSQL by hand after such a change.
- `media/MediaFileRepository.findUnusedMedia` decides which images the daily cleanup deletes. A new
  place that stores HTML with images (or keeps a `media_files` id) must be added to its `not exists`
  checks, or its images will be deleted.

- Local and dev (Docker, and Kubernetes namespace `dev`) use one database: `study_track` on the Mac's PostgreSQL.
  Never create another one in Docker or Kubernetes (no database service, StatefulSet or volume).

## Logging

- `LoggingAspect` logs start/completion and duration of public controller and service methods with
  HTTP method and sanitized path; do not add per-method logs.
- `ApiExceptionHandler` logs handled 4xx without payloads and unexpected exceptions with stack traces.
  Unknown paths return 404 (`NoResourceFoundException`), not 500.
- `APP_LOG_LEVEL` sets the `com.studytrack.api` log level; container logs:
  `docker compose logs -f study-track-api`.
- Never log study content, uploaded document text, prompts, LLM answers or LLM API keys. Imports log
  provider, model, chunk counts and token usage per job.

## Integrations

- LLM providers (Gemini, Groq, Anthropic, OpenAI, Ollama) sit behind `llm.LlmClient` (`AnthropicLlmClient`,
  `OpenAiLlmClient`, `GeminiLlmClient`, `GroqLlmClient` (extends the OpenAI client; waits out 429s), `OllamaLlmClient`), called with Spring `RestClient` built by `RestLlmClientFactory`
  (bounded timeouts); no vendor SDKs. Use `spring-boot-provider-integration`. Clients translate HTTP
  failures into `LlmException` with a short, safe message (`LlmErrors`).
- Every AI feature gets its client from `LlmSettingsService.createClient`, which tries `app.llm.fallback-order`
  (every model of `app.llm.gemini`, then Groq, Anthropic, OpenAI; no key means skipped) through `FallbackLlmClient`. Never call
  `LlmClientFactory` from a feature, and record what `LlmClient.answeredBy` returns as the model used.
- A user's provider, model and base URL come from `llm_settings` (`LlmSettingsService`), falling back to
  `app.llm` (`LlmProperties`). API keys exist only in `ANTHROPIC_API_KEY` / `OPENAI_API_KEY` / `GROQ_API_KEY`; never add a
  key column, accept a key in a request or return one.
- Anthropic defaults: model `claude-opus-5-5`, API version header `2026-10-21`, structured output with
  the extraction JSON Schema, `output_config.effort` from `app.llm.anthropic.effort`, and the server-side
  refusal fallback on the models that accept it. Check current model ids and API details before changing
  these.
- The extraction prompt and JSON Schema live in `importer/ExtractionPrompt` only. Imports run in
  `ImportProcessingService` on the `importTaskExecutor` with LLM calls outside transactions; saving the
  drafts as questions (no review step; duplicates become `DUPLICATE`) is in `ImportService.saveImportDrafts`, called
  through `ImportDraftsReadyEvent` when an import ends. CSV files skip the LLM: `CsvQuestionReader` turns rows (question, answer, optional subtopic path) into drafts, saved like every import's.
- Tests use `llm/FakeLlmClientFactory` (a `@Primary` test component, so every test context gets it)
  and never call a real provider.

## Docs, API contract and deployment

- Public API docs: OpenAPI annotations, `docs/API_ENDPOINTS.md`, `docs/API_ENDPOINTS_IMPORTS_AND_AI.md` and
  `postman/StudyTrack-API.postman_collection.json` (environment
  `postman/StudyTrack-Local.postman_environment.json`).
- Docker Compose (`docker compose up --build -d`, reads `.env`) runs only the API, which connects to PostgreSQL on the host
  through `host.docker.internal:5432`. `compose.stack.yaml` runs the API and the UI (built from the sibling
  `../study-track-ui`). `k8s/` (namespace `dev`: media volume, API deployment and service),
  `scripts/deploy-local-k8s.sh` and `scripts/deploy-local-stack.sh` are for Docker Desktop only and refuse any other
  `kubectl` context. Every mode uses the one `study_track` database on the host's PostgreSQL;
  do not add a database to Compose or `k8s/`. The UI image's nginx serves the app and forwards `/api`, so the API is not exposed by its own
  ingress; keep `FRONTEND_ORIGIN` equal to the address people open (Compose and `k8s/deployment.yaml` set it). Keep the API at
  one replica (media volume, in-memory explanation queue). `scripts/start-local.sh` (k8s, docker, stop, status) is the one-click entry
  point behind the `Start-StudyTrack-*.command` files and the IntelliJ run configurations in `.run/`; keep them in step with it. It must
  stay non-destructive (stop keeps data), never overwrite an existing secrets file, and never print or log a key. Never put real values in `application-k8s.env.example`.
- Secrets come from environment variables or the git-ignored `.env` (copy `.env.example`).

## Before finishing

- [ ] `mvn test` passes.
- [ ] Flyway migration mirrored in `test-schema.sql`.
- [ ] `docs/architecture.md` matches a changed feature dependency, technology or main flow.
- [ ] `docs/code-map.md` matches the code; `bash scripts/check-docs.sh` passes.
- [ ] If an endpoint contract changed, `docs/API_ENDPOINTS.md`, the Postman collection and the
      Angular app (`../study-track-ui`, `src/app/core/services/`) are updated.
