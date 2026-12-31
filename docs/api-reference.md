# API reference

Generated from `docs/openapi.json` by `scripts/openapi-to-md.py`. Do not edit by hand.

**StudyTrack API** (v1). 147 endpoints. `*` marks a required parameter.

## AI prompts

| Method | Path | Summary | Parameters | Body | Responses |
|---|---|---|---|---|---|
| GET | `/api/v1/admin/ai/prompts` | Every prompt an admin can change |  |  | 403 |
| PUT | `/api/v1/admin/ai/prompts/{key}` | Change a prompt's text | key* (path) | AiPromptRequest | 403, 404 |

## Catalog

| Method | Path | Summary | Parameters | Body | Responses |
|---|---|---|---|---|---|
| GET | `/api/v1/catalog/preferred-roles` | List my roles |  |  | 200 |
| PUT | `/api/v1/catalog/preferred-roles/{trackId}` | Add a role to my roles | trackId* (path) |  | 204, 404 |
| DELETE | `/api/v1/catalog/preferred-roles/{trackId}` | Remove a role from my roles | trackId* (path) |  | 204 |
| GET | `/api/v1/catalog/roles` | List every role |  |  | 200 |
| GET | `/api/v1/catalog/template.csv` | Download a sample catalog CSV |  |  | 200 |
| POST | `/api/v1/catalog/topics/{catalogTopicId}/enroll` | Add a catalog topic to my topics | catalogTopicId* (path) |  | 201, 404, 409 |
| GET | `/api/v1/catalog/topics/{catalogTopicId}/subtopics` | Get the subtopic tree of a catalog topic | catalogTopicId* (path) |  | 404 |
| GET | `/api/v1/catalog/tracks` | List tracks |  |  | 200 |
| GET | `/api/v1/catalog/tracks/{trackId}/topics` | List the topics of a track | trackId* (path) |  | 404 |

## Catalog admin

| Method | Path | Summary | Parameters | Body | Responses |
|---|---|---|---|---|---|
| POST | `/api/v1/admin/catalog/documents/preview` | Read one part of a Word or PDF document with AI and show its questions by topic | part (query) | object | 403, 409, 415, 424 |
| POST | `/api/v1/admin/catalog/documents/preview/check` | Say whether this question file was read before |  | object | 200 |
| POST | `/api/v1/admin/catalog/documents/previewed` | Record a question file that was read, and say which of its questions are known already | keep (query) | PreviewedFile | 200 |
| POST | `/api/v1/admin/catalog/documents/questions` | Save questions read from a document, to await approval |  | SaveRequest | 200 |
| POST | `/api/v1/admin/catalog/import` | Import tracks, topics and subtopics from a CSV |  | object | 400, 403 |
| POST | `/api/v1/admin/catalog/topics/approve` | Approve several topics at once |  | ApproveIdsRequest | 204 |
| PUT | `/api/v1/admin/catalog/topics/{catalogTopicId}` | Rename a catalog topic, and your copy of it | catalogTopicId* (path) | RenameTopicRequest | 204, 409 |
| PATCH | `/api/v1/admin/catalog/topics/{catalogTopicId}` | Show or hide a catalog topic | catalogTopicId* (path) | VisibilityRequest | 204 |
| DELETE | `/api/v1/admin/catalog/topics/{catalogTopicId}` | Delete a topic from the catalog; copies people have are kept | catalogTopicId* (path) |  | 204 |
| POST | `/api/v1/admin/catalog/topics/{catalogTopicId}/subtopics` | Add a subtopic to a catalog topic, visible at once | catalogTopicId* (path) | AddSubtopicRequest | 201, 409 |
| POST | `/api/v1/admin/catalog/tracks/approve` | Approve several roles at once |  | ApproveIdsRequest | 204 |
| PATCH | `/api/v1/admin/catalog/tracks/{trackId}` | Show or hide a track | trackId* (path) | VisibilityRequest | 204 |
| POST | `/api/v1/admin/catalog/tracks/{trackId}/topics` | Add a topic to a role, visible at once | trackId* (path) | AddTopicRequest | 201, 409 |
| GET | `/api/v1/admin/catalog/visibility` | Every track and topic with its visibility, hidden ones included |  |  | 200 |

## Catalog content

| Method | Path | Summary | Parameters | Body | Responses |
|---|---|---|---|---|---|
| POST | `/api/v1/admin/catalog/drafts/approve-all` | Publish every draft |  |  | 200 |
| GET | `/api/v1/admin/catalog/drafts/count` | Drafts waiting across the catalog |  |  | 200 |
| GET | `/api/v1/admin/catalog/drafts/pending` | Questions waiting for approval, by subtopic |  |  | 200 |
| GET | `/api/v1/admin/catalog/questions` | Questions matching every word, in any order, one page at a time | search (query), page (query), size (query) |  | 200 |
| GET | `/api/v1/admin/catalog/questions/{id}` | One catalog question with its options | id* (path) |  | 200 |
| PUT | `/api/v1/admin/catalog/questions/{id}` | Correct a catalog question | id* (path) | DraftUpdateRequest | 204 |
| PATCH | `/api/v1/admin/catalog/questions/{id}` | Show or hide a question | id* (path) | VisibilityRequest | 204 |
| DELETE | `/api/v1/admin/catalog/questions/{id}` | Delete a question from the catalog | id* (path) |  | 204 |
| GET | `/api/v1/admin/catalog/subtopics` | Every subtopic with its role, topic and number of questions |  |  | 200 |
| POST | `/api/v1/admin/catalog/subtopics/approve` | Approve waiting subtopics |  | ApproveSubtopicsRequest | 204 |
| GET | `/api/v1/admin/catalog/subtopics/pending` | Subtopics waiting for approval, across the catalog |  |  | 200 |
| PATCH | `/api/v1/admin/catalog/subtopics/{id}` | Show or hide a subtopic | id* (path) | VisibilityRequest | 204 |
| DELETE | `/api/v1/admin/catalog/subtopics/{id}` | Delete a subtopic and its questions from the catalog | id* (path) |  | 204 |
| GET | `/api/v1/admin/catalog/topics/{catalogTopicId}/content` | Subtopics and questions of a catalog topic, hidden ones included | catalogTopicId* (path) |  | 200 |
| POST | `/api/v1/catalog/sync` | Add the catalog's new questions to every topic I added |  |  | 200 |
| POST | `/api/v1/catalog/topics/{catalogTopicId}/sync` | Add the catalog's new questions to my copy of a topic | catalogTopicId* (path) |  | 200 |

## Catalog drafts

| Method | Path | Summary | Parameters | Body | Responses |
|---|---|---|---|---|---|
| POST | `/api/v1/admin/catalog/drafts/approve` | Publish drafts |  | ApproveRequest | 200 |
| PUT | `/api/v1/admin/catalog/drafts/{id}` | Edit a draft | id* (path) | DraftUpdateRequest | 204 |
| DELETE | `/api/v1/admin/catalog/drafts/{id}` | Throw a draft away | id* (path) |  | 204 |
| POST | `/api/v1/admin/catalog/subtopics/{catalogSubtopicId}/drafts` | Write questions with AI, to await approval, without repeating the topic's | catalogSubtopicId* (path), count (query) |  | 200 |
| GET | `/api/v1/admin/catalog/topics/{catalogTopicId}/coverage` | Questions per lowest-level subtopic | catalogTopicId* (path) |  | 200 |
| GET | `/api/v1/admin/catalog/topics/{catalogTopicId}/drafts` | Drafts of a catalog topic | catalogTopicId* (path) |  | 200 |
| POST | `/api/v1/admin/catalog/topics/{catalogTopicId}/subtopics/missing` | Add the subtopics the AI finds missing in a topic, to await approval | catalogTopicId* (path) |  | 200 |

## Catalog explanations (admin)

| Method | Path | Summary | Parameters | Body | Responses |
|---|---|---|---|---|---|
| POST | `/api/v1/admin/catalog/explanations/prefill` | Write the missing explanations of the catalog's questions with the AI |  |  | 202, 403 |
| GET | `/api/v1/admin/catalog/explanations/status` | Progress of the catalog pre-fill |  |  | 403 |

## Catalog lessons

| Method | Path | Summary | Parameters | Body | Responses |
|---|---|---|---|---|---|
| GET | `/api/v1/admin/catalog/topics/{catalogTopicId}/lessons` | The topic and its subtopics, hidden ones included, with whether each has a lesson | catalogTopicId* (path) |  | 403, 404 |
| PUT | `/api/v1/admin/catalog/topics/{catalogTopicId}/lessons` | Save a lesson for a catalog subtopic, or without subtopicId for the topic | catalogTopicId* (path), subtopicId (query) | SaveLessonRequest | 200, 400, 403, 404 |

## Catalog roles

| Method | Path | Summary | Parameters | Body | Responses |
|---|---|---|---|---|---|
| GET | `/api/v1/admin/catalog/roles` | Listed roles the catalog does not have yet, by department |  |  | 200 |
| POST | `/api/v1/admin/catalog/roles` | Save roles, hidden until approved |  | AddRolesRequest | 201 |
| POST | `/api/v1/admin/catalog/roles/suggestions` | Ask the AI for roles to add; nothing is saved |  | SuggestRolesRequest | 409, 424 |

## Catalog writing

| Method | Path | Summary | Parameters | Body | Responses |
|---|---|---|---|---|---|
| GET | `/api/v1/admin/catalog/writing` | What is saved and what is being written, per role |  |  | 200 |
| POST | `/api/v1/admin/catalog/writing` | Start writing what a role or topic is missing; does nothing when it runs already |  | StartRequest | 202 |
| DELETE | `/api/v1/admin/catalog/writing/{trackId}` | Stop a role's jobs, or one topic's, after the call each is waiting for; what is written is kept | trackId* (path), topicId (query) |  | 204 |

## Discussions

| Method | Path | Summary | Parameters | Body | Responses |
|---|---|---|---|---|---|
| GET | `/api/v1/discussions` | Read a discussion | itemId (query), subtopicId (query) |  | 200 |
| POST | `/api/v1/discussions` | Ask the AI |  | SendMessageRequest | 200 |
| POST | `/api/v1/discussions/messages/{messageId}/notes` | Save an AI reply to the question's notes | messageId* (path) |  | 204 |

## Documents

| Method | Path | Summary | Parameters | Body | Responses |
|---|---|---|---|---|---|
| GET | `/api/v1/documents` | My documents with the topics each is about |  |  | 200 |
| POST | `/api/v1/documents` | Keep a file and find its topics from its name and headings |  | object | 201, 409, 415 |
| POST | `/api/v1/documents/rearrange` | File each of my documents under the role and topic it fits best |  |  | 200 |
| GET | `/api/v1/documents/{id}` | What the reading page shows: the name and type, and the text of Markdown and plain text | id* (path) |  | 200 |
| DELETE | `/api/v1/documents/{id}` | Delete a document | id* (path) |  | 204 |
| GET | `/api/v1/documents/{id}/file` | The original file | id* (path), download (query) |  | 200 |

## Explanations

| Method | Path | Summary | Parameters | Body | Responses |
|---|---|---|---|---|---|
| GET | `/api/v1/items/{questionId}/explanation` | Get the saved explanation of a question | questionId* (path) |  | 404 |
| POST | `/api/v1/items/{questionId}/explanation` | Get the explanation of a question, writing it with the AI if none is saved | questionId* (path) |  | 404, 409, 424 |
| DELETE | `/api/v1/items/{questionId}/explanation` | Remove the saved explanation of a question (admin only) | questionId* (path) |  | 204, 403, 404 |

## Grading

| Method | Path | Summary | Parameters | Body | Responses |
|---|---|---|---|---|---|
| POST | `/api/v1/items/{itemId}/grade` | Mark a typed answer with AI | itemId* (path) | GradeRequest | 200 |

## Imports

| Method | Path | Summary | Parameters | Body | Responses |
|---|---|---|---|---|---|
| GET | `/api/v1/imports` | List recent imports | limit (query) |  | 200 |
| POST | `/api/v1/imports` | Start an import | topicId* (query) | object | 202, 409, 413, 415 |
| GET | `/api/v1/imports/{importId}` | Get an import's status and progress | importId* (path) |  | 200 |
| POST | `/api/v1/imports/{importId}/approve` | Approve candidates | importId* (path) | CandidateSelectionRequest | 200 |
| GET | `/api/v1/imports/{importId}/candidates` | List an import's candidates | importId* (path) |  | 200 |
| PUT | `/api/v1/imports/{importId}/candidates/{candidateId}` | Edit a candidate | importId* (path), candidateId* (path) | CandidateRequest | 409 |
| POST | `/api/v1/imports/{importId}/reject` | Reject candidates | importId* (path) | CandidateSelectionRequest | 200 |

## Items

| Method | Path | Summary | Parameters | Body | Responses |
|---|---|---|---|---|---|
| POST | `/api/v1/items` | Create an item |  | ItemRequest | 201 |
| POST | `/api/v1/items/duplicate-check` | Find items with the same question |  | DuplicateCheckRequest | 200 |
| GET | `/api/v1/items/notes` | List notes | page (query), size (query) |  | 200 |
| GET | `/api/v1/items/saved` | List saved questions | page (query), size (query), difficulty (query), kind (query) |  | 200 |
| GET | `/api/v1/items/{itemId}` | Get an item | itemId* (path) |  | 200 |
| PUT | `/api/v1/items/{itemId}` | Replace an item | itemId* (path) | ItemRequest | 200 |
| DELETE | `/api/v1/items/{itemId}` | Delete an item | itemId* (path) |  | 204 |
| GET | `/api/v1/subtopics/{subtopicId}/items` | List a subtopic's items | subtopicId* (path), includeSubtopics (query), difficulty (query), tag (query), status (query), multipleChoice (query), search (query), page (query), size (query) |  | 404 |
| GET | `/api/v1/topics/{topicId}/items` | List a topic's items | topicId* (path), difficulty (query), tag (query), status (query), multipleChoice (query), search (query), page (query), size (query) |  | 404 |
| GET | `/api/v1/topics/{topicId}/items/next` | The next question to study | topicId* (path), subtopicId (query), multipleChoice (query) |  | 200 |
| GET | `/api/v1/topics/{topicId}/items/subtopic-ids` | Find the subtopics with matching items | topicId* (path), search* (query), difficulty (query), status (query), multipleChoice (query) |  | 404 |

## LLM settings

| Method | Path | Summary | Parameters | Body | Responses |
|---|---|---|---|---|---|
| GET | `/api/v1/settings/llm` | Get LLM settings |  |  | 200 |
| PUT | `/api/v1/settings/llm` | Replace LLM settings |  | LlmSettingsRequest | 200 |
| PUT | `/api/v1/settings/llm/providers` | Switch AI providers on or off (admin) |  | LlmProviderSwitchesRequest | 200 |
| POST | `/api/v1/settings/llm/test` | Test the LLM connection |  | LlmSettingsRequest | 200 |
| GET | `/api/v1/settings/llm/usage` | Today's use of each AI model (admin) |  |  | 403 |

## Lessons

| Method | Path | Summary | Parameters | Body | Responses |
|---|---|---|---|---|---|
| GET | `/api/v1/topics/{topicId}/lesson` | Get the lesson of a subtopic, or without subtopicId of the topic, and whether it is being written | topicId* (path), subtopicId (query) |  | 200, 404 |
| POST | `/api/v1/topics/{topicId}/lesson` | Have the AI write the lesson in the background, if none is saved | topicId* (path), subtopicId (query), rewrite (query) |  | 200, 202, 403, 404, 409, 503 |

## Media

| Method | Path | Summary | Parameters | Body | Responses |
|---|---|---|---|---|---|
| POST | `/api/v1/media` | Upload an image | altText (query) | object | 201, 413, 415 |
| GET | `/api/v1/media/{mediaId}` | Download an image | mediaId* (path) |  | 404 |
| DELETE | `/api/v1/media/{mediaId}` | Delete an image | mediaId* (path) |  | 204 |
| GET | `/api/v1/media/{mediaId}/info` | Get an image's details | mediaId* (path) |  | 200 |

## My notes

| Method | Path | Summary | Parameters | Body | Responses |
|---|---|---|---|---|---|
| GET | `/api/v1/notes` | My notes and to-do lists, newest first |  |  | 200 |
| POST | `/api/v1/notes` | Add a note |  | NoteRequest | 201 |
| PUT | `/api/v1/notes/{id}` | Change a note's kind, title, text or tick | id* (path) | NoteRequest | 200 |
| DELETE | `/api/v1/notes/{id}` | Delete a note | id* (path) |  | 204 |

## Practice

| Method | Path | Summary | Parameters | Body | Responses |
|---|---|---|---|---|---|
| GET | `/api/v1/practice` | List the latest 20 tests |  |  | 200 |
| POST | `/api/v1/practice` | Start a test |  | StartPracticeRequest | 201 |
| GET | `/api/v1/practice/{attemptId}` | Get a test | attemptId* (path) |  | 200 |
| PUT | `/api/v1/practice/{attemptId}/answers/{itemId}` | Mark an answer | attemptId* (path), itemId* (path) | PracticeAnswerRequest | 200 |
| POST | `/api/v1/practice/{attemptId}/finish` | Finish a test | attemptId* (path) |  | 200 |

## Progress

| Method | Path | Summary | Parameters | Body | Responses |
|---|---|---|---|---|---|
| POST | `/api/v1/items/{itemId}/answers` | Submit an answer | itemId* (path) | AnswerRequest | 200 |
| PATCH | `/api/v1/items/{itemId}/progress` | Update an item's progress | itemId* (path) | UpdateItemProgressRequest | 200 |
| POST | `/api/v1/reviews` | Log a flashcard result |  | ReviewRequest | 200 |
| GET | `/api/v1/reviews/due` | Flashcards due today | topicId* (query), limit (query) |  | 404 |
| PUT | `/api/v1/sessions` | Save where the user is |  | SaveSessionRequest | 200 |
| GET | `/api/v1/sessions/recent` | Recent places |  |  | 200 |
| GET | `/api/v1/sessions/resume` | Where to continue | topicId (query) |  | 204 |

## Question bank

| Method | Path | Summary | Parameters | Body | Responses |
|---|---|---|---|---|---|
| POST | `/api/v1/admin/catalog/questions/import` | Import and publish questions | awaitApproval (query) | BankQuestion[] | 200 |
| POST | `/api/v1/admin/catalog/questions/preview` | Say which questions an import would add |  | BankQuestion[] | 200 |
| GET | `/api/v1/admin/catalog/topics/{catalogTopicId}/import-prompt` | Prompt asking an AI chat for a topic's missing questions | catalogTopicId* (path) |  | 200 |
| POST | `/api/v1/admin/catalog/topics/{catalogTopicId}/questions/extract` | Read questions from a document with AI | catalogTopicId* (path), part (query) | object | 200 |

## Reports

| Method | Path | Summary | Parameters | Body | Responses |
|---|---|---|---|---|---|
| GET | `/api/v1/admin/reports` | Open reports (admin only) |  |  | 200 |
| POST | `/api/v1/admin/reports/{id}/resolve` | Close a report (admin only) | id* (path) |  | 204 |
| POST | `/api/v1/items/{itemId}/reports` | Report a wrong answer | itemId* (path) | ReportRequest | 204 |

## Search

| Method | Path | Summary | Parameters | Body | Responses |
|---|---|---|---|---|---|
| GET | `/api/v1/items/search` | Search items | q* (query), topicId (query), page (query), size (query), difficulty (query), kind (query) |  | 200 |

## Stats

| Method | Path | Summary | Parameters | Body | Responses |
|---|---|---|---|---|---|
| GET | `/api/v1/stats/activity` | Flashcard reviews per day | days (query) |  | 200 |
| GET | `/api/v1/stats/overview` | Progress overview |  |  | 200 |
| POST | `/api/v1/stats/study-time` | Add time spent studying to today |  | StudyTimeRequest | 204 |
| GET | `/api/v1/stats/weak-areas` | Weakest subtopics |  |  | 200 |

## Status

| Method | Path | Summary | Parameters | Body | Responses |
|---|---|---|---|---|---|
| GET | `/api/v1/status` | Get service status |  |  | 200 |

## Study goal

| Method | Path | Summary | Parameters | Body | Responses |
|---|---|---|---|---|---|
| GET | `/api/v1/study-goal` | Get the study goal |  |  | 200 |
| PUT | `/api/v1/study-goal` | Set the study goal |  | StudyGoalRequest | 200 |
| DELETE | `/api/v1/study-goal` | Remove the study goal |  |  | 204 |

## Subtopics

| Method | Path | Summary | Parameters | Body | Responses |
|---|---|---|---|---|---|
| POST | `/api/v1/subtopics` | Create a subtopic |  | CreateSubtopicRequest | 201, 400 |
| GET | `/api/v1/subtopics/search` | Find subtopics by name | q* (query), limit (query) |  | 200 |
| GET | `/api/v1/subtopics/{subtopicId}` | Get a subtopic | subtopicId* (path) |  | 200 |
| PUT | `/api/v1/subtopics/{subtopicId}` | Replace a subtopic's name, description and sort order | subtopicId* (path) | ReplaceSubtopicRequest | 200 |
| DELETE | `/api/v1/subtopics/{subtopicId}` | Delete a subtopic | subtopicId* (path) |  | 204 |
| PATCH | `/api/v1/subtopics/{subtopicId}/move` | Move a subtopic | subtopicId* (path) | MoveSubtopicRequest | 400 |
| GET | `/api/v1/topics/{topicId}/subtopics` | Get a topic's subtopic tree | topicId* (path) |  | 404 |

## Topics

| Method | Path | Summary | Parameters | Body | Responses |
|---|---|---|---|---|---|
| GET | `/api/v1/topics` | List topics |  |  | 200 |
| POST | `/api/v1/topics` | Create a topic |  | TopicRequest | 201, 409 |
| GET | `/api/v1/topics/{topicId}` | Get a topic | topicId* (path) |  | 404 |
| PUT | `/api/v1/topics/{topicId}` | Replace a topic | topicId* (path) | TopicRequest | 409 |
| DELETE | `/api/v1/topics/{topicId}` | Delete a topic | topicId* (path) |  | 204 |
| POST | `/api/v1/topics/{topicId}/remove` | Remove a topic from my topics | topicId* (path) |  | 200 |
| POST | `/api/v1/topics/{topicId}/restore` | Put a removed topic back into my topics | topicId* (path) |  | 200 |

## Users

| Method | Path | Summary | Parameters | Body | Responses |
|---|---|---|---|---|---|
| GET | `/api/v1/users/me` | Get the current user |  |  | 200 |
