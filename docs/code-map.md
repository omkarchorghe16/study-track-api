# Code map

Keep this file in step with the code: when a controller, endpoint, table or migration is added, moved or removed, change
it here in the same commit (`scripts/check-docs.sh` checks controllers and migrations). Packages are under
`com.studytrack.api`, endpoints under `/api/v1`, tables in the `study_track` schema.

## Controllers

| Controller | Package | Endpoints | Tables |
|---|---|---|---|
| `NoteController` | `note` | `/notes` | user_notes |
| `DocumentController` | `document` | `/documents` | documents, document_contents, document_topics |
| `CatalogAdminController` | `catalog` | `/admin/catalog/import`, `/documents/preview`, `/visibility`, `/tracks/{id}`, `/topics/{id}`, `/tracks/approve`, `/topics/approve` | catalog_* |
| `StudyGoalController` | `goal` | `/study-goal` | study_goals |
| `CatalogDraftController` | `catalog` | `/admin/catalog/.../drafts`, `/coverage` | catalog_questions, catalog_subtopics |
| `QuestionBankController` | `catalog` | `/admin/catalog/questions/import`, `/admin/catalog/topics/{id}/import-prompt` | catalog_questions |
| `CatalogRoleController` | `catalog` | `/admin/catalog/roles` | catalog_* |
| `CatalogWritingController` | `catalog` | `/admin/catalog/writing` | catalog_* |
| `CatalogContentController` | `catalog` | `/admin/catalog/.../content`, `/subtopics`, `/questions`, `/drafts/pending`, `/drafts/approve-all`, `/catalog/sync` | catalog_* |
| `AiPromptController` | `ai` | `/admin/ai/prompts` | ai_prompts |
| `GradingController` | `grading` | `/items/{id}/grade` | none |
| `ReportController` | `report` | `/items/{id}/reports`, `/admin/reports` | question_reports |
| `PracticeController` | `practice` | `/practice`, `/practice/{id}`, `/answers/{itemId}`, `/finish` | practice_attempts, practice_answers |
| `DiscussionController` | `discussion` | `/discussions`, `/discussions/messages/{id}/notes` | discussion_messages |
| `CatalogController` | `catalog` | `/catalog/*` | catalog_*, topics, subtopics, questions |
| `CatalogExplanationController` | `explanation` | `/admin/catalog/explanations/*` | shared_explanations, catalog_questions |
| `ExplanationController` | `explanation` | `/items/{id}/explanation` | shared_explanations |
| `LessonController` | `lesson` | `/topics/{id}/lesson` | shared_lessons, ai_prompts |
| `CatalogLessonController` | `lesson` | `/admin/catalog/topics/{id}/lessons` | shared_lessons, catalog_subtopics |
| `ImportController` | `importer` | `/imports/*` | import_jobs, import_drafts, media_files |
| `ItemController` | `item` | `/items`, `/subtopics/{id}/items`, `/topics/{id}/items` | questions, tags, question_tags |
| `LlmSettingsController` | `llm` | `/settings/llm`, `/settings/llm/providers`, `/settings/llm/usage` | llm_settings, llm_provider_switches, ai_provider_usage |
| `MediaController` | `media` | `/media` | media_files |
| `ProgressController` | `progress` | `/items/{id}/progress`, `/reviews`, `/sessions` | question_progress, question_answers, flashcard_reviews, resume_points |
| `SearchController` | `search` | `/items/search` | questions |
| `StatsController` | `stats` | `/stats/overview` | read only, through other services |
| `StatusController` | `status` | `/status` | users |
| `TopicController` | `topic` | `/topics` | topics |
| `SubtopicController` | `subtopic` | `/subtopics`, `/topics/{id}/subtopics` | subtopics |
| `UserController` | `user` | `/users/me` | users |

Each package holds its service, repository, entity and DTO classes. Without a controller: `llm` also holds the provider
clients, `content` the HTML sanitiser and CSV splitter, `config` and `exception` the shared code.

## Migrations (`src/main/resources/db/migration`)

| Migration | Purpose |
|---|---|
| `V1__create_users.sql` | Users, seeds user 1 |
| `V2__create_subjects_topics.sql` | Topics and subtopic tree |
| `V3__create_items.sql` | Items and tags |
| `V4__create_media.sql` | Uploaded media |
| `V5__create_progress.sql` | Progress, reviews, resume point |
| `V6__create_import.sql` | Import jobs and candidates |
| `V7__create_llm_settings.sql` | LLM settings |
| `V8__add_item_search.sql` | Full-text search |
| `V9__add_groq_provider.sql` | Groq provider |
| `V10__move_to_study_track_schema.sql` | Move tables to the `study_track` schema and rename them |
| `V11__allow_csv_imports.sql` | CSV imports |
| `V12__link_questions_to_subject_and_user.sql` | Topic and user on questions |
| `V13__import_drafts_duplicate_status.sql` | `DUPLICATE` draft status |
| `V14__create_catalog.sql` | Shared catalog and admin flag |
| `V15__create_catalog_questions.sql` | Catalog starter questions |
| `V16__create_question_explanations.sql` | Per-user explanations (replaced by V17) |
| `V17__share_explanations.sql` | Shared explanations |
| `V18__add_catalog_visibility.sql` | `visible` flag on catalog tracks and topics |
| `V19__rename_subjects_to_topics.sql` | Subjects renamed to topics, topics to subtopics |
| `V20__create_discussion_messages.sql` | AI chat messages |
| `V21__create_practice.sql` | Practice tests and their answers |
| `V22__create_study_goals.sql` | Study goal per user |
| `V23__add_question_types_and_drafts.sql` | Question types, drafts, Gemini provider |
| `V24__add_question_choices_and_explanation.sql` | Multiple choice options and the longer explanation on questions |
| `V25__add_content_switches_reports_and_usage.sql` | Hidden catalog content, AI switches and daily usage, reports, spaced-repetition state |
| `V26__publish_waiting_question_drafts.sql` | Publishes waiting question drafts: only new roles and topics need approval |
| `V27__add_role_department.sql` | Department of each catalog role |
| `V28__add_llm_provider_switches.sql` | Which AI providers may be called; Anthropic starts off |
| `V29__create_user_preferred_roles.sql` | Roles each user picked; their topics come first |
| `V30__add_role_topics_status.sql` | Whether a new role's topics are still being written, or failed |
| `V31__add_subtopic_approval.sql` | AI-added subtopics wait for approval |
| `V32__create_question_answers.sql` | Every answer a user submits, right or wrong |
| `V33__create_documents.sql` | The user's own files and their topics |
| `V34__create_user_notes.sql` | The user's own short notes and to-dos |
| `V35__add_document_group.sql` | The role and topic a document is filed under by Rearrange |
| `V36__create_study_time.sql` | Seconds studied per user and day |
| `V37__create_previewed_documents.sql` | Question files an admin had read, and their questions, to spot repeats |
| `V38__add_catalog_question_html.sql` | Formatted question and answer HTML for questions imported from a document |
| `V39__add_catalog_question_source.sql` | The document's wording of a question saved in a clearer one, to spot repeats |
| `V40__create_ai_provider_usage.sql` | Today's use and daily limit of each AI provider, one row each |
| `V42__add_note_kind.sql` | A user's own notes are notes or to-do lists |
| `V43__create_ai_prompts_and_lessons.sql` | Prompts an admin can change, and the AI's explanation of topics and subtopics |
| `V44__count_ai_usage_per_model.sql` | AI use and limits per model instead of per provider |
| `V45__describe_completed_notes.sql` | Column descriptions: one checkbox per note, not per line |
| `V46__remove_ai_switches_and_daily_limit.sql` | Drops the AI switches, the shared daily limit and its counts |
| `V47__explain_from_basics_to_architect_level.sql` | Deeper prompt for lessons, unless an admin has changed it |
| `V48__find_lessons_by_catalog_topic.sql` | Copies saved lessons to keys that name the catalog topic, so roles never share one |
| `V41__add_ai_provider_last_failure.sql` | Why each AI provider last failed today: daily limit, busy or settings |
