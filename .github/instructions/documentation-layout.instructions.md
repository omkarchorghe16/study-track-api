---
applyTo: "**/*.md,docs/**,scripts/check-docs.sh,.github/workflows/*.yml"
---

<!-- Managed by dev-standards (stacks/common/instructions/documentation-layout.instructions.md). Edit it in https://github.com/omkarchorghe16/dev-standards and run sync.sh; local edits are overwritten. -->

# Documentation layout (all repositories)

Documentation is split so a person or an AI assistant reads one small file, not one huge README.

- `README.md` is short: what the repository is, a quick-start table of commands and URLs, a table of the docs below,
  known gaps. Detail goes in `docs/`.
- `docs/INDEX.md` says which file answers which question and which file to update for which kind of change.
- `docs/code-map.md` maps each screen (UI) or controller (service) to its files, services, endpoints or tables, and each
  schema migration to its purpose. A new or moved route, service, endpoint, controller, table or migration changes it in
  the same commit.
- `docs/architecture.md` is for someone new to the system: a system diagram, the technologies, the layers or feature
  dependencies, the main flows, and the decisions with their reasons. Diagrams are Mermaid blocks, which GitHub draws and
  a pull request can compare; no image files. Draw what the code does today, and keep plans in the roadmap. A changed
  layer, technology or main flow changes it in the same commit.
- One topic per file under `docs/` (screens, endpoints, configuration, running and deploying, logging, architecture and
  decisions). Keep a file under about 400 lines; split it when it grows.
- `scripts/check-docs.sh` (run by the pipeline first) fails when the code map misses a route, service, controller or
  migration, when a relative link is broken, and on a pull request when such code changed without the code map.
- `CLAUDE.md` is an index of pointers (read `docs/INDEX.md`, run the skill, commands), not a copy of the docs.
