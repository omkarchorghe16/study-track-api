# Roadmap and to-do

Proposals to discuss; nothing here is decided. Priority: **P0** before anyone else uses the app, **P1** next, **P2**
later. Size: S, M or L (relative).

## Pending now (updated 2026-12-24)

Where we stopped on 2026-12-24: everything is on `main` in both repositories and deployed to Docker (8088) and
Kubernetes (8091). To check or decide next:

- [ ] Add one role with a real AI provider from Admin, "Add roles"; so far only tests with a fake one have run it.
- [ ] Should picked roles also change the order of Practice and due questions? Today they order roles and topics.
- [ ] Resume drafting questions (about 298 subtopics empty). Anthropic is off, so it uses free providers only.

Content:

- [ ] Questions for empty subtopics of the older roles. About 300 of 387 were still empty when last checked; a Groq
      run fills them in parts, as the free limit allows.

To decide:

- [ ] Search: also show catalog topics not added yet, with "Add".
- [ ] Admin → Subtopics & questions no longer lists questions, so one question cannot be edited, hidden or deleted
      there. Bring that back behind a click?
- [ ] Dashboard: the role picker now shows every time. Keep it there, collapse it or move it down?

Done on 2026-12-24:

- [x] One database: Docker and Kubernetes use the Mac's PostgreSQL; their own copies are deleted.
- [x] Pick several roles on the dashboard; saved per user, shown first, their topics listed first.
- [x] AI providers can be switched on or off in Settings; Anthropic (paid) is off.
- [x] Roles have a department; "Add roles" offers the listed roles by department. How to use departments: to decide.
- [x] Every AI call falls back: Gemini, Groq, Anthropic, OpenAI.
- [x] Admin: menu across the top, roles collapse when fully approved, Role and Topic pickers, question counts only.
- [x] Catalog: "+" adds a topic; the subtopic preview is gone.
- [x] Dashboard: the role picker is always shown.
- [x] Admin → Architecture: content flow, business rules, system and AI call diagrams.
- [x] Admin → Roles and topics: "Add roles" (AI suggests roles and writes their topics), newest role first, and an
      "Approve" button after ticking. Built; not yet deployed.

Upkeep:

- [x] Dependency updates from Dependabot, Spring Boot 4 and Jackson 3 included (2026-12-24).
- [ ] Quill 2.0.3 has a low-severity XSS advisory in its HTML export with no fixed release; saved HTML is sanitised.
- [ ] Turn on Dependabot alerts in both repositories (GitHub settings).
- [ ] Local PostgreSQL accepts connections without checking the password (`trust` in pg_hba.conf). Changing it also
      affects the other apps on that server.
- [ ] Local PostgreSQL has run out of connections once (limit 100, shared with other apps).
- [ ] Schedule backups.
- [ ] Mock interview across several topics of a role.

## Technical review (2026-12-26)

Both applications, the shared standards and the docs were compared with the code. Done since:

- [x] Security headers on every page and file, a `Content-Security-Policy` on the app's page, and a CI check of both.
- [x] One source for "is this person an admin" (`AdminAccessService`) and a guard on the admin pages.
- [x] Unit tests for the topic, catalog, settings, dashboard and import pages, the AI explanation and reading aloud; higher
      coverage thresholds.
- [x] Metrics and dashboard panels for AI calls, paused providers and background jobs.
- [x] The same Node.js (26) in CI and in the Docker image.
- [x] Large pages split: templates and styles in their own files, a store for the topic page. Form fields are signals.
- [x] The Angular app's calls and models are compared with `docs/openapi.json` (`npm run check:contract` there). DTO names
      are unique, checked by `ArchitectureTest`: two pairs shared a name, so the contract described only one of each.
- [x] No zone.js; unused packages and `ComingSoonComponent` removed.
- [x] Messages for learners when the server is away; a stronger docs check; documents, notes and practice offline.
- [x] Global styles in one file per area. Found on the way: text size "Larger" made text smaller, and question titles on
      the topic page could not be read on a phone. Both fixed.
- [x] The topic page links to writing a question of your own ("Add question", `/items/new`).

Open:

- [ ] Once there is a login, signing out must empty what the browser kept for offline reading.

## Users and progress (asked for on 2026-12-23)

Content (topics, questions, answers) is the same for everyone; progress belongs to the signed-in user. Progress,
practice, notes and goals are already stored with a `user_id`, and the API takes it from one place (`CurrentUser`),
which today always answers user 1.

- [ ] Registration and login, as a separate API or in this one (L). To be decided.
- [ ] A row in `users` for each person, with role, and last sign-in (S, with login).
- [ ] Roles that give or restrict access (M, with login).
- [ ] Share content instead of copying it: "Add" copies a catalog topic into the user's own rows today, so later
      corrections do not reach them. Store progress against the shared question (L).

## Study features (agreed, built in this order)

- [x] 1. Subtopic study page: one question at a time (M). Done.
- [x] 2. Easy, medium and hard progress; search inside a topic; saved questions (S). Done.
- [x] 3. Discuss with AI: follow-up questions, saved chats, daily limit (M). Done. There is no login (see Long term).
- [x] 4. Practice test with a timer, score and history (M). Done. AI grading is not included.
- [x] 5. Weak areas, study goal and daily plan (M). Done.

## Look and ease of use

- [x] Sidebar layout and four themes, Midnight by default. Done.
- [x] Jump to anything (Ctrl/⌘ K), focus mode, study timer, loading placeholders, text size and reading width. Done.
- [x] Install as an app, 12-week activity calendar, practice score trend, notes page with export. Done.
- [x] Offline reading (M). The built app (not `ng serve`) keeps what was already read.

## P0: identity and safety

- [ ] Roles (M): learner, content editor, admin. Today it is one `is_admin` flag.
- [x] Rate limits and a daily limit on AI calls (M). One limit for the app; per user needs login.
- [ ] Real secrets (S): the database password is `admin`; keys sit in env files.
- [x] Database and image backups with a tested restore (S). Run by hand; nothing is scheduled. See `docs/backup.md`.

## P1: content

- [ ] Question coverage (L). Every topic has easy, medium and hard questions, but not every subtopic. Target one of each
      per leaf subtopic (about 750 subtopics).
- [x] Review AI-drafted answers (M): dropped on 2026-12-23; questions were published at once. Since 2026-12-24 AI-written questions wait for approval again.
- [x] Hide and delete catalog subtopics on the Admin page (M). Single questions: removed from the page on 2026-12-24.
- [x] Offer new catalog questions to people who already added the topic (M). On request; edits do not flow.
- [ ] Catalog difficulty filter and per-topic counts of easy, medium, hard (S). Search and Saved filter by difficulty and kind.
- [x] "Report a wrong answer" on a question (S).

## P1: learning features

- [x] Practice and mock-interview mode: difficulty and count; timed; score history (M). One topic at a time.
- [x] AI grading of a typed answer (M). Feedback only; you still mark yourself.
- [x] Better spaced repetition, SM-2 style (M).
- [x] Weak-subtopic report and study plan with a target date (M).
- [x] Code and multiple-choice questions (M).
- [x] Changing the options of a multiple choice question (S).

## P1: admin toggles

Done: show or hide catalog tracks and topics.

- [x] Feature switches for the AI features (M). Removed on 2026-12-27 with the shared daily limit, as the user does not need them.
- [ ] Switches for imports without AI, read-aloud and catalog (S).
- [x] Hide single subtopics or questions (S).
- [x] Per-topic switches, AI on or off (S). Removed on 2026-12-27.
- [ ] User management and an audit log of admin changes (M, needs login).

## P1: quality and operations

- [x] Browser smoke tests for every screen (M).
- [x] Coverage gate (S).
- [x] Dependency and image scanning (S).
- [ ] Delete-merged-branches workflow (S).
- [x] Spring Boot 4 (M).
- [x] Tests on real PostgreSQL with Testcontainers for migrations (M).
- [x] Metrics and a dashboard, with its own Prometheus and Grafana (`observability/`) (M).
- [ ] Logs, alerts and the existing Folio Grafana (M).
- [x] Versioned images published from CI, started by hand (M).
- [ ] Deploy from CI: needs a cluster CI can reach (M).

## P2: enterprise

- [ ] Organisations and teams with their own catalog and assignments (L).
- [ ] Single sign-on (OIDC or SAML) and user provisioning (L).
- [ ] Manager reports on team progress (M).
- [ ] Privacy: export and delete a user's data, retention rules (M).
- [ ] Accessibility audit (WCAG 2.2 AA) and translations (M).
- [ ] Cloud deployment: managed database, object storage for images, TLS, a domain (L).
- [ ] Installable mobile app (PWA) or iOS app (L).

## Questions to decide

1. Only for you, for a small group, or a product for companies?
2. Who reviews AI-written content?
3. Stay on free AI keys, or set a budget?

## Agreed next (in this order)

- [x] 1. Question bank: types and Gemini (L). Built; approval of drafts was dropped. Filling is tracked above.
- [x] 2. Caching with Caffeine for the catalog, plus browser caching (S). Done.
- [x] 3. Folio Pro's approach in the API: standard errors, request logging, metrics, rate limits, architecture and coverage checks, PostgreSQL migration test, API snapshot (M).
- [x] 4. Folio Pro's approach in Angular: shared UI components, HTTP interceptor, lint and format, browser tests (M).
- [x] 5. Easier to use: role picker on first visit, Today list, layered answers, auto-scored multiple choice and mock interview, filters, chat follow-ups (L).
  - [x] Role picker on a first visit ("Who are you?") that adds that role's topics.
  - [x] Dashboard "Today" list.
  - [x] Short answer first, then "explain more" and the example.
  - [x] Multiple choice scored automatically (flashcards, subtopic study and practice tests).
  - [x] A mock interview mode (one topic; 2 minutes per question; review and score at the end).
  - [ ] Mock interview across several topics of a role.
  - [x] Filter by type and difficulty in Search and Saved.
  - [x] Suggested follow-up questions in the AI chat.

## Asked for on 2026-12-22

- [x] More roles: Software Architect, Engineering Manager, Scrum Master, Product Owner, Business Analyst,
      Project Manager, Security Engineer, Mobile Developer (288 questions, published).
- [ ] More questions at every level for the older roles (about half their subtopics have none).
- [x] Import question banks written outside the app (JSON, as drafts), with a ready-made prompt.

## Long term (lowest priority)

- [ ] Login and registration (L). Not wanted for now; possibly as a separate API, to be decided then. Until then everyone
  is user 1, an admin, so do not expose the app beyond your own machine.
- [ ] iOS mobile app (L). After the web app and its requirements are complete.
