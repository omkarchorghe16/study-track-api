# Architecture and decisions

How the API is built and why. The Angular side is in `study-track-ui`, `docs/architecture.md`. Classes, tables and
migrations are listed in [`code-map.md`](code-map.md), settings in [`configuration.md`](configuration.md).

## The system

```mermaid
flowchart LR
  browser([Browser]) --> ui[nginx and the Angular app]
  ui -->|/api/v1| api[study-track-api<br/>Java 21, Spring Boot 4]
  api --> db[(PostgreSQL<br/>one database: study_track)]
  api --> media[/Media folder/]
  api --> providers[Gemini, Groq,<br/>Anthropic, OpenAI, Ollama]
  prometheus[Prometheus and Grafana<br/>optional] -->|/actuator/prometheus| api
```

| Where it runs | App | API | Data |
|---|---|---|---|
| Local | 4201 | 8084 | PostgreSQL on the Mac |
| Docker (`compose.stack.yaml`) | 8088 | 8093 | the same database |
| Kubernetes (`dev`, Docker Desktop) | 8091 | through the app | the same database |

## Technologies

| Area | Choice |
|---|---|
| Web and data | Spring Boot 4 (MVC, Data JPA, Validation, Actuator), Jackson 3 |
| Database | PostgreSQL, Flyway; H2 in fast tests, Testcontainers for the migrations |
| Cache and limits | Caffeine, Bucket4j |
| Documents | mammoth (Word), PDFBox (PDF), LibreOffice (old `.doc`), jsoup (HTML cleaning) |
| AI | Spring `RestClient` per provider, no vendor SDK |
| API contract | springdoc OpenAPI with a committed snapshot |
| Checks | JUnit, ArchUnit, JaCoCo (88% of lines), SpotBugs with FindSecBugs, Trivy |

## A request

```mermaid
flowchart LR
  request([Request]) --> log[RequestLoggingFilter<br/>X-Request-ID, one log line]
  log --> limit[RateLimitFilter<br/>AI calls and imports only]
  limit --> controller[Controller<br/>HTTP, validation]
  controller --> service[Service<br/>rules, transaction]
  service --> repository[Repository]
  repository --> db[(PostgreSQL)]
  service --> client[Provider client]
  limit -.->|429| problem[Problem JSON<br/>RFC 9457]
  controller -.->|error| problem
```

Services take the user from `CurrentUser`, which always answers user 1 until there is a login. A record of another user
is a 404. The AI is called outside any transaction.

## Features and what they use

One package per feature. An arrow means "uses"; arrows that follow from others are left out, and so are `config`, `user`
and `content`, which many features use. There are no cycles, and `ArchitectureTest` keeps it that way.

```mermaid
flowchart TD
  document --> catalog
  explanation --> catalog
  lesson --> catalog
  lesson --> item
  lesson --> llm
  lesson --> ai
  catalog --> importer
  importer --> item
  importer --> llm
  discussion --> item
  discussion --> llm
  grading --> practice
  grading --> llm
  practice --> item
  stats --> progress
  progress --> item
  search --> item
  report --> item
  item --> subtopic
  item --> media
  subtopic --> topic
```

`note`, `goal` and `status` stand alone.

## Data

```mermaid
erDiagram
  CATALOG_TRACKS ||--o{ CATALOG_TOPICS : "role has"
  CATALOG_TOPICS ||--o{ CATALOG_SUBTOPICS : has
  CATALOG_SUBTOPICS ||--o{ CATALOG_QUESTIONS : has
  CATALOG_TOPICS |o--o{ TOPICS : "copied to"
  USERS ||--o{ TOPICS : owns
  TOPICS ||--o{ SUBTOPICS : has
  SUBTOPICS ||--o{ QUESTIONS : has
  QUESTIONS ||--o{ QUESTION_PROGRESS : "status, next review"
  QUESTIONS ||--o{ QUESTION_ANSWERS : "every answer"
  QUESTIONS ||--o{ FLASHCARD_REVIEWS : reviews
  TOPICS ||--o{ PRACTICE_ATTEMPTS : tested
  PRACTICE_ATTEMPTS ||--o{ PRACTICE_ANSWERS : has
  USERS ||--o{ DOCUMENTS : uploads
  USERS ||--o{ USER_NOTES : writes
```

The main tables only. The catalog is shared; everything else has a `user_id`, directly or through its parent. A role is
a row in `catalog_tracks`, and each role has its own topics even when names repeat. Explanations (`shared_explanations`)
are found by topic name and question text, so all copies of a question share one. Lessons (`shared_lessons`), the AI's
explanation of a topic or subtopic, are shared by the catalog topic a topic was copied from and the subtopic names, so two roles never share one; a topic
of the user's own goes by its name (`LessonKeys`). Prompts an admin can change are
in `ai_prompts`, one row per use; the answer's format stays in the code, because the app has to draw it.
A lesson is written in the background (`LessonService`, two at a time): the request only starts it and the app asks for its
state, so a learner can leave the page. What is being written is kept in memory; a restart ends it.
An admin can also save a lesson written outside the app (`CatalogLessonService`); `scripts/role-content.py` does that for a
whole role, with its questions.

## How content reaches a learner

```mermaid
flowchart LR
  ai[AI writes roles, topics,<br/>subtopics, questions] --> waiting
  doc[Questions read from<br/>a Word or PDF file] --> waiting
  waiting[Waiting<br/>hidden, DRAFT] --> admin{Admin}
  admin -->|approve| live
  admin -->|delete| gone[Removed]
  csv[Admin imports CSV,<br/>Excel, JSON, pasted notes] --> live
  hand[Admin adds a topic,<br/>types a question] --> live
  live[Shared catalog<br/>visible, PUBLISHED] -->|learner presses +| copy[Learner's own copy]
```

Roles and topics wait by being hidden (`visible`), subtopics by a pending mark, questions by the status `DRAFT`.

## An AI call

```mermaid
flowchart TD
  ask[A feature needs the AI] --> on{Switched on<br/>in Settings?}
  on -->|no| e409[409, with a message]
  on -->|yes| next[Next model: every free Gemini<br/>model, then Groq, Anthropic, OpenAI]
  next --> usable{Has a key, switched on,<br/>not paused?}
  usable -->|no| more{Another one left?}
  usable -->|yes| asked[Ask it]
  asked -->|answer| save[Check and save]
  asked -->|failed| more
  more -->|yes| next
  more -->|no| e424[Error, with a safe message]
```

`FallbackLlmClient` goes through the models, all of
Gemini's before Groq, as each has its own free limit. A busy or unreachable model is paused for a minute, one that did not
answer in time for five; one at its daily limit, or with a wrong key or name, for the day. A prompt that a model refuses or
cannot finish goes to the next provider. This is
in memory, so a restart tries it again. A bad answer to one prompt does not pause it. When all fail, the error says what
happened with each. Reading a document sends smaller pieces when Groq is next, and halves a piece whose answer was cut
off or unusable (at most three times).

`LlmUsage` counts what each model was asked today for the Settings page, in one database row per model that each new day overwrites. Groq sends its daily request limit
and what is left with every answer; Gemini names its limit only in the answer that says it is reached.

## Metrics of our own

Read at `/actuator/prometheus` and drawn on the Grafana dashboard. No tag holds a prompt, an answer or a name.

| Metric | Tags | Says |
|---|---|---|
| `ai.calls` (timer) | `provider`, `model`, `result`: success or the reason it failed | Calls, failures, fallbacks and time per provider |
| `ai.provider.paused` (gauge) | `provider` | 1 while all models of the provider are paused |
| `study.jobs` (timer) | `kind`: import, role_writing, explanation_prefill, lesson; `result`: completed, failed, stopped | Background jobs and how long they take |

## Decisions

| Decision | Why |
|---|---|
| One database for every way of running | Data is in one place and can be checked in pgAdmin |
| Adding a topic copies it | The learner's progress and edits are safe from catalog changes; the cost is that corrections do not reach copies |
| Every role has its own topics | Someone preparing for one role finds everything under it |
| AI content waits for approval | It can be wrong |
| Explanations are written once, on demand | The owner uses free AI keys |
| Providers behind one `LlmClient` interface | Falling back needs no change in the features |
| One API replica | The media volume, provider pauses and running jobs belong to one process |
| No login yet | One person uses it on one machine; see [`ROADMAP.md`](ROADMAP.md) before that changes |

## Before more than one user or replica

- Login and roles; everyone is an admin today.
- Media in shared storage, and jobs, pauses, caches and rate limits outside one process's memory.
- An alert when every AI provider is paused; the dashboard shows it, nobody is told.
