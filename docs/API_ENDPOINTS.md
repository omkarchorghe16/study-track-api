# StudyTrack API — Endpoint Reference

Base URL (local): `http://localhost:8083` · All paths are prefixed with `/api/v1`.
OpenAPI JSON: `/v3/api-docs` · Swagger UI: `/swagger-ui.html` · Health: `/actuator/health`.

This document describes, for every endpoint, its request/response contract, error cases and which
database tables it reads or writes. Endpoints from later phases are listed in `docs/BUILD_PLAN.md`
section 4 and move here as they are built.

Imports, LLM settings, the catalog and explanations (sections 11–14) are in
[`API_ENDPOINTS_IMPORTS_AND_AI.md`](API_ENDPOINTS_IMPORTS_AND_AI.md).

## All endpoints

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
| GET, PATCH | `/api/v1/admin/catalog/visibility`, `.../tracks/{id}`, `.../subjects/{id}` | Admin only: show or hide catalog tracks and subjects |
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

---

## 1. Database overview

Schema is managed by Flyway (`src/main/resources/db/migration`, V1–V18). Since V10 every table lives in the
PostgreSQL schema **`study_track`** (Flyway's `flyway_schema_history` stays in `public`), and every table and
column has a `COMMENT` (see `\d+ study_track.questions` in psql or the IDE's database view). Hibernate runs
with `ddl-auto: validate` and `hibernate.default_schema: study_track`; native SQL writes `study_track.<table>`.
Java class names are older than the V10 table names; the Entity column maps them.

| Table (`study_track.`) | Purpose | Key columns | Entity |
|---|---|---|---|
| `users` | People who own StudyTrack data | `id` identity, `display_name` ≤100, `email` ≤255 UNIQUE, `created_at`, `is_admin` (V14; may change the catalog). V1 seeds user `1` (`Default user`, an admin), the user every request acts as until login exists | `UserEntity` |
| `subjects` | A user's courses or prep tracks | `id`, `user_id` → `users`, `catalog_subject_id` → `catalog_subjects` ON DELETE SET NULL (V14; the catalog subject it was copied from, or null), `name` ≤120 UNIQUE per user, `description` ≤1000, `icon` ≤16, `sort_order`, `archived`, `created_at`, `updated_at` | `SubjectEntity` |
| `topics` | Topic tree inside a subject | `id`, `subject_id` → `subjects` ON DELETE CASCADE, `parent_id` → `topics` ON DELETE CASCADE (null = top level, never itself), `name` ≤200, `description_html`, `sort_order`, timestamps | `TopicEntity` |
| `questions` | Questions with answers, and notes, examples, diagrams | `id`, `topic_id` → `topics` ON DELETE CASCADE, `subject_id` → `subjects` ON DELETE CASCADE and `user_id` → `users` (V12; always the topic's subject and its owner, set on create and move), `question_type` (`QUESTION`/`NOTE`/`EXAMPLE`/`DIAGRAM`), `title` ≤300, `question_html`, `answer_html`, `notes_html`, `answer_plain_text` (answer without tags), `difficulty` (`EASY`/`MEDIUM`/`HARD`, default `MEDIUM`), `source` (`MANUAL`/`IMPORT`/`CATALOG`), `import_job_id` → `import_jobs` ON DELETE SET NULL, `content_hash` (SHA-256 of the normalised question text, or title), `sort_order`, `search_vector` (PostgreSQL only, generated), timestamps | `StudyItemEntity` |
| `tags` | A user's tags | `id`, `user_id` → `users`, `name` ≤50 lower-case, UNIQUE(`user_id`,`name`) | `TagEntity` |
| `question_tags` | Question ↔ tag links | PK(`question_id`,`tag_id`), both ON DELETE CASCADE | `StudyItemEntity.tags` |
| `question_progress` | A user's progress on a question (no row = `NOT_STARTED`) | `id`, `user_id`, `question_id` → `questions` ON DELETE CASCADE, `status` (`NOT_STARTED`/`LEARNING`/`DONE`), `confidence` 1–5 or null, `review_count`, `last_reviewed_at`, `next_review_at`, `bookmarked`, `updated_at`; UNIQUE(`user_id`,`question_id`) | `ItemProgressEntity` |
| `topic_progress` | Manual "mark complete" | `id`, `user_id`, `topic_id` → `topics` ON DELETE CASCADE, `completed`, `completed_at`; UNIQUE(`user_id`,`topic_id`) | `TopicProgressEntity` |
| `catalog_tracks` | Shared study tracks, e.g. "Full-Stack Java Developer" (V14) | `id`, `name` ≤120 UNIQUE, `description`, `sort_order`, `created_at` | `CatalogTrackEntity` |
| `catalog_subjects` | Shared subjects of a track | `id`, `track_id` → `catalog_tracks` ON DELETE CASCADE, `name` ≤120 UNIQUE per track, `description`, `icon`, `sort_order` | `CatalogSubjectEntity` |
| `catalog_topics` | Shared topic tree of a catalog subject | `id`, `catalog_subject_id` → `catalog_subjects` ON DELETE CASCADE, `parent_id` → `catalog_topics` ON DELETE CASCADE, `name` ≤200, `sort_order` | `CatalogTopicEntity` |
| `catalog_questions` | Starter questions and answers under a catalog topic (V15), plain text | `id`, `catalog_topic_id` → `catalog_topics` ON DELETE CASCADE, `question` ≤1000, `answer`, `difficulty` (`EASY`/`MEDIUM`/`HARD`), `sort_order` | `CatalogQuestionEntity` |
| `shared_explanations` | AI-written detailed explanation of a question, shared by all users (V17; replaces V16's per-user `question_explanations`) | `id`, `explanation_key` (SHA-256 of subject name + question text) UNIQUE, `content` (JSON text), `llm_provider`, `llm_model`, `created_at`, `updated_at` | `SharedExplanationEntity` |
| `flashcard_reviews` | One row per flashcard rating | `id`, `user_id`, `question_id` → `questions` ON DELETE CASCADE, `result` (`AGAIN`/`HARD`/`GOOD`/`EASY`), `reviewed_at` | `ReviewLogEntity` |
| `resume_points` | "Continue where you left off", per subject | `id`, `user_id`, `subject_id` → `subjects` ON DELETE CASCADE, `last_topic_id` → `topics` ON DELETE SET NULL, `last_question_id` → `questions` ON DELETE SET NULL, `updated_at`; UNIQUE(`user_id`,`subject_id`) | `StudySessionEntity` |
| `media_files` | Uploaded images and import documents | `id`, `user_id` → `users`, `question_id` → `questions` ON DELETE SET NULL (null = not used by a question yet, or a document), `original_name` ≤255, `content_type`, `size_bytes` >0, `storage_key` UNIQUE (`yyyy/MM/<uuid>.<ext>` under `app.media.storage-dir`), `width`, `height`, `alt_text` ≤500, `created_at` | `MediaFileEntity` |
| `import_jobs` | One uploaded file being imported | `id`, `user_id`, `subject_id` → `subjects` ON DELETE CASCADE, `file_name` ≤255, `file_type` (`DOCX`/`PDF`/`MD`/`TXT`/`CSV`), `uploaded_file_id` → `media_files` ON DELETE SET NULL (the stored original), `status` (`UPLOADED`/`PARSING`/`EXTRACTING`/`READY_FOR_REVIEW`/`COMPLETED`/`FAILED`), `llm_provider`, `llm_model` (both null for CSV), `total_chunks`, `processed_chunks`, `failed_chunks`, `input_tokens`, `output_tokens`, `error_message` ≤1000, timestamps | `ImportJobEntity` |
| `import_drafts` | Questions found by an import, saved to `questions` at once (V13: `DUPLICATE` when the subject already had them) | `id`, `import_job_id` → `import_jobs` ON DELETE CASCADE, `chunk_index`, `suggested_topic_path` ≤500 (`A > B`), `question_type`, `title` ≤300, `question_html`, `answer_html`, `notes_html` (sanitised), `difficulty`, `tags` (comma list), `image_media_ids` (comma list of `media_files` ids), `confidence_score` 0–1 (null for CSV), `content_hash`, `status` (`APPROVED` saved, `DUPLICATE` skipped; `PENDING`/`EDITED` not saved yet, older imports; `REJECTED`), `target_topic_id` → `topics` ON DELETE SET NULL, `created_question_id` → `questions` ON DELETE SET NULL, `sort_order` | `ImportCandidateEntity` |
| `llm_settings` | A user's LLM for imports (no row = `app.llm` defaults) | `id`, `user_id` UNIQUE, `provider` (`ANTHROPIC`/`OPENAI`/`GROQ`/`OLLAMA`), `model` ≤100, `base_url` ≤500 (null = provider default), `enabled`, `updated_at`. **No API key column**: keys come only from `ANTHROPIC_API_KEY` / `OPENAI_API_KEY` / `GROQ_API_KEY` | `LlmSettingsEntity` |

V10 renamed `study_items` → `questions`, `study_item_tags` → `question_tags`, `item_progress` →
`question_progress`, `review_log` → `flashcard_reviews`, `study_sessions` → `resume_points`, `import_candidates`
→ `import_drafts`, and the columns `item_id` → `question_id`, `item_type` → `question_type`, `answer_plain` →
`answer_plain_text`, `last_item_id` → `last_question_id`, `media_id` → `uploaded_file_id`, `job_id` →
`import_job_id`, `created_item_id` → `created_question_id`, `image_refs` → `image_media_ids`.

Every lookup checks ownership: a subject, topic or item of another user is reported as `404`.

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
| 409 | Duplicate subject name for the user (case-insensitive); an import that cannot start (imports switched off, LLM not configured) or a review action while the import still runs or on a candidate already approved/rejected |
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

## 5. Subjects

| Method | Path | Body | Success |
|---|---|---|---|
| GET | `/api/v1/subjects` | | `200` `SubjectResponse[]`, by `sortOrder` then `name` |
| GET | `/api/v1/subjects/{subjectId}` | | `200` `SubjectResponse` |
| POST | `/api/v1/subjects` | `SubjectRequest` | `201` + `Location`, `SubjectResponse` |
| PUT | `/api/v1/subjects/{subjectId}` | `SubjectRequest` | `200` `SubjectResponse` |
| DELETE | `/api/v1/subjects/{subjectId}` | | `204`; deletes its topics, items and tag links |

`SubjectRequest`: `name` (required, ≤120, trimmed), `description` (≤1000), `icon` (≤16, e.g. an emoji),
`sortOrder` (≥0; create: missing = last, replace: missing = unchanged), `archived` (missing = false).

`SubjectResponse`: `id`, `name`, `description`, `icon`, `sortOrder`, `archived`, `topicCount`,
`completedTopicCount` (topics marked complete), `itemCount`, `doneItemCount`, `learningItemCount`,
`percentDone` (DONE / all items, rounded down so 100 means all done; 0 without items), `createdAt`, `updatedAt`.

Errors: `400` validation, `404` unknown subject, `409` duplicate name.
Tables: `subjects`; counts read `topics`, `questions`, `question_progress` and `topic_progress` with three grouped queries.

```bash
curl -X POST localhost:8083/api/v1/subjects -H 'Content-Type: application/json' \
  -d '{"name":"Java Interview","icon":"☕"}'
```

## 6. Topics

| Method | Path | Body | Success |
|---|---|---|---|
| GET | `/api/v1/subjects/{subjectId}/topics` | | `200` `TopicNodeResponse[]` (tree) |
| GET | `/api/v1/topics/{topicId}` | | `200` `TopicResponse` |
| POST | `/api/v1/topics` | `CreateTopicRequest` | `201` + `Location`, `TopicResponse` |
| PUT | `/api/v1/topics/{topicId}` | `ReplaceTopicRequest` | `200` `TopicResponse` |
| PATCH | `/api/v1/topics/{topicId}/move` | `MoveTopicRequest` | `200` `TopicResponse` |
| DELETE | `/api/v1/topics/{topicId}` | | `204`; deletes subtopics and all their items |

- `CreateTopicRequest`: `subjectId` (required), `parentId` (null = top level; must be in the same subject),
  `name` (required, ≤200), `descriptionHtml`, `sortOrder` (missing = after its siblings).
- `ReplaceTopicRequest`: `name`, `descriptionHtml`, `sortOrder` (missing = unchanged). Use move to re-parent.
- `MoveTopicRequest`: `parentId` (null = top level), `sortOrder` (required, ≥0). `400` if the new parent is in
  another subject, is the topic itself or one of its subtopics.
- `TopicNodeResponse`: `id`, `parentId`, `name`, `descriptionHtml`, `sortOrder`, `itemCount` and `doneCount`
  (own items), `totalItemCount` and `totalDoneCount` (own + all subtopics), `percentDone` (from the totals,
  rounded down), `completed` (the user marked it complete), `allItemsDone` (hint: at least one item and all
  of them DONE), `children` (same shape, ordered by `sortOrder` then `id`).

Tables: `topics`; the tree is built from one query, one grouped count over `questions` with
`question_progress`, and one read of `topic_progress`.

## 7. Items

| Method | Path | Body | Success |
|---|---|---|---|
| GET | `/api/v1/topics/{topicId}/items?includeSubtopics=false&status=&difficulty=&tag=&page=0&size=20` | | `200` `ItemPageResponse` |
| GET | `/api/v1/subjects/{subjectId}/items?status=&difficulty=&tag=&page=0&size=20` | | `200` `ItemPageResponse`: the current user's questions of the subject (`questions.subject_id`, `user_id`), ordered by topic then item (each has `topicId`); `404` for another user's subject |
| GET | `/api/v1/items/{itemId}` | | `200` `ItemResponse` |
| POST | `/api/v1/items` | `ItemRequest` | `201` + `Location`, `ItemResponse` |
| POST | `/api/v1/items/duplicate-check` | `DuplicateCheckRequest` | `200` list of `DuplicateItemResponse` (empty when none) |
| PUT | `/api/v1/items/{itemId}` | `ItemRequest` | `200` `ItemResponse` |
| DELETE | `/api/v1/items/{itemId}` | | `204` |

- List: the topic's own items by `sortOrder` then `id`; with `includeSubtopics=true` (default `false`) also the items of all its subtopics at every depth, ordered by topic (`sortOrder`, `id`), then item. The Angular app always sends `true`, so clicking a topic or a subtopic lists everything under it. `difficulty` is `EASY`/`MEDIUM`/`HARD`
  (other values `400`), `status` is `NOT_STARTED`/`LEARNING`/`DONE` for the current user, `tag` matches
  case-insensitively, `page` ≥0, `size` 1–100.
- `ItemRequest`: `topicId` (required; a different topic on PUT moves the item), `itemType` (required),
  `title` (required, ≤300), `questionHtml`, `answerHtml`, `notesHtml` (≤500,000 chars each), `difficulty`
  (missing = `MEDIUM`), `tags` (≤20 names, ≤50 chars; trimmed, lower-cased, de-duplicated, created when new),
  `sortOrder` (missing = last on create or when moving, otherwise unchanged).
- `ItemResponse`: all fields above plus `id`, `subjectId`, `source`, sorted `tags`, `previousItemId` and
  `nextItemId` (neighbours in the topic, or absent), `progress` (`ItemProgressResponse`, see section 9),
  `createdAt`, `updatedAt`.
- Duplicate check (nothing is saved): `DuplicateCheckRequest` is `topicId` and `title` (required),
  `questionHtml`, and `itemId` (the item being edited, never reported). It returns up to 5 items of the
  topic's subject with the same `content_hash` (same question text, or title when there is no question,
  ignoring case, spacing and formatting), oldest first: `id`, `title`, `topicId`, `topicName`.
- `ItemPageResponse`: `items` (`id`, `topicId`, `itemType`, `title`, `difficulty`, `tags`, `sortOrder`,
  `hasAnswer`, `status`, `bookmarked`, `updatedAt`), `page`, `size`, `totalItems`, `totalPages`.

On every save the service sets `answer_plain_text` (answer text without tags, via jsoup) and `content_hash`.
Question, answer and notes HTML are sanitised with jsoup on every save (see section 8, Rich content), so
the response can differ from what was sent. Images the item references are linked to it in `media_files`;
images an edit no longer references are unlinked (kept, `question_id` cleared) so they can be used again, and
all of the item's linked images are deleted with their files when the item is deleted.

### Search

| Method | Path | Body | Success |
|---|---|---|---|
| GET | `/api/v1/items/search?q=&subjectId=&page=0&size=20` | | `200` `SearchPageResponse` |

- `q` (required, ≤200 chars): its words (letters and digits; quotes, operators and punctuation are
  dropped, at most 10) must all match, each as a word prefix (`hash` finds "HashMap"). A query with no
  words returns no results. `subjectId` limits to one subject (`404` if not the user's), `page` 0–1000,
  `size` 1–50.
- PostgreSQL: `questions.search_vector` (V8, generated from title A, question B, answer C, notes D,
  English stemming, GIN index), `to_tsquery('english', 'word:* & …')`, ordered by `ts_rank`, then newest.
  Other databases (H2 in tests) fall back to case-insensitive `LIKE` on the same fields, title matches first.
- `SearchPageResponse`: `query` (trimmed), `items`, `page`, `size`, `totalItems`, `totalPages`. Each item:
  `itemId`, `title`, `itemType`, `difficulty`, `status` (current user), `subjectId`, `subjectName`,
  `topicId`, `topicName`, `snippet`.
- `snippet` is plain text from the first of question, answer and notes that contains a match, cut to about
  220 characters around it, as parts `{text, match}`; `match` marks words to highlight. It is never HTML.

Tables: `questions`, `topics`, `subjects`, `question_progress` (native SQL in `search/ItemSearchRepository`).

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
`src="/api/v1/media/{id}"` in any item, topic description or open (PENDING/EDITED) import candidate. The HTML
check keeps images that several items share. It logs only the count.

Tables: `media_files`.

### Rich content

`content/HtmlSanitizer` (jsoup) cleans every stored HTML field: item question, answer and notes, and topic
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
| POST | `/api/v1/topics/{topicId}/complete` | | `200` `TopicCompletionResponse` |
| DELETE | `/api/v1/topics/{topicId}/complete` | | `200` `TopicCompletionResponse` (`completed: false`) |
| POST | `/api/v1/reviews` | `ReviewRequest` | `200` `ReviewResponse` |
| GET | `/api/v1/reviews/due?subjectId=&limit=50` | | `200` `DueItemsResponse` |
| GET | `/api/v1/sessions/resume?subjectId=` | | `200` `ResumeResponse`, or `204` when nothing was opened yet |
| PUT | `/api/v1/sessions` | `SaveSessionRequest` | `200` `ResumeResponse` |

- `UpdateItemProgressRequest`: `status`, `confidence` (1–5; `0` clears it), `bookmarked`. Missing fields stay
  unchanged. The first update creates the progress row.
- `ItemProgressResponse`: `status`, `confidence` (absent when not set), `bookmarked`, `reviewCount`,
  `lastReviewedAt`, `nextReviewAt` (absent until the first review).
- `TopicCompletionResponse`: `topicId`, `completed`, `completedAt`.
- `ReviewRequest`: `itemId`, `result` (`AGAIN`/`HARD`/`GOOD`/`EASY`), both required. `ReviewResponse`:
  `itemId`, `result`, `reviewedAt`, `intervalDays`, `progress` after the review.
- `DueItemsResponse`: `subjectId`, `dueCount` (reviews scheduled before the end of today), `newCount` (items
  never reviewed that are not `DONE`), `items` (`DueItemResponse`, at most `limit` (1–200): overdue first,
  then new items in topic and item order). `DueItemResponse`: `id`, `topicId`, `topicName`, `itemType`,
  `title`, `questionHtml`, `answerHtml`, `notesHtml`, `difficulty`, `status`, `reviewCount`, `nextReviewAt`.
- `SaveSessionRequest`: `subjectId` (required), `topicId`, `itemId`. An item sets the topic to its own; a topic
  of another subject, or an item outside the given topic, is `400`. The UI saves it whenever an item opens.
- `ResumeResponse`: `subjectId`, `subjectName`, `subjectIcon`, `topicId`, `topicName`, `itemId`, `itemTitle`,
  `updatedAt`. Without `subjectId`, the most recently saved subject is returned. A topic or item deleted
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

Tables: `question_progress`, `topic_progress`, `flashcard_reviews`, `resume_points`.

## 10. Stats

| Method | Path | Body | Success |
|---|---|---|---|
| GET | `/api/v1/stats/overview` | | `200` `StatsOverviewResponse` |

`StatsOverviewResponse`: `totalItems`, `doneItems`, `learningItems`, `notStartedItems`, `percentDone`,
`totalTopics`, `completedTopics` (marked complete), `dueToday`, `newItems`, `reviewsToday`,
`currentStreakDays` (days in a row with a review, ending today, or yesterday if nothing was reviewed yet
today), `longestStreakDays` (within the last year), `subjects` (per subject: `id`, `name`, `icon`,
`archived`, `topicCount`, `completedTopicCount`, `itemCount`, `doneItemCount`, `learningItemCount`,
`percentDone`, `dueCount`, `newCount`) and `reviewsPerDay` (30 entries of `date`, `reviewCount`, oldest
first, zeros included).

Tables: reads everything above through `SubjectService` and `ProgressService`.
