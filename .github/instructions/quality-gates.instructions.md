---
applyTo: "**/pom.xml,angular.json,package.json,playwright.config.ts,e2e/**,.github/workflows/*.yml"
---

<!-- Managed by dev-standards (stacks/common/instructions/quality-gates.instructions.md). Edit it in https://github.com/omkarchorghe16/dev-standards and run sync.sh; local edits are overwritten. -->

# Quality gates (all repositories)

- The pipeline fails on a test failure, on coverage below the repository's threshold, and on a failed smoke test. A
  gate is never turned off or lowered to make a change pass; add the missing test instead.
- Coverage thresholds are a ratchet: set a few points under the current value, and raise them in the same commit
  that adds tests. Java uses the JaCoCo `coverage-gate` execution (`mvn verify`); Angular uses `coverageThresholds` in
  `angular.json` (`npm run test:coverage`).
- Every user-facing application has a smoke test that opens each screen in a real browser with every backend call
  answered by the test, and fails on a script error or a console error. A new screen is added to the list in the same
  commit. Stub answers have the shape of the real ones, so a broken page is not hidden by an empty list.
- Besides opening each screen, a few flows click through the main paths (navigation, the main list or search, a save that
  closes a dialog) with the same stubs, and fail on any script or console error. A new main path gets a flow in the
  same commit.
- Smoke tests never need a database, a provider key or a running backend, so they run on every pull request.

## Dependencies and images

- Dependency updates are proposed by a tool (Dependabot or Renovate, weekly, grouped) and go through the same gates. Do not
  mix a version update with a feature in one commit.
- The pipeline fails on a known critical or high vulnerability with a fix, in what is shipped: packages and the container
  image. An accepted one has a reason and an end date in the repository.
- No framework, runtime or base image stays past its end of free support. The end dates are checked every quarter.
