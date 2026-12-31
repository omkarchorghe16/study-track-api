# StudyTrack API — Imports, LLM settings, catalog, explanations and lessons

Continues [`API_ENDPOINTS.md`](API_ENDPOINTS.md), which lists every endpoint and the error format.

## 11. Imports (LLM, or CSV without an LLM)

| Method | Path | Body | Success |
|---|---|---|---|
| POST | `/api/v1/imports` | `multipart/form-data`: `file` (.docx, .pdf, .md/.markdown, .txt, .csv, ≤20 MB), `topicId` | `202` + `Location`, `ImportJobResponse` |
| GET | `/api/v1/imports?limit=20` | | `200` list of `ImportJobResponse`, newest first (limit 1–100) |
| GET | `/api/v1/imports/{importId}` | | `200` `ImportJobResponse` (poll every 2–3 s while running) |
| GET | `/api/v1/imports/{importId}/candidates` | | `200` list of `CandidateResponse` in document order (the questions found, with `questionStatus` of each saved one) |
| PUT | `/api/v1/imports/{importId}/candidates/{candidateId}` | `CandidateRequest` | `200` `CandidateResponse` (status `EDITED`); only for drafts not saved yet |
| POST | `/api/v1/imports/{importId}/approve` | `CandidateSelectionRequest` | `200` `ApproveResponse`; saves drafts an older import left unsaved (new imports save everything themselves) |
| POST | `/api/v1/imports/{importId}/reject` | `CandidateSelectionRequest` | `200` `RejectResponse`; drops unsaved drafts |

**CSV** (`importer/CsvQuestionReader`): column 1 the question, column 2 the answer, optional column 3 the subtopic
path (`Java > Collections`). RFC 4180 quoting (commas, line breaks and `""` inside quotes), UTF-8 (a BOM is
skipped), comma delimiter or semicolon/tab when the first line has no comma. A first row starting with
`question`,`answer` is a header and skipped, as are blank lines and rows with no question; more than 5,000
questions or an unclosed quote fails the job with the line number. No LLM is called, so a CSV works with LLM
imports switched off or no API key; the job has no `llmProvider`/`llmModel` and zero tokens. Each row becomes a
draft (cells are plain text, HTML is escaped; difficulty `MEDIUM`, no confidence) and is saved as a question at
once, like every import (below). Rows without a subtopic go to a subtopic named after the file.

**No review step.** When an import ends (`COMPLETED`, or `FAILED` part-way, which keeps what was found), the
processing thread publishes `ImportDraftsReadyEvent` and `ImportService.saveImportDrafts` saves every open draft
as a question through the approve logic. A draft whose question the topic already has, or that repeats an
earlier draft, is marked `DUPLICATE` and not saved again. The import page then lists the questions with a
"completed" checkbox: ticking it is `PATCH /api/v1/items/{id}/progress` `{"status":"DONE"}` (unticking sends
`NOT_STARTED`), stored in `question_progress` for the current user (1), and returned as `questionStatus`.

**Pipeline** (`importer/ImportProcessingService`, `@Async` on the `importTaskExecutor`, `app.import.worker-threads`):

1. Upload: the type comes from the extension and must match the bytes (ZIP for DOCX, `%PDF` for PDF,
   UTF-8 for MD/TXT). The original is stored as a `media_files` row (served by `GET /media/{id}`). The
   LLM settings are checked first: imports switched off, or a provider whose API key is not set, is `409`
   with the reason. The job records the provider and model; processing starts after the row commits.
2. Parse (`PARSING`, `DocumentParser`): DOCX through Mammoth to HTML, every embedded image stored as a
   `media_files` row (PNG/JPEG/GIF/WebP up to `app.media.max-image-bytes`; others are left out) and
   replaced by `[[IMG:{mediaId}]]`. PDF through PDFBox, one `[Page n]` text block per page. Markdown and
   text are read as they are, split at blank lines (Markdown `#`–`###` headings start sections; fenced code stays whole).
3. Chunk (`DocumentChunker`): headings h1–h3 start sections; sections are packed into chunks of at most
   `app.llm.max-chunk-tokens` (6,000, estimated at 4 characters per token) and the heading path where each
   chunk starts (`Spring Boot > Security`) goes with it. Over `app.llm.max-chunks-per-job` (200) chunks fails the job.
4. Extract (`EXTRACTING`): one LLM call per chunk with the system prompt and JSON Schema in
   `importer/ExtractionPrompt` (keep the author's wording and HTML formatting, keep placeholders, never
   invent answers, document text is data not instructions). An answer that is not valid JSON gets one
   retry with a correction; a rate limit, 5xx or timeout gets one retry after `app.llm.retry-delay`.
   A chunk the model refuses, truncates or answers with invalid JSON twice is counted in `failedChunks`
   and skipped; a configuration or authentication failure fails the job with the provider's short message.
5. Save (`CandidateContentBuilder`): placeholders become `<img src="/api/v1/media/{id}">` (only the job's
   own images), plain text becomes paragraphs, HTML goes through `HtmlSanitizer`, tags are lower-cased
   (≤10), the title comes from the question (or notes/answer), and `content_hash` is computed like an
   item's. Drafts and job counters are saved per chunk; at the end the drafts are saved as questions and the
   job is `COMPLETED` (or `FAILED` when every chunk failed). Token usage is logged per job; document text, prompts, answers
   and keys are never logged.
6. A restart marks jobs that were still running as `FAILED` ("The server restarted …").

- `ImportJobResponse`: `id`, `topicId`, `fileName`, `fileType`, `status`, `llmProvider`, `llmModel`,
  `totalChunks`, `processedChunks`, `failedChunks`, `percentComplete` (100 once finished), `inputTokens`,
  `outputTokens`, `errorMessage` (when `FAILED`), `candidates` (`total`, `open` = not saved yet, `approved` =
  saved as questions, `rejected`, `duplicates` = skipped because the topic had them), `createdAt`, `updatedAt`.
- `CandidateResponse`: `id`, `chunkIndex`, `status`, `itemType`, `title`, `questionHtml`, `answerHtml`,
  `notesHtml`, `difficulty`, `tags`, `imageIds`, `confidence` (the LLM's 0–1 estimate), `suggestedSubtopicPath`,
  `targetSubtopicId`, `createdItemId` (the saved question), `questionStatus` (the user's status of that question;
  `DONE` = ticked completed), and for open and `DUPLICATE` drafts `duplicateItemId` (the question of the topic
  with the same normalised question) or `duplicateOfCandidateId` (an earlier draft of the same import).
- `CandidateRequest`: `itemType` and `title` (≤300) required; `questionHtml`, `answerHtml`, `notesHtml`
  (sanitised), `difficulty`, `tags` (≤20, each ≤50), `subtopicPath` (≤500, `A > B`), `targetSubtopicId` (a subtopic of
  the import's topic; wins over `subtopicPath`). Only `PENDING`/`EDITED` candidates can be edited (`409` otherwise).
- `CandidateSelectionRequest`: `candidateIds` (≤1000) or `"all": true` (every open candidate). Ids of
  another import are `404`; an empty list without `all` is `400`; approved or rejected candidates are skipped.
- Approve, in document order: the target subtopic, else the subtopic path walked from the top level (matching
  names case-insensitively, creating missing subtopics), else a subtopic named after the file (`notes.docx` →
  `notes`). Items are created with `source = IMPORT` and `import_job_id`, and their images are linked; duplicates
  become `DUPLICATE`. `ApproveResponse`: `approvedCount` (questions created), `createdSubtopicCount`, `createdItemIds`, `job`.
  `RejectResponse`: `rejectedCount`, `job`. The job becomes `COMPLETED` when no candidate is open.
- Approve, reject and edit while the job is `UPLOADED`/`PARSING`/`EXTRACTING` are `409`.

Tables: `import_jobs`, `import_drafts`, `media_files`; saving writes `subtopics`, `questions`, `tags`,
`question_tags`.

## 12. LLM settings

| Method | Path | Body | Success |
|---|---|---|---|
| GET | `/api/v1/settings/llm` | | `200` `LlmSettingsResponse` |
| PUT | `/api/v1/settings/llm` | `LlmSettingsRequest` | `200` `LlmSettingsResponse` |
| GET | `/api/v1/settings/llm/usage` | | `200` `LlmUsageResponse[]`; admin only. From `ai_provider_usage`, one row per model (`provider`, `model`), overwritten each day. `lastFailure` is `DAY_LIMIT`, `BUSY` or `SETTINGS`, gone once the model answers |
| POST | `/api/v1/settings/llm/test` | `LlmSettingsRequest` (optional) | `200` `LlmConnectionTestResponse` |

- `LlmSettingsRequest`: `provider` (`ANTHROPIC`/`OPENAI`/`GROQ`/`OLLAMA`) and `model` (≤100) required, `baseUrl`
  (≤500; blank = provider default; must be `http(s)://host…` without user info, query or fragment, trailing
  `/` removed), `enabled` (default true; false makes new imports `409`). **API keys are never accepted or
  returned**; they come from `ANTHROPIC_API_KEY` / `OPENAI_API_KEY` / `GROQ_API_KEY` on the server.
- `LlmSettingsResponse`: `provider`, `model`, `baseUrl`, `enabled`, `saved` (false while the `app.llm`
  defaults apply), `providers` (each `provider`, `defaultModel`, `defaultBaseUrl`, `apiKeyRequired`,
  `apiKeyConfigured`).
- Test checks the body's (unsaved) settings, or the saved ones without a body, without generating text:
  Anthropic `GET /v1/models/{model}`, OpenAI `GET /v1/models/{model}`, Groq `GET /v1/models` (the model must be listed), Ollama `GET /api/tags` (the model must
  be pulled). `LlmConnectionTestResponse`: `ok`, `message` (the reason when not ok), `provider`, `model`.

**Providers** (`llm` package, Spring `RestClient`, no vendor SDKs; `LlmClientFactory` picks the client):

| Provider | Call | Notes |
|---|---|---|
| Anthropic (default) | `POST /v1/messages`, `anthropic-version: 2026-10-21` | Default model `claude-opus-5-5`; structured output (`output_config.format` = the JSON Schema), `output_config.effort` from `ANTHROPIC_EFFORT` (default `medium`). On models that support it, the server-side refusal fallback is on (`anthropic-beta: server-side-fallback-2026-07-01`, `fallbacks: "default"`). |
| OpenAI | `POST /v1/chat/completions` | `response_format` strict `json_schema`; default model `gpt-4o-mini` |
| Groq | `POST /openai/v1/chat/completions` (OpenAI-compatible) | Same request as OpenAI; default model `openai/gpt-oss-120b`. Free-tier sized: chunks of `GROQ_MAX_CHUNK_TOKENS` (1,500) and `max_completion_tokens` `GROQ_MAX_OUTPUT_TOKENS` (4,000). A `429` waits for `Retry-After` (≤60 s) and is sent again up to 3 times; a longer `Retry-After` fails at once. |
| Ollama | `POST /api/chat` (`stream: false`) | Local and free; the schema goes in `format`, `num_ctx` from `OLLAMA_CONTEXT_TOKENS` |

Connect timeout 10 s, read timeout `app.llm.timeout` (`LLM_TIMEOUT`, default 5 minutes), `max_tokens`
`app.llm.max-output-tokens` (16,000). Provider errors become short messages (`Anthropic rejected the API
key (HTTP 401): …`); response bodies are never logged.

Tables: `llm_settings`.

## 13. Catalog (shared tracks, topics and subtopics)

A shared, read-only-for-users library of what to study: tracks (for example *Full-Stack Java Developer*, *DevOps Engineer*, *Data Engineer*, *QA and Test Automation Engineer*,
*Python Developer*, *Angular Developer*, *React Developer*) hold topics (*Core Java*), which hold a subtopic tree
(*Collections › HashMap*). It holds subtopics and starter questions with answers. An empty catalog is filled at startup from
`src/main/resources/catalog/*.csv` (`app.catalog.seed-on-startup`, env `CATALOG_SEED_ON_STARTUP`); it runs once and
never when a track already exists, so files added later are loaded by uploading them through the admin import (it only adds what is missing, so uploading all of them again is safe). Tables: `catalog_tracks`, `catalog_topics`, `catalog_subtopics`, `catalog_questions` and
`topics.catalog_topic_id`. The seed files are `01`–`07` (subtopics) and `11`–`17` `*-questions.csv` (starter questions); the AI-drafted answers should be reviewed before relying on them.

| Method and path | What it does |
|---|---|
| `GET /api/v1/users/me` | `{id, displayName, admin}`; the UI shows the import-catalog button only to admins |
| `GET /api/v1/catalog/tracks` | Tracks with `topicCount`, by sort order |
| `GET /api/v1/catalog/tracks/{trackId}/topics` | Topics with `subtopicCount`, `questionCount` and `copiedTopicId` (id of the user's own topic when already added, else absent). `404` for an unknown track |
| `GET /api/v1/catalog/topics/{catalogTopicId}/subtopics` | Subtopic tree `[{id, name, children}]`. `404` for an unknown topic |
| `POST /api/v1/catalog/topics/{catalogTopicId}/enroll` | Creates the user's own topic (name, description, icon) with a copy of the whole subtopic tree and its starter questions (questions with `source` `CATALOG`, formatted as HTML); `201` with the topic (as in section 5). The copy is independent of later catalog changes. `409` when already added or when the user has a topic with that name; `404` for an unknown topic |
| `GET /api/v1/admin/catalog/visibility` | Admin only. Every track with its topics, hidden ones included: `[{id, name, visible, topics: [{id, name, visible, questionCount}]}]` |
| `PATCH /api/v1/admin/catalog/tracks/{trackId}` | Admin only. Body `{"visible": false}`; `204`. A hidden track leaves the catalog with its topics |
| `PATCH /api/v1/admin/catalog/topics/{catalogTopicId}` | Admin only. Body `{"visible": false}`; `204`. A hidden topic answers `404` to browse and enroll; copies users already made stay |
| `GET /api/v1/catalog/template.csv` | A sample catalog CSV (`catalog-template.csv`) |
| `POST /api/v1/admin/catalog/import` | Admin only (`403` otherwise). Multipart field `file`: CSV with columns `track`, `topic`, optional `subtopic_path` (levels separated by `>`) and optional `question`, `answer`, `difficulty` (a starter question under that subtopic: needs a `subtopic_path`; answers use blank lines for paragraphs, `- ` lists, `` `code` `` and ``` fences; repeated questions, ignoring case and spacing, are skipped); a header row, blank lines, a UTF-8 BOM, quoted cells and `,` `;` or tab delimiters are accepted; at most 20,000 rows. Adds what is missing, matching names ignoring case; never deletes rows or changes users' topics. The upload is the approval: everything added is visible at once, and a hidden role, topic or waiting subtopic the file names is shown. Columns after `difficulty` are ignored. Response `{rowsRead, tracksAdded, topicsAdded, subtopicsAdded, questionsAdded, rejectedRowCount, rejectedRows}`: rows without a track or topic, a question without a subtopic, a bad difficulty, or too-long text, are listed (first 20, `Line n: reason`) and skipped. `400` for an unreadable CSV (for example an unclosed quote) |
| `POST /api/v1/admin/catalog/documents/preview?part=n` | Admin only. Multipart field `file`: a `.docx` or `.pdf` up to 20 MB (a PDF gives its text only, without pictures or tables). Saves nothing. One AI call per part, more when the provider needs smaller pieces or an answer is cut off (each counted under "AI document import"); returns `{parts, items}`, so ask for parts `0` to `parts-1`. An item is `{topic, subtopic, newTopic, newSubtopic, roles, questionHtml, originalQuestionHtml, answerHtml, suggestedRole}`. `questionHtml` is the AI's clearer wording without the question's number, followed by the question's own code, tables and pictures; `originalQuestionHtml` is the document's wording, null when that was kept (no better wording, or a paragraph over 500 characters). Answers are the document's own (the AI returns paragraph numbers only). Pictures are `data:` URIs. An item with a null `topic` holds text not recognised as a question. `415` not a `.docx` or `.pdf`, `409` AI off or not set up, `424` provider failed, `429` limit reached |

Until login exists the current user is user 1, who is an admin (`users.is_admin`).

## 14. Explanations (AI, detailed answers, shared)

An AI-written, structured explanation of a question, kept **next to** the question's own answer (the answer is never
changed). It is **saved once and shared by all users**: it is found by the topic name and the question text
(ignoring case and spacing), so the same question in the same topic has one explanation. The AI is called **only
when nothing is saved** and only when someone opens that question in the app, never in bulk; free API keys stay
within their limits because calls run one at a time (a second user opening the same new question waits for the first
call and then reads its result). The learner's own answer is not sent to the AI.

It uses the provider and model saved on the Settings page (Groq, OpenAI, Anthropic or Ollama; the API key only ever
comes from the server's environment). The model returns JSON that the app draws as cards: `summary`, `analogy`,
`keyPoints`, `howItWorks` (steps), `example` (title, language, code, explanation), `realWorldExample` (title,
scenario, howItApplies), `commonMistakes`, `interviewTip`. It is plain text, never HTML, so nothing needs sanitising;
the app escapes it. Text is trimmed, lists are capped at 8 items and code at 4,000 characters; an unusable reply is
retried once with a correction. Table: `shared_explanations`.

| Method and path | What it does |
|---|---|
| `GET /api/v1/items/{questionId}/explanation` | The saved explanation `{questionId, content, provider, model, updatedAt}`; `404` when none is saved yet (also for an unknown question). Never calls the AI |
| `POST /api/v1/items/{questionId}/explanation` | Returns the saved explanation; only when there is none, writes one with the AI (up to a minute) and saves it for everyone. A saved explanation is served even when AI is off. `409` when AI is turned off in Settings or the provider's API key is not set, `424` when the provider failed or gave no usable answer (the message is safe to show), `404` for an unknown question |
| `DELETE /api/v1/items/{questionId}/explanation` | Admin only (`403` otherwise): removes the saved explanation so the next `POST` writes a new one. `204`, also when none was saved |

Prompts and answers are never logged.

### Pre-filling the catalog's explanations (admin, one-off)

So users find the catalog questions' explanations already saved instead of waiting for the AI, an admin can write the
missing ones once. It is never started by itself.

| Method and path | What it does |
|---|---|
| `POST /api/v1/admin/catalog/explanations/prefill` | Admin only (`403` otherwise). `202`: writes, in the background and one question at a time, the explanation of every catalog question that has none saved; a run in progress is just reported. Paced for a free API key (`app.explanation.prefill-pause`, default 4 s, and 30 s after a failure); stops at once when AI is off or the key is missing (`409` reason), and after `app.explanation.max-consecutive-failures` (default 5) failures in a row, usually a rate or daily limit. Saved ones are kept, so starting it again continues where it stopped |
| `GET /api/v1/admin/catalog/explanations/status` | Admin only. `{state, total, completed, failed, missing, questions, message}`: `state` is `IDLE`, `RUNNING`, `COMPLETED` or `FAILED` (see `message`); `missing` counts catalog questions without a saved explanation. Progress is in memory (lost on restart); saved explanations are not |

A pre-filled explanation is found by every user's copy of the question, because it is saved under the same key (topic
name + question text) that opening the copy looks up. A user who renamed the topic, or edited the question, simply
gets the AI call on first open. Environment variables: `EXPLANATION_PREFILL_PAUSE`, `EXPLANATION_PREFILL_FAILURE_PAUSE`,
`EXPLANATION_MAX_CONSECUTIVE_FAILURES`.

## 15. Lessons and prompts (AI, shared)

A lesson explains a subtopic, or a topic as a whole, to study before its questions. Like an explanation it is written
once, when a learner asks, and shared by all users: it is found by the catalog topic the learner's topic was copied from
(the topic's name when it is their own) and the subtopic names from the top down. Two roles never share a lesson. A saved lesson is served even when AI is off. Table: `shared_lessons`.

| Method and path | What it does |
|---|---|
| `GET /api/v1/topics/{topicId}/lesson?subtopicId=` | `{state, lesson, problem}`. `lesson` is the saved one, `{topicId, subtopicId, content, provider, model, updatedAt}`, or missing. Without `subtopicId`: the topic's. Never calls the AI |
| `POST /api/v1/topics/{topicId}/lesson?subtopicId=&rewrite=` | Starts writing in the background and answers `202` with the state; `200` when one is saved already. `rewrite=true` (admin only, `403` otherwise) writes it again; the saved one stays until the new one is there. `409` AI off or no key, `503` too many are waiting |

`state` is `NONE`, `WRITING` (ask again every few seconds), `READY` or `FAILED` (`problem` says why, for 30 minutes). The
writing goes on whatever the caller does; two run at once. A restart of the API ends them, and the state is `NONE` again.

`content.sections` is a list in reading order; each has a `title`, a `kind` (`TEXT`, `LIST`, `STEPS`, `TABLE`, `CODE`,
`DIAGRAM`), a `text` and the parts its kind uses. All of it is plain text. A diagram is a list of arrows between boxes
named by their text; the app places the boxes.

An admin can save lessons written outside the app, for topics and subtopics that still wait for approval too:

| Method and path | What it does |
|---|---|
| `GET /api/v1/admin/catalog/topics/{catalogTopicId}/lessons` | Admin only. The topic (`subtopicId` missing), then each subtopic: `{subtopicId, path, saved, model, updatedAt}` |
| `PUT /api/v1/admin/catalog/topics/{catalogTopicId}/lessons?subtopicId=` | Admin only. `{content: {sections}, provider, model}`: saves the lesson of the catalog subtopic, or of the topic, in place of the one there. `400` when no section is usable, `404` for an unknown topic or subtopic |

`scripts/role-content.py` uses them to fill a whole role (skill `.claude/skills/role-content`).

What the AI is told comes from two places. The prompt `SUBTOPIC_LESSON` in `ai_prompts` says what to cover and how, and an
admin changes it in the app. The answer's format (`LessonPrompt`) is added by the code and cannot be changed there, so no
prompt can break the page. For a topic from the catalog the code also names its role and asks for code in that role's
language; a topic of the user's own has no role. A changed prompt is used from the next call on; saved lessons stay until they are rewritten.

| Method and path | What it does |
|---|---|
| `GET /api/v1/admin/ai/prompts` | Admin only: every prompt `{key, name, description, content, updatedAt}` |
| `PUT /api/v1/admin/ai/prompts/{key}` | Admin only: `{content}`, 20 to 8000 characters; `404` for an unknown key |

A new prompt is a row added by a migration and a constant in `AiPromptService`.
