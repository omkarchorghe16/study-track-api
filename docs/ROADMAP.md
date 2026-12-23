# Roadmap and to-do

Proposals to discuss; nothing here is decided. Priority: **P0** before anyone else uses the app, **P1** next, **P2**
later. Size: S, M or L (relative).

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
- [ ] Offline reading (M).

## P0: identity and safety

- [ ] Roles (M): learner, content editor, admin. Today it is one `is_admin` flag.
- [ ] Rate limits and daily budgets on AI calls (M), per user.
- [ ] Real secrets (S): the database password is `admin`; keys sit in env files.
- [ ] Database and image backups with a tested restore (S).

## P1: content

- [ ] Question coverage (L). Every topic has easy, medium and hard questions, but not every subtopic. Target one of each
      per leaf subtopic (about 750 subtopics).
- [ ] Review AI-drafted answers (M): add a status (draft, reviewed, published) and show only published ones.
- [ ] Edit, hide and delete catalog questions and subtopics on the Admin page (M). Import only adds.
- [ ] Offer new catalog questions to people who already added the topic (M). Copies never update today.
- [ ] Catalog difficulty filter and per-topic counts of easy, medium, hard (S).
- [ ] "Report a wrong answer" on a question (S).

## P1: learning features

- [ ] Practice and mock-interview mode: pick topics, difficulty and count; timed; score history (M).
- [ ] AI grading of a typed answer (M).
- [ ] Better spaced repetition (SM-2 or FSRS) (M).
- [ ] Weak-subtopic report and study plan with a target date (M).
- [ ] Code questions with syntax highlighting, and multiple-choice questions (M).

## P1: admin toggles

Done: show or hide catalog tracks and topics.

- [ ] Feature switches: AI explanations, imports, read-aloud, catalog (M).
- [ ] Hide single subtopics or questions (S).
- [ ] Per-topic switches, for example AI on or off (S).
- [ ] User management and an audit log of admin changes (M, needs login).

## P1: quality and operations

- [ ] Browser smoke tests for every screen (M, required by the shared quality-gates rule).
- [ ] Coverage gate, dependency and image scanning, delete-merged-branches workflow (S).
- [ ] Tests on real PostgreSQL with Testcontainers, so search and migrations are covered (M).
- [ ] Metrics, dashboards and logs in the existing Folio Grafana (M).
- [ ] Deploy from CI and versioned images (M).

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

- [ ] 1. Question bank: types, drafts and approval, Gemini; fill Core Java first (L). Built; drafts waiting for review.
- [x] 2. Caching with Caffeine for the catalog, plus browser caching (S). Done.
- [x] 3. Folio Pro's approach in the API: standard errors, request logging, metrics, rate limits, architecture and coverage checks, PostgreSQL migration test, API snapshot (M).
- [x] 4. Folio Pro's approach in Angular: shared UI components, HTTP interceptor, lint and format, browser tests (M).
- [ ] 5. Easier to use: role picker on first visit, Today list, layered answers, auto-scored multiple choice and mock interview, filters, chat follow-ups (L).
  - [x] Role picker on a first visit ("Who are you?") that adds that role's topics.
  - [x] Dashboard "Today" list.
  - [x] Short answer first, then "explain more" and the example.
  - [x] Multiple choice scored automatically (flashcards, subtopic study and practice tests).
  - [ ] A mock interview mode.
  - [ ] Filter by type and difficulty in Search and Saved.
  - [ ] Suggested follow-up questions in the AI chat.

## Asked for on 2026-12-22

- [x] More roles: Software Architect, Engineering Manager, Scrum Master, Product Owner, Business Analyst,
      Project Manager, Security Engineer, Mobile Developer (288 questions, waiting for approval).
- [ ] More questions at every level for the older roles (about half their subtopics have none).
- [x] Import question banks written outside the app (JSON, as drafts), with a ready-made prompt.

## Long term (lowest priority)

- [ ] Login and registration (L). Not wanted for now; possibly as a separate API, to be decided then. Until then everyone
  is user 1, an admin, so do not expose the app beyond your own machine.
- [ ] iOS mobile app (L). After the web app and its requirements are complete.
