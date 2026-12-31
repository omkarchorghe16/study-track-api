# StudyTrack API — Endpoint Reference

Base URL (local): `http://localhost:8084` · All paths are prefixed with `/api/v1`.
OpenAPI JSON: `/v3/api-docs` · Swagger UI: `/swagger-ui.html` · Health: `/actuator/health`.

This document describes, for every endpoint, its request/response contract, error cases and which
database tables it reads or writes. Endpoints from later phases are listed in `docs/BUILD_PLAN.md`
section 4 and move here as they are built.

Imports, LLM settings, the catalog and explanations (sections 11–15) are in
[`API_ENDPOINTS_IMPORTS_AND_AI.md`](API_ENDPOINTS_IMPORTS_AND_AI.md).

Only an admin may edit, move or delete topics, subtopics and questions (`403` otherwise); a note stays its owner's to change.

## All endpoints

| Method | Path | Purpose |
|---|---|---|
| GET | `/api/v1/status` | Service name, API version and the current user (also proves the database is reachable) |
| GET | `/api/v1/users/me` | The current user and whether they are a catalog admin |
| GET | `/api/v1/catalog/roles` | Every role, approved or not: `[{id, name, topicCount, ready}]`; only a `ready` one shows topics. Any role can be picked as a preferred one |
| GET | `/api/v1/sessions/recent` | The last place in each topic, newest first, at most 25 (same shape as the resume point) |
| GET | `/api/v1/catalog/tracks`, `/catalog/tracks/{id}/topics`, `/catalog/topics/{id}/subtopics` | Browse the shared catalog: tracks, their topics, a topic's subtopic tree |
| POST | `/api/v1/catalog/topics/{id}/enroll` | Copy a catalog topic, its subtopic tree and its starter questions into the user's own topics |
| GET | `/api/v1/catalog/template.csv` | Sample catalog CSV (`track,topic,subtopic_path`) |
| GET, POST | `/api/v1/notes` | My notes (`kind` `NOTE`) and to-do lists (`TODO`); add one. `body` is plain text, `done` means the whole of it is completed |
| PUT, DELETE | `/api/v1/notes/{id}` | Change (kind, title, body, done) or delete a note |
| GET, POST | `/api/v1/documents` | My files with their topics; upload one (.docx, .pdf, .md, .txt, or .doc, which is converted to .docx by LibreOffice) |
| GET, DELETE | `/api/v1/documents/{id}` | Read or delete a file |
| GET | `/api/v1/documents/{id}/file` | The original file |
| POST | `/api/v1/stats/study-time` | Add `seconds` (1 to 300) of study to today |
| POST | `/api/v1/documents/rearrange` | File each of my documents under one role and topic |
| GET | `/api/v1/admin/catalog/questions?search=&page=&size=` | Admin only: questions matching every word in any order, over role, topic, subtopic and question |
| GET | `/api/v1/admin/catalog/subtopics` | Admin only: every subtopic with role, topic, path and question count |
| POST | `/api/v1/admin/catalog/import` | Admin only: add tracks, topics, subtopics and starter questions from a CSV, approved at once |
| POST | `/api/v1/admin/catalog/documents/preview?part=0` | Admin only: show a Word or PDF file's questions by suggested topic (AI, saves nothing) |
| POST | `/api/v1/admin/catalog/documents/preview/check` | Admin only: was this file read before (no AI) |
| POST | `/api/v1/admin/catalog/documents/previewed` | Admin only: record a file that was read and get its repeated questions; adds no question. Repeats are looked for in the document's wording and in `clearer`, the AI's. `?keep=false` stores nothing |
| POST | `/api/v1/admin/catalog/documents/questions` | Admin only: save questions read from a document, to await approval, leaving out catalog duplicates |
| GET, POST, DELETE | `/api/v1/items/{id}/explanation` | The saved AI explanation of a question (GET never calls the AI); POST returns it or, only when none is saved, writes it with the AI once for all users; DELETE (admin) removes it so it is rewritten |
| GET, POST | `/api/v1/topics/{id}/lesson?subtopicId=` | The AI explanation of a subtopic, or without `subtopicId` of the topic and whether it is being written (GET never calls the AI); POST starts writing it in the background when none is saved, and with `rewrite=true` (admin) again |
| GET, PUT | `/api/v1/admin/catalog/topics/{id}/lessons?subtopicId=` | Admin only: which lessons of a catalog topic are saved, and saving one written outside the app (`{content, provider, model}`); never calls the AI |
| GET, PUT | `/api/v1/admin/ai/prompts`, `.../{key}` | Admin only: the prompts kept in the database, and changing one (`{content}`, 20 to 8000 characters) |
| POST, GET | `/api/v1/admin/catalog/explanations/prefill`, `.../status` | Admin only: one-off background run that writes the AI explanation of every catalog question that has none, paced for a free key, and its progress |
| GET, PATCH | `/api/v1/admin/catalog/visibility`, `.../tracks/{id}`, `.../topics/{id}` | Admin only: show or hide catalog tracks and topics |
| PUT, DELETE | `/api/v1/admin/catalog/topics/{id}` | Admin only: rename (`{name}`, your copy too) or delete a catalog topic (`409` name taken); copies people have are kept |
| POST | `/api/v1/admin/catalog/topics/{id}/subtopics` | Admin only: `{name}`; adds a subtopic, visible at once (`409` name taken) |
| POST | `/api/v1/admin/catalog/tracks/approve`, `.../topics/approve` | Admin only: `{ids}`; approves (shows) several roles or topics at once. A role can be approved before it has topics |
| GET | `/api/v1/admin/catalog/roles` | Admin only: listed roles the catalog does not have yet, with their department |
| POST | `/api/v1/admin/catalog/roles/suggestions` | `{question}`: roles the AI proposes, with departments, without those in the catalog; nothing is saved (`409` AI off, `424` AI failed) |
| POST | `/api/v1/admin/catalog/roles` | `{roles:[{name, department?}]}`: saves the roles, hidden and without topics; roles that exist are skipped. No AI is asked |
| GET | `/api/v1/admin/catalog/writing` | Admin only: per role, its topics and lowest-level subtopics with their question counts (waiting ones included), what is being written now and why the last job stopped |
| POST | `/api/v1/admin/catalog/writing` | `{trackId, topicId?, topicsOnly?}` (`topicsOnly` stops after the topics; AI-written topics and subtopics wait for approval): writes in the background what the role or topic is missing (topics first, then questions for subtopics with none); up to three jobs at once (`202`) |
| DELETE | `/api/v1/admin/catalog/writing/{trackId}` | Stops the role's jobs (`?topicId=` only that topic's) after the call each is waiting for; what is written is kept |
| GET | `/api/v1/items/saved?page=0&size=20` | Bookmarked questions and those with notes: `{items: [{id, title, difficulty, bookmarked, notesHtml, topicId, topicName, subtopicId, subtopicName}], page, size, totalItems, totalPages}` |
| GET, POST | `/api/v1/discussions` | Chat with the AI. `?itemId=` or `?subtopicId=`; POST `{itemId or subtopicId, message}` returns `{messages, remainingToday}`; `429` past the daily limit |
| POST | `/api/v1/discussions/messages/{messageId}/notes` | Add an AI reply to the question's notes (`204`) |
| GET, POST | `/api/v1/practice` | Latest tests; start one with `{topicId, subtopicIds, difficulty, count, minutes}` (`201`, `400` when nothing matches) |
| GET | `/api/v1/practice/{id}` | `{id, topicName, secondsLeft, finishedAt, scorePercent, questions: [{itemId, title, difficulty, subtopicName, result}]}` |
| PUT | `/api/v1/practice/{id}/answers/{itemId}` | `{result: CORRECT, PARTLY or WRONG}`; `409` when the test is over |
| POST | `/api/v1/practice/{id}/finish` | Finish the test |
| GET | `/api/v1/stats/weak-areas` | Up to five weakest subtopics: `[{topicId, topicName, subtopicId, subtopicName, weakness, signalCount}]` |
| GET, PUT, DELETE | `/api/v1/study-goal` | `{targetDate}`; returns `{targetDate, daysLeft, questionsLeft, questionsPerDay}`, `204` when none, `400` for a past date |
| GET | `/api/v1/items/notes?page&size` | Items with notes, by topic and subtopic (same shape as `/items/saved`) |
| GET | `/api/v1/stats/activity?days=84` | Flashcard reviews per day: `[{date, reviewCount}]`, `400` outside 1 to 366 |
| GET | `/api/v1/admin/catalog/topics/{id}/coverage` | Published and draft questions per lowest-level subtopic (admin) |
| POST | `/api/v1/admin/catalog/subtopics/{id}/drafts` | Write 10 to 20 questions with AI, with code in the role's language (`?count=` 1 to 20 limits it), to await approval, leaving out any the topic has already (`409` AI off or no key, `424` AI failed) |
| POST | `/api/v1/admin/catalog/tracks/{id}/topics` | `{name, description?}`: a topic of the role, visible at once (`409` when it exists) |
| POST | `/api/v1/topics/{id}/remove`, `/restore` | Anyone: take their own topic out of their list and back; progress is kept |
| POST | `/api/v1/items/{itemId}/answers` | `{correct}` or `{chosenOption}`; keeps the answer and marks the question done or learning |
| GET | `/api/v1/topics/{topicId}/items/next?subtopicId=&multipleChoice=` | The next question not answered or done, with its position. Item lists come easy first, then medium and hard, and take `multipleChoice` too |
| GET | `/api/v1/topics/{topicId}/items/subtopic-ids?search=&status=&difficulty=&multipleChoice=` | Subtopics holding a question the search finds. Every word must be in the question or its subtopics' names, in any order |
| GET | `/api/v1/admin/catalog/subtopics/pending` | Every subtopic waiting for approval, with its role, topic and question count |
| POST | `/api/v1/admin/catalog/subtopics/approve` | `{ids}`; approves them and releases their questions |
| POST | `/api/v1/admin/catalog/questions/preview` | Same body as the import; says per entry `NEW`, `DUPLICATE` or `INVALID`, saves nothing |
| POST | `/api/v1/admin/catalog/questions/import?awaitApproval=` | Up to 500 questions written outside the app, published at once; with `awaitApproval=true` they wait for approval, and a topic or top-level subtopic the role lacks is added, waiting too |
| POST | `/api/v1/admin/catalog/topics/{id}/questions/extract?part=0` | Multipart `file` (.pdf, .docx, .md, .txt, .csv): questions the AI reads in that part, and the number of parts |
| POST | `/api/v1/admin/catalog/topics/{id}/subtopics/missing` | Add up to 5 subtopics the AI finds missing, hidden until approved (`PATCH .../subtopics/{id}` `{visible: true}`); returns their names |
| GET | `/api/v1/admin/catalog/topics/{id}/drafts` | Questions of the topic waiting for approval |
| PUT, DELETE | `/api/v1/admin/catalog/drafts/{id}` | Edit or discard a draft; the body is that of the next row |
| GET, PUT | `/api/v1/admin/catalog/questions/{id}` | Admin only: one question, and correcting it: `{difficulty, question, answer, explanation?, codeExample?, options?, correctOption?}`. `options` (2 to 6, multiple choice only) come with `correctOption` (from 0) and replace the old ones; left out, they stay (`400` otherwise). Copies in people's topics are not changed |
| GET | `/api/v1/admin/catalog/drafts/pending` | Admin only: every question waiting for approval, grouped by subtopic |
| POST | `/api/v1/admin/catalog/drafts/approve` | `{ids}`; publishes and adds them to your own copy of the topic |
| GET, POST | `/api/v1/topics` | List (with subtopic and item counts) or create topics |
| GET, PUT, DELETE | `/api/v1/topics/{id}` | Read, replace or delete a topic (delete cascades) |
| GET | `/api/v1/topics/{id}/subtopics` | The topic's subtopic tree with item counts |
| POST | `/api/v1/subtopics` | Create a subtopic (top level or under a parent) |
| GET, PUT, DELETE | `/api/v1/subtopics/{id}` | Read, replace or delete a subtopic (delete cascades to subtopics and items) |
| PATCH | `/api/v1/subtopics/{id}/move` | New parent and sort order |
| GET | `/api/v1/subtopics/{id}/items?includeSubtopics=&status=&difficulty=&tag=&search=&page=&size=` | One page of a subtopic's items (with `includeSubtopics=true` also all its subtopics') with the user's status |
| POST | `/api/v1/items` | Create an item |
| POST | `/api/v1/items/duplicate-check` | Items of the topic with the same question (nothing is saved) |
| GET | `/api/v1/items/search?q=&topicId=&page=&size=` | Full-text search (PostgreSQL `tsvector`, word prefixes) with highlighted snippets |
| GET, PUT, DELETE | `/api/v1/items/{id}` | Read (with previous/next ids), replace or delete an item |
| POST | `/api/v1/media` | Upload an image (multipart `file`, PNG/JPEG/GIF/WebP, ≤5 MB) |
| GET, DELETE | `/api/v1/media/{id}` | Serve or delete an image (`/info` for its details) |
| PATCH | `/api/v1/items/{id}/progress` | Status (not started, learning, done), confidence, bookmark |
| POST | `/api/v1/reviews` | Log a flashcard result; the server schedules the next review |
| GET | `/api/v1/reviews/due?topicId=` | Flashcards due today, then new items |
| GET | `/api/v1/sessions/resume?topicId=`, PUT `/api/v1/sessions` | Read or save where the user left off |
| GET | `/api/v1/stats/overview` | Dashboard numbers: totals, per topic, due today, streak, 30-day activity |
| POST, GET | `/api/v1/imports` | Start an import (multipart `file` .docx/.pdf/.md/.txt/.csv ≤20 MB + `topicId`; CSV = question, answer, optional subtopic, read without an LLM, `202`) or list recent ones |
| GET | `/api/v1/imports/{id}` | Import status and progress (poll while running) |
| GET | `/api/v1/imports/{id}/candidates`, PUT `…/candidates/{cid}` | Review and edit what the LLM found |
| POST | `/api/v1/imports/{id}/approve`, `/reject` | Turn candidates into items (creating subtopics) or drop them |
| GET, PUT | `/api/v1/settings/llm` | Provider, model, base URL for imports (keys stay in the environment) |
| GET | `/api/v1/catalog/preferred-roles` | Ids of the roles I am preparing for |
| PUT, DELETE | `/api/v1/catalog/preferred-roles/{trackId}` | Pick or drop a role; topics of picked roles are listed first |
| PUT | `/api/v1/settings/llm/providers` | Admin only: switch AI providers on or off for the whole app |
| GET | `/api/v1/settings/llm/usage` | Admin only: today's requests, failures and tokens per AI provider, and its daily limit where the provider tells it |
| POST | `/api/v1/settings/llm/test` | Check the connection without generating text |
| GET | `/actuator/health` (`/liveness`, `/readiness`) | Health probes |
| GET | `/swagger-ui.html`, `/v3/api-docs` | Swagger UI and OpenAPI JSON |

### Postman

Import `postman/StudyTrack-API.postman_collection.json` and the environment
`postman/StudyTrack-Local.postman_environment.json`.

---

## 1. Database overview

Schema is managed by Flyway (`src/main/resources/db/migration`, V1–V23). Since V10 every table lives in the
PostgreSQL schema **`study_track`** (Flyway's `flyway_schema_history` stays in `public`), and every table and
column has a `COMMENT` (see `\d+ study_track.questions` in psql or the IDE's database view). Hibernate runs
with `ddl-auto: validate` and `hibernate.default_schema: study_track`; native SQL writes `study_track.<table>`.
Java class names are older than the V10 table names; the Entity column maps them.

| Table (`study_track.`) | Purpose | Key columns | Entity |
|---|---|---|---|
| `users` | People who own StudyTrack data | `id` identity, `display_name` ≤100, `email` ≤255 UNIQUE, `created_at`, `is_admin` (V14; may change the catalog). V1 seeds user `1` (`Default user`, an admin), the user every request acts as until login exists | `UserEntity` |
| `topics` | A user's courses or prep tracks | `id`, `user_id` → `users`, `catalog_topic_id` → `catalog_topics` ON DELETE SET NULL (V14; the catalog topic it was copied from, or null), `name` ≤120 UNIQUE per user, `description` ≤1000, `icon` ≤16, `sort_order`, `archived`, `created_at`, `updated_at` | `TopicEntity` |
| `subtopics` | Subtopic tree inside a topic | `id`, `topic_id` → `topics` ON DELETE CASCADE, `parent_id` → `subtopics` ON DELETE CASCADE (null = top level, never itself), `name` ≤200, `description_html`, `sort_order`, timestamps | `SubtopicEntity` |
| `questions` | Questions with answers, and notes, examples, diagrams | `id`, `subtopic_id` → `subtopics` ON DELETE CASCADE, `topic_id` → `topics` ON DELETE CASCADE and `user_id` → `users` (V12; always the subtopic's topic and its owner, set on create and move), `question_type` (`QUESTION`/`NOTE`/`EXAMPLE`/`DIAGRAM`), `title` ≤300, `question_html`, `answer_html`, `notes_html`, `answer_plain_text` (answer without tags), `difficulty` (`EASY`/`MEDIUM`/`HARD`, default `MEDIUM`), `source` (`MANUAL`/`IMPORT`/`CATALOG`), `import_job_id` → `import_jobs` ON DELETE SET NULL, `content_hash` (SHA-256 of the normalised question text, or title), `sort_order`, `search_vector` (PostgreSQL only, generated), timestamps | `StudyItemEntity` |
| `tags` | A user's tags | `id`, `user_id` → `users`, `name` ≤50 lower-case, UNIQUE(`user_id`,`name`) | `TagEntity` |
| `question_tags` | Question ↔ tag links | PK(`question_id`,`tag_id`), both ON DELETE CASCADE | `StudyItemEntity.tags` |
| `question_progress` | A user's progress on a question (no row = `NOT_STARTED`) | `id`, `user_id`, `question_id` → `questions` ON DELETE CASCADE, `status` (`NOT_STARTED`/`LEARNING`/`DONE`), `confidence` 1–5 or null, `review_count`, `last_reviewed_at`, `next_review_at`, `bookmarked`, `updated_at`; UNIQUE(`user_id`,`question_id`) | `ItemProgressEntity` |
| `subtopic_progress` | Old manual "mark complete"; no longer read (completion follows the done questions) | `id`, `user_id`, `subtopic_id` → `subtopics` ON DELETE CASCADE, `completed`, `completed_at`; UNIQUE(`user_id`,`subtopic_id`) | — |
| `user_notes` | A user's own notes and to-do lists (V34, V42) | `user_id`, `kind` (`NOTE`, `TODO`), `title` ≤200, `body` ≤20000, `done` | `NoteEntity` |
| `previewed_documents`, `previewed_questions` | Question files an admin had read and their questions (V37) | `user_id`, `file_name`, `content_hash` UNIQUE per user | `PreviewedDocumentService` |
| `ai_provider_usage` | Today's requests, failures and tokens per AI model and its daily limit (V40, per model since V44), and why it last failed (V41); overwritten each day | `provider` + `model` PK, `usage_date` | `LlmUsage` |
| `documents`, `document_contents`, `document_topics` | A user's own files, their bytes (gzip when it saves a tenth) and topics (V33) | `user_id`, `file_name`, `file_type`, `size_bytes`, `stored_bytes`, `content_hash` UNIQUE per user | `DocumentEntity`, `DocumentContentEntity` |
| `catalog_tracks` | Shared study tracks, e.g. "Full-Stack Java Developer" (V14) | `id`, `name` ≤120 UNIQUE, `description`, `sort_order`, `created_at` | `CatalogTrackEntity` |
| `catalog_topics` | Shared topics of a track | `id`, `track_id` → `catalog_tracks` ON DELETE CASCADE, `name` ≤120 UNIQUE per track, `description`, `icon`, `sort_order` | `CatalogTopicEntity` |
| `catalog_subtopics` | Shared subtopic tree of a catalog topic | `id`, `catalog_topic_id` → `catalog_topics` ON DELETE CASCADE, `parent_id` → `catalog_subtopics` ON DELETE CASCADE, `name` ≤200, `sort_order` | `CatalogSubtopicEntity` |
| `catalog_questions` | Starter questions and answers under a catalog subtopic (V15), plain text | `id`, `catalog_subtopic_id` → `catalog_subtopics` ON DELETE CASCADE, `question` ≤1000, `answer`, `difficulty` (`EASY`/`MEDIUM`/`HARD`), `sort_order` | `CatalogQuestionEntity` |
| `shared_explanations` | AI-written detailed explanation of a question, shared by all users (V17; replaces V16's per-user `question_explanations`) | `id`, `explanation_key` (SHA-256 of topic name + question text) UNIQUE, `content` (JSON text), `llm_provider`, `llm_model`, `created_at`, `updated_at` | `SharedExplanationEntity` |
| `shared_lessons` | AI-written explanation of a topic or subtopic, shared by all users (V43) | `id`, `lesson_key` (SHA-256 of topic and subtopic names) UNIQUE, `content` (JSON text), `llm_provider`, `llm_model`, `created_at`, `updated_at` | `SharedLessonEntity` |
| `ai_prompts` | Prompts an admin can change, one row per use, added by migrations (V43) | `prompt_key` (primary key), `name`, `description`, `content` ≤8000, `updated_at` | plain SQL (`AiPromptRepository`) |
| `flashcard_reviews` | One row per flashcard rating | `id`, `user_id`, `question_id` → `questions` ON DELETE CASCADE, `result` (`AGAIN`/`HARD`/`GOOD`/`EASY`), `reviewed_at` | `ReviewLogEntity` |
| `resume_points` | "Continue where you left off", per topic | `id`, `user_id`, `topic_id` → `topics` ON DELETE CASCADE, `last_subtopic_id` → `subtopics` ON DELETE SET NULL, `last_question_id` → `questions` ON DELETE SET NULL, `updated_at`; UNIQUE(`user_id`,`topic_id`) | `StudySessionEntity` |
| `media_files` | Uploaded images and import documents | `id`, `user_id` → `users`, `question_id` → `questions` ON DELETE SET NULL (null = not used by a question yet, or a document), `original_name` ≤255, `content_type`, `size_bytes` >0, `storage_key` UNIQUE (`yyyy/MM/<uuid>.<ext>` under `app.media.storage-dir`), `width`, `height`, `alt_text` ≤500, `created_at` | `MediaFileEntity` |
| `import_jobs` | One uploaded file being imported | `id`, `user_id`, `topic_id` → `topics` ON DELETE CASCADE, `file_name` ≤255, `file_type` (`DOCX`/`PDF`/`MD`/`TXT`/`CSV`), `uploaded_file_id` → `media_files` ON DELETE SET NULL (the stored original), `status` (`UPLOADED`/`PARSING`/`EXTRACTING`/`READY_FOR_REVIEW`/`COMPLETED`/`FAILED`), `llm_provider`, `llm_model` (both null for CSV), `total_chunks`, `processed_chunks`, `failed_chunks`, `input_tokens`, `output_tokens`, `error_message` ≤1000, timestamps | `ImportJobEntity` |
| `import_drafts` | Questions found by an import, saved to `questions` at once (V13: `DUPLICATE` when the topic already had them) | `id`, `import_job_id` → `import_jobs` ON DELETE CASCADE, `chunk_index`, `suggested_subtopic_path` ≤500 (`A > B`), `question_type`, `title` ≤300, `question_html`, `answer_html`, `notes_html` (sanitised), `difficulty`, `tags` (comma list), `image_media_ids` (comma list of `media_files` ids), `confidence_score` 0–1 (null for CSV), `content_hash`, `status` (`APPROVED` saved, `DUPLICATE` skipped; `PENDING`/`EDITED` not saved yet, older imports; `REJECTED`), `target_subtopic_id` → `subtopics` ON DELETE SET NULL, `created_question_id` → `questions` ON DELETE SET NULL, `sort_order` | `ImportCandidateEntity` |
| `llm_settings` | A user's LLM for imports (no row = `app.llm` defaults) | `id`, `user_id` UNIQUE, `provider` (`ANTHROPIC`/`OPENAI`/`GROQ`/`OLLAMA`), `model` ≤100, `base_url` ≤500 (null = provider default), `enabled`, `updated_at`. **No API key column**: keys come only from `ANTHROPIC_API_KEY` / `OPENAI_API_KEY` / `GROQ_API_KEY` | `LlmSettingsEntity` |

V10 renamed `study_items` → `questions`, `study_item_tags` → `question_tags`, `item_progress` →
`question_progress`, `review_log` → `flashcard_reviews`, `study_sessions` → `resume_points`, `import_candidates`
→ `import_drafts`, and the columns `item_id` → `question_id`, `item_type` → `question_type`, `answer_plain` →
`answer_plain_text`, `last_item_id` → `last_question_id`, `media_id` → `uploaded_file_id`, `job_id` →
`import_job_id`, `created_item_id` → `created_question_id`, `image_refs` → `image_media_ids`.

Every lookup checks ownership: a topic, subtopic or item of another user is reported as `404`.

## 2. Errors

Every handled error returns `ApiError`:

```json
{ "timestamp": "2026-11-25T03:05:06Z", "status": 404, "error": "Not Found",
  "message": "No endpoint matches this path", "details": {} }
```

| Status | When |
|---|---|
| 400 | Validation failure (`details` maps field → message), malformed JSON or parameter, `IllegalArgumentException` |
| 404 | Unknown path, or a referenced record does not exist or belongs to another user |
| 409 | Duplicate topic name for the user (case-insensitive); an import that cannot start (imports switched off, LLM not configured) or a review action while the import still runs or on a candidate already approved/rejected |
| 413 | Upload larger than `app.media.max-image-bytes` (5 MB), `app.import.max-file-bytes` (20 MB) or the multipart limit (20 MB) |
| 415 | Image upload that is not a PNG, JPEG, GIF or WebP image (checked by content, not by name), import that is not a .docx, .pdf, .md, .txt or .csv file whose content matches, or an unsupported request content type |
| 500 | Unexpected error (logged with stack trace; the body never includes it) |

## 3. Status

### `GET /api/v1/status`

Returns the service identity and the user requests act as. Reading the user also proves the
database is reachable and V1 is applied.

Response `200`:

```json
{ "service": "study-track-api", "apiVersion": "v1", "currentUserId": 1, "displayName": "Default user" }
```

Errors: `404` if the configured `app.current-user-id` has no row in `users`.

Tables: reads `users` (`SELECT … FROM users WHERE id = ?`).

## 4. Health (Actuator)

| Path | Purpose |
|---|---|
| `GET /actuator/health` | Overall status (`{"status":"UP","groups":["liveness","readiness"]}`) |
| `GET /actuator/health/liveness` | Liveness probe (used by `k8s/deployment.yaml`) |
| `GET /actuator/health/readiness` | Readiness probe |

## 5. Topics

| Method | Path | Body | Success |
|---|---|---|---|
| GET | `/api/v1/topics` | | `200` `TopicResponse[]`, by `sortOrder` then `name` |
| GET | `/api/v1/topics/{topicId}` | | `200` `TopicResponse` |
| POST | `/api/v1/topics` | `TopicRequest` | `201` + `Location`, `TopicResponse` |
| PUT | `/api/v1/topics/{topicId}` | `TopicRequest` | `200` `TopicResponse` |
| DELETE | `/api/v1/topics/{topicId}` | | `204`; deletes its subtopics, items and tag links |

`TopicRequest`: `name` (required, ≤120, trimmed), `description` (≤1000), `icon` (≤16, e.g. an emoji),
`sortOrder` (≥0; create: missing = last, replace: missing = unchanged), `archived` (missing = false).

`TopicResponse`: `id`, `name`, `description`, `icon`, `sortOrder`, `archived`, `subtopicCount`,
`completedSubtopicCount` (subtopics marked complete), `itemCount`, `doneItemCount`, `learningItemCount`,
`percentDone` (DONE / all items, rounded down so 100 means all done; 0 without items), `createdAt`, `updatedAt`.

Errors: `400` validation, `404` unknown topic, `409` duplicate name.
Tables: `topics`; counts read `subtopics`, `questions`, `question_progress` and `subtopic_progress` with three grouped queries.

```bash
curl -X POST localhost:8084/api/v1/topics -H 'Content-Type: application/json' \
  -d '{"name":"Java Interview","icon":"☕"}'
```

## 6. Subtopics

| Method | Path | Body | Success |
|---|---|---|---|
| GET | `/api/v1/topics/{topicId}/subtopics` | | `200` `SubtopicNodeResponse[]` (tree) |
| GET | `/api/v1/subtopics/{subtopicId}` | | `200` `SubtopicResponse` |
| POST | `/api/v1/subtopics` | `CreateSubtopicRequest` | `201` + `Location`, `SubtopicResponse` |
| PUT | `/api/v1/subtopics/{subtopicId}` | `ReplaceSubtopicRequest` | `200` `SubtopicResponse` |
| PATCH | `/api/v1/subtopics/{subtopicId}/move` | `MoveSubtopicRequest` | `200` `SubtopicResponse` |
| DELETE | `/api/v1/subtopics/{subtopicId}` | | `204`; deletes subtopics and all their items |

- `CreateSubtopicRequest`: `topicId` (required), `parentId` (null = top level; must be in the same topic),
  `name` (required, ≤200), `descriptionHtml`, `sortOrder` (missing = after its siblings).
- `ReplaceSubtopicRequest`: `name`, `descriptionHtml`, `sortOrder` (missing = unchanged). Use move to re-parent.
- `MoveSubtopicRequest`: `parentId` (null = top level), `sortOrder` (required, ≥0). `400` if the new parent is in
  another topic, is the subtopic itself or one of its subtopics.
- `SubtopicNodeResponse`: `id`, `parentId`, `name`, `descriptionHtml`, `sortOrder`, `itemCount` and `doneCount`
  (own items), `totalItemCount` and `totalDoneCount` (own + all subtopics), `percentDone` (from the totals,
  rounded down), `completed` (the user marked it complete), `allItemsDone, difficultyCounts: {easy, easyDone, medium, mediumDone, hard, hardDone}` (hint: at least one item and all
  of them DONE), `children` (same shape, ordered by `sortOrder` then `id`).

Tables: `subtopics`; the tree is built from one query, one grouped count over `questions` with
`question_progress`, and one read of `subtopic_progress`.

## 7. Items

| Method | Path | Body | Success |
|---|---|---|---|
| GET | `/api/v1/subtopics/{subtopicId}/items?includeSubtopics=false&status=&difficulty=&tag=&page=0&size=20` | | `200` `ItemPageResponse` |
| GET | `/api/v1/topics/{topicId}/items?status=&difficulty=&tag=&search=&page=0&size=20` | | `200` `ItemPageResponse`: the current user's questions of the topic (`questions.topic_id`, `user_id`), ordered by subtopic then item (each has `subtopicId`); `404` for another user's topic |
| GET | `/api/v1/items/{itemId}` | | `200` `ItemResponse` |
| POST | `/api/v1/items` | `ItemRequest` | `201` + `Location`, `ItemResponse` |
| POST | `/api/v1/items/duplicate-check` | `DuplicateCheckRequest` | `200` list of `DuplicateItemResponse` (empty when none) |
| PUT | `/api/v1/items/{itemId}` | `ItemRequest` | `200` `ItemResponse` |
| DELETE | `/api/v1/items/{itemId}` | | `204` |

- List: the subtopic's own items by `sortOrder` then `id`; with `includeSubtopics=true` (default `false`) also the items of all its subtopics at every depth, ordered by subtopic (`sortOrder`, `id`), then item. The Angular app always sends `true`, so clicking a subtopic or a subtopic lists everything under it. `difficulty` is `EASY`/`MEDIUM`/`HARD`
  (other values `400`), `status` is `NOT_STARTED`/`LEARNING`/`DONE` for the current user, `tag` matches
  case-insensitively, `page` ≥0, `size` 1–100.
- `ItemRequest`: `subtopicId` (required; a different subtopic on PUT moves the item), `itemType` (required),
  `title` (required, ≤300), `questionHtml`, `answerHtml`, `notesHtml` (≤500,000 chars each), `difficulty`
  (missing = `MEDIUM`), `tags` (≤20 names, ≤50 chars; trimmed, lower-cased, de-duplicated, created when new),
  `sortOrder` (missing = last on create or when moving, otherwise unchanged).
- `ItemResponse`: all fields above plus `id`, `topicId`, `source`, sorted `tags`, `previousItemId` and
  `nextItemId` (neighbours in the subtopic, or absent), `progress` (`ItemProgressResponse`, see section 9),
  `createdAt`, `updatedAt`.
- Duplicate check (nothing is saved): `DuplicateCheckRequest` is `subtopicId` and `title` (required),
  `questionHtml`, and `itemId` (the item being edited, never reported). It returns up to 5 items of the
  subtopic's topic with the same `content_hash` (same question text, or title when there is no question,
  ignoring case, spacing and formatting), oldest first: `id`, `title`, `subtopicId`, `subtopicName`.
- `ItemPageResponse`: `items` (`id`, `subtopicId`, `itemType`, `title`, `difficulty`, `tags`, `sortOrder`,
  `hasAnswer`, `status`, `bookmarked`, `updatedAt`), `page`, `size`, `totalItems`, `totalPages`.

On every save the service sets `answer_plain_text` (answer text without tags, via jsoup) and `content_hash`.
Question, answer and notes HTML are sanitised with jsoup on every save (see section 8, Rich content), so
the response can differ from what was sent. Images the item references are linked to it in `media_files`;
images an edit no longer references are unlinked (kept, `question_id` cleared) so they can be used again, and
all of the item's linked images are deleted with their files when the item is deleted.

### Search

| Method | Path | Body | Success |
|---|---|---|---|
| GET | `/api/v1/items/search?q=&topicId=&page=0&size=20` | | `200` `SearchPageResponse` |

- `q` (required, ≤200 chars): its words (letters and digits; quotes, operators and punctuation are
  dropped, at most 10) must all match, each as a word prefix (`hash` finds "HashMap"). A query with no
  words returns no results. `topicId` limits to one topic (`404` if not the user's), `page` 0–1000,
  `size` 1–50.
- PostgreSQL: `questions.search_vector` (V8, generated from title A, question B, answer C, notes D,
  English stemming, GIN index), `to_tsquery('english', 'word:* & …')`, ordered by `ts_rank`, then newest.
  Other databases (H2 in tests) fall back to case-insensitive `LIKE` on the same fields, title matches first.
- `SearchPageResponse`: `query` (trimmed), `items`, `page`, `size`, `totalItems`, `totalPages`. Each item:
  `itemId`, `title`, `itemType`, `difficulty`, `status` (current user), `topicId`, `topicName`,
  `subtopicId`, `subtopicName`, `snippet`.
- `snippet` is plain text from the first of question, answer and notes that contains a match, cut to about
  220 characters around it, as parts `{text, match}`; `match` marks words to highlight. It is never HTML.

Tables: `questions`, `subtopics`, `topics`, `question_progress` (native SQL in `search/ItemSearchRepository`).

Tables: `questions`, `tags`, `question_tags`, `question_progress`; tags and progress for a page are loaded in one
batch each.

## 8. Media

| Method | Path | Body | Success |
|---|---|---|---|
| POST | `/api/v1/media` | `multipart/form-data`: `file` (required), `altText` (optional, cut to 500) | `201` + `Location`, `MediaResponse` |
| GET | `/api/v1/media/{mediaId}` | | `200`, the image bytes |
| GET | `/api/v1/media/{mediaId}/info` | | `200` `MediaResponse` |
| DELETE | `/api/v1/media/{mediaId}` | | `204`; removes the row and the file |

- Upload accepts PNG, JPEG, GIF and WebP, detected from the file's first bytes (the name and the declared
  content type are ignored). SVG is rejected because it can carry scripts. Empty file `400`, over
  `app.media.max-image-bytes` (default 5 MB) `413`, any other type `415`. Width and height are read from
  the image header when possible.
- A new upload has no item. It is linked to an item when an item saved with
  `<img src="/api/v1/media/{id}">` in its HTML references it. Images of another user are never linked.
- `GET /{mediaId}` sends `Cache-Control: private, max-age=31536000, immutable`, `X-Content-Type-Options:
  nosniff` and an inline `Content-Disposition` (images never change; a new upload gets a new id).
- `MediaResponse`: `id`, `url` (`/api/v1/media/{id}`, use it as `img src`), `originalName`, `contentType`,
  `sizeBytes`, `width`, `height`, `altText`, `itemId` (absent until linked), `createdAt`.

Files are stored by `LocalMediaStorage` under `app.media.storage-dir` (`MEDIA_STORAGE_DIR`, default
`./data/media`) behind the `MediaStorage` interface, so S3 can replace it later. Files are removed only
after the database transaction commits, and a stored file is removed again if the upload transaction
rolls back.

**Unused image cleanup** (`MediaCleanupJob`, `app.media.cleanup-cron`, default daily 03:30 server time;
`-` turns it off): deletes rows and files of images older than `app.media.cleanup-grace` (`MEDIA_CLEANUP_GRACE`,
default 7 days) that nothing uses: no linked item, not an import's stored document, and no
`src="/api/v1/media/{id}"` in any item, subtopic description or open (PENDING/EDITED) import candidate. The HTML
check keeps images that several items share. It logs only the count.

Tables: `media_files`.

### Rich content

`content/HtmlSanitizer` (jsoup) cleans every stored HTML field: item question, answer and notes, and subtopic
descriptions.

- Allowed: jsoup's relaxed safelist (paragraphs, headings, lists, tables, `b`/`i`/`u`, `blockquote`,
  `code`, `pre`, links, images) plus `s`, `del`, `ins`, `hr`, `mark`, `figure`, `figcaption`. Kept
  attributes: `class` on `pre`/`code`/`span`, `data-language` and `spellcheck` on `pre`, `data-list` on
  `li` (Quill lists), `type` on `ol`.
- Removed: scripts, styles, event handlers, `javascript:` links, and every `img` whose `src` is not
  `/api/v1/media/{id}` (so no base64 or external images).
- Links get `rel="noopener noreferrer nofollow"`, and `target="_blank"` when they have an `href`.
- HTML with no visible text and no image is stored as null.

## 9. Progress

| Method | Path | Body | Success |
|---|---|---|---|
| PATCH | `/api/v1/items/{itemId}/progress` | `UpdateItemProgressRequest` | `200` `ItemProgressResponse` |
| POST | `/api/v1/reviews` | `ReviewRequest` | `200` `ReviewResponse` |
| GET | `/api/v1/reviews/due?topicId=&limit=50` | | `200` `DueItemsResponse` |
| GET | `/api/v1/sessions/resume?topicId=` | | `200` `ResumeResponse`, or `204` when nothing was opened yet |
| PUT | `/api/v1/sessions` | `SaveSessionRequest` | `200` `ResumeResponse` |

- `UpdateItemProgressRequest`: `status`, `confidence` (1–5; `0` clears it), `bookmarked`. Missing fields stay
  unchanged. The first update creates the progress row.
- `ItemProgressResponse`: `status`, `confidence` (absent when not set), `bookmarked`, `reviewCount`,
  `lastReviewedAt`, `nextReviewAt` (absent until the first review).
- `SubtopicCompletionResponse`: `subtopicId`, `completed`, `completedAt`.
- `ReviewRequest`: `itemId`, `result` (`AGAIN`/`HARD`/`GOOD`/`EASY`), both required. `ReviewResponse`:
  `itemId`, `result`, `reviewedAt`, `intervalDays`, `progress` after the review.
- `DueItemsResponse`: `topicId`, `dueCount` (reviews scheduled before the end of today), `newCount` (items
  never reviewed that are not `DONE`), `items` (`DueItemResponse`, at most `limit` (1–200): overdue first,
  then new items in subtopic and item order). `DueItemResponse`: `id`, `subtopicId`, `subtopicName`, `itemType`,
  `title`, `questionHtml`, `answerHtml`, `notesHtml`, `difficulty`, `status`, `reviewCount`, `nextReviewAt`.
- `SaveSessionRequest`: `topicId` (required), `subtopicId`, `itemId`. An item sets the subtopic to its own; a subtopic
  of another topic, or an item outside the given subtopic, is `400`. The UI saves it whenever an item opens.
- `ResumeResponse`: `topicId`, `topicName`, `topicIcon`, `subtopicId`, `subtopicName`, `itemId`, `itemTitle`,
  `updatedAt`. Without `topicId`, the most recently saved topic is returned. A subtopic or item deleted
  since is left out.

### Review schedule (`progress/ReviewScheduler`)

| Result | Next review | Status |
|---|---|---|
| `AGAIN` | +1 day | `LEARNING` |
| `HARD` | +2 days | `LEARNING` |
| `GOOD` | +3 days × max(1, earlier reviews), at most 365 | `DONE` on the third `GOOD`/`EASY` in a row or when already `DONE`, else `LEARNING` |
| `EASY` | +6 days × max(1, earlier reviews), at most 365 | as `GOOD` |

"Today" is the calendar day in `app.time-zone` (`APP_TIME_ZONE`, default `America/Chicago`; blank = the server's zone), so cards
scheduled for later today are already due.

Tables: `question_progress`, `subtopic_progress`, `flashcard_reviews`, `resume_points`.

## 10. Stats

| Method | Path | Body | Success |
|---|---|---|---|
| GET | `/api/v1/stats/overview` | | `200` `StatsOverviewResponse` |

`StatsOverviewResponse`: `totalItems`, `doneItems`, `learningItems`, `notStartedItems`, `percentDone`,
`totalSubtopics`, `completedSubtopics` (marked complete), `dueToday`, `newItems`, `reviewsToday`,
`currentStreakDays` (days in a row with a review, ending today, or yesterday if nothing was reviewed yet
today), `longestStreakDays` (within the last year), `topics` (per topic: `id`, `name`, `icon`,
`archived`, `subtopicCount`, `completedSubtopicCount`, `itemCount`, `doneItemCount`, `learningItemCount`,
`percentDone`, `dueCount`, `newCount`) and `reviewsPerDay` (30 entries of `date`, `reviewCount`, oldest
first, zeros included).

Tables: reads everything above through `TopicService` and `ProgressService`.
