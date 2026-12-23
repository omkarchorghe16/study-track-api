# Documentation index

Open the one file that answers your question.

| Question | File |
|---|---|
| Where is the code for X, and what does it store? | [`code-map.md`](code-map.md) |
| Every endpoint, database tables, errors, subjects to stats | [`API_ENDPOINTS.md`](API_ENDPOINTS.md) |
| Imports, LLM settings, catalog, explanations | [`API_ENDPOINTS_IMPORTS_AND_AI.md`](API_ENDPOINTS_IMPORTS_AND_AI.md) |
| Environment variables | [`configuration.md`](configuration.md) |
| How do I run, deploy and test it? | [`running-and-deploying.md`](running-and-deploying.md) |
| Phases, original design, later ideas | [`BUILD_PLAN.md`](BUILD_PLAN.md) |
| What could come next? | [`ROADMAP.md`](ROADMAP.md) |
| What rules must code follow? | `.github/instructions/*.instructions.md` and `.github/skills/*/SKILL.md` |

## Keeping them current

| Change | Update |
|---|---|
| Controller, table or migration added, moved or removed | `code-map.md` |
| Endpoint contract | the matching `API_ENDPOINTS*.md` and the Postman collection |
| Environment variable | `configuration.md` |
| Commands, URLs, ports | `../README.md` and `running-and-deploying.md` |

`bash scripts/check-docs.sh` checks the code map and the links.
