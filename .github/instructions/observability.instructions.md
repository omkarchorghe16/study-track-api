---
applyTo: "**"
---

<!-- Managed by dev-standards (stacks/common/instructions/observability.instructions.md). Edit it in https://github.com/omkarchorghe16/dev-standards and run sync.sh; local edits are overwritten. -->

# Observability (all repositories)

A feature is not done until you can see, without reading code, whether it works. Decide this while designing it and
say in the pull request what was added, or why nothing was needed (a text or layout change, for example).

## For every new or changed feature

1. **Name the failure.** Write down how the feature would fail for a user (errors, slowness, stale or missing data, a
   used-up provider quota) and which signal would show each one.
2. **Signals.** Use what the framework already records before adding code: request rate, errors and latency per
   endpoint, outbound calls per provider, runtime and database pool, logs with a request ID.
3. **Add a metric** only for what those cannot show: a scheduled or background job (last success, duration, failures),
   data age, a cache hit rate, AI calls, fallbacks and cost. Java uses Micrometer (`MeterRegistry`).
4. **Dashboard.** Add or update a panel for the new signal, in the same pull request when the dashboards are in the
   repository, otherwise in a linked pull request. Dashboards are committed files, never edited only in the tool's UI.
5. **Check the panel** shows data after exercising the feature.

## Rules for signals

- Tags and labels take a few fixed values: a route template, a provider host, a status. Never a user, ticker, request
  ID or full URL.
- No secrets or personal data in metric names, tags or panel queries. An outbound URL can hold a token.
- A dashboard answers a question, named in its title or a panel description. Rate, errors and latency come first.
- Add an alert only for something a person will act on.
- Clients without a metrics backend (mobile, browser) use what the server records about their calls, and report
  failures to the user. Do not add a third-party analytics or crash service without being asked.

`project.instructions.md` says where this application's metrics and dashboards live.
