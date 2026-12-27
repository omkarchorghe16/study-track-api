# Configuration


Local runs (IDE or `mvn spring-boot:run`) also read `KEY=value` lines from a git-ignored `.env` in the
project folder; real environment variables win. Put `ANTHROPIC_API_KEY` there and restart the API.

| Variable | Default | Purpose |
|---|---|---|
| `POSTGRES_URL` | `jdbc:postgresql://localhost:5432/study_track` | JDBC URL |
| `POSTGRES_USER` / `POSTGRES_PASSWORD` | `study_track` / `admin` | Database login (local only) |
| `SERVER_PORT` | `8084` | HTTP port |
| `DB_POOL_SIZE` | `5` | Most database connections one API instance opens (the Mac's PostgreSQL is shared) |
| `DISCUSSION_DAILY_LIMIT` | `30` | AI chat messages a user may send in 24 hours |
| `AI_DAILY_LIMIT` | `300` | AI calls a day, all features together; Admin → AI switches overrides it |
| `LOCAL_DB_PASSWORD` | none | Password of the database on this machine; used by `scripts/start-local.sh` and the Compose files instead of `POSTGRES_PASSWORD` |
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
| `LLM_PROVIDER` | `ANTHROPIC` | Default provider until a user saves settings (`ANTHROPIC`, `OPENAI`, `GROQ`, `OLLAMA`, `GEMINI`) |
| `LLM_FALLBACK_ORDER` | `GEMINI,GROQ,ANTHROPIC,OPENAI` | Providers every AI call tries in turn; one without a key is skipped; empty turns fallback off |
| `LLM_PAUSE_FAILED_PROVIDERS` | `true` | A model that fails (limit used up, unreachable, server or key error) is skipped: one minute when busy or unreachable, five when it did not answer in time, the rest of the day at its daily limit or with a wrong key |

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

Google Gemini: `GEMINI_API_KEY` in `.env`, then choose it on the Settings page. `GEMINI_MODEL` (default `gemini-3.6-flash`) and `GEMINI_BASE_URL` override the defaults. When that model fails or is at its free limit, `GEMINI_FALLBACK_MODELS` (default `gemini-3-flash-preview,gemini-3.5-flash-lite,gemini-3.1-flash-lite`) are asked in that order before the next provider, as Google limits each model on its own; `GEMINI_TIMEOUT` (`PT2M`) is the longest wait for one of them. Before adding a model, check that it is free on https://ai.google.dev/gemini-api/docs/pricing and that it answers: on 2026-12-26 `gemini-3.8-flash` was free but did not answer within a minute. It is used for imports, chat and writing catalog questions.

Caching: catalog tracks and subtopic trees are kept in memory (Caffeine) for 10 minutes and cleared by admin changes; catalog answers carry an ETag. `APP_CACHE_ENABLED=false` switches the memory cache off.

Rate limit: AI calls and file imports are limited to `APP_RATE_LIMIT_PER_MINUTE` (default 60) per client address; 0 switches it off. Past the limit the answer is 429 with `Retry-After`.

Errors are RFC 9457 `application/problem+json` with `message`, `details` and `timestamp`. Every response carries `X-Request-ID`, which also appears in the log lines. Metrics: `/actuator/prometheus` (our own are listed in [`architecture.md`](architecture.md)).

Quality gates in `mvn verify`: tests (the PostgreSQL migration test needs Docker and is skipped without it), 88% line coverage, SpotBugs with FindSecBugs (`spotbugs-exclude.xml`), architecture rules and the API contract snapshot.

Question bank import (Admin → Add questions): a JSON array of up to 500 objects with `track`, `topic`, `subtopic` (path with `>`), `type`, `difficulty`, `question`, `options`, `correctOption` (from 0), `answer`, `explanation`, `code`. The subtopic must exist; questions are published at once; a question already there is skipped.

Providers are also switched on or off in the app (Settings, AI providers; table `llm_provider_switches`). A switched-off
provider is never called, even when it is in `LLM_FALLBACK_ORDER`. Anthropic is off to begin with.

A model at its daily limit, or with a wrong key or name, is skipped for the rest of the day (`APP_TIME_ZONE`; Gemini's day ends at midnight Pacific time); a busy
one for a minute. The next one is asked. A restart, or saving the provider switches, tries it again. Each running copy of the API keeps its own list.
Refused, cut-off or invalid answers concern one prompt only and do not pause a provider.
