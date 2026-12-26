---
applyTo: "**/*.java,**/application*.yml"
---

<!-- Managed by dev-standards (stacks/java-spring/instructions/api-contract-and-resilience.instructions.md). Edit it in https://github.com/omkarchorghe16/dev-standards and run sync.sh; local edits are overwritten. -->

# API contract, security and resilience

## Contract

- Paths of a new service are `/api/v1/<plural-resource>`, kebab-case. A service that started without the version keeps its
  paths (its project rules say so); do not mix both in one service. Public API changes keep old members until no client
  reads them.
- A list that can grow without a limit takes `page` and `size` with a maximum size.
- One error body everywhere, filters included: RFC 9457 `application/problem+json` from one `Problems.of(status,
  message, details)` helper with `message`, `details` (field to message) and `timestamp`. One
  `@RestControllerAdvice`; only unknown exceptions are 500; unknown paths 404, wrong methods 405.
- Request and response types are records, grouped per feature (`<Feature>Dtos`). Controllers never return entities.
  `spring.jackson.default-property-inclusion: non_null`.
- A request filter takes or makes `X-Request-ID`, puts it in the MDC and the response, and logs each request once.
- Commit the OpenAPI snapshot and the generated API reference; a test fails when they drift.

## Security

- Access tokens are short-lived signed JWTs (RS256) checked against the issuer's public keys; refresh tokens are
  stored only as hashes. Passwords are BCrypt. Never trust a user ID from the client: check it against the token and
  check ownership on lookups by another key.
- Sign-in and recovery failures do not reveal whether an account exists. Secure defaults in deployment (anonymous
  access off); CORS lists exact origins.
- Reject line breaks and control characters in paths and parameters. Never log client addresses, emails or tokens.

## Caching, limits and providers

- Caffeine, configured in one `CacheConfig`: plain records only, never entities or per-user data; every writer evicts
  after commit; a time to live and a size limit; statistics on.
- Rate limit (Bucket4j) public POSTs and expensive calls, per account and per address: 429 with `Retry-After` and the
  standard problem body.
- Outbound calls go through one `RestClient` factory with timeouts, call logging with redaction and a Resilience4j
  circuit breaker per host. Retry only a GET, once, after a connection failure or 502/503/504; never after a 429.
  A quota pause is visible: why and until when.
