---
applyTo: "**/*.{java,sql},**/pom.xml,**/application*.yml,**/Dockerfile"
---

<!-- Managed by dev-standards (stacks/java-spring/instructions/build-persistence-and-checks.instructions.md). Edit it in https://github.com/omkarchorghe16/dev-standards and run sync.sh; local edits are overwritten. -->

# Build, persistence, formatting and checks

## Persistence

- PostgreSQL with Flyway (`V<n>__<description>.sql`, never edit an applied one), `ddl-auto: validate`,
  `open-in-view: false`. H2 only for fast tests, with a Testcontainers test (tag `postgres`) that runs the real
  migrations so the two cannot drift.

## Formatting

- UTF-8, 4 spaces, about 120 columns, no wildcard imports except DTO holder classes, one top-level type per file.
- A class comment says what the class is for; other comments say why.

## Checks in `mvn verify`

- Tests, JaCoCo coverage gate, SpotBugs with FindSecBugs (medium and above; an accepted finding is as narrow as
  possible and has its reason above it in `spotbugs-exclude.xml`).
- ArchUnit `ArchitectureTest`: controllers do not use repositories, lower layers do not know controllers, no
  `@Transactional` on controllers or repositories, no field injection, no cycles between feature packages (freeze
  existing ones, then only shrink).

## Build and run

- Multi-stage `Dockerfile` (Maven build, Temurin 21 JRE); `docker compose up --build` needs no local Java.
- The final image runs as a user of its own (`USER`), not root. A Kubernetes deployment sets CPU and memory requests, a
  memory limit, readiness and liveness probes, `allowPrivilegeEscalation: false` and `runAsNonRoot: true`; the JVM takes its
  heap from the limit (`-XX:MaxRAMPercentage`).
- Services of one product use the same Spring Boot version, on a line that still gets free security fixes.
- A scheduled job is safe when two instances run (a database lock) or its project rules say that only one may run.
- Configuration comes from environment variables with development defaults in `application.yml`; expose only the
  `health` and `prometheus` actuator endpoints.
