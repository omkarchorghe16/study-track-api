---
name: role-content
description: Fill a StudyTrack role with content written by Claude - main topics, subtopics, AI explanations (lessons) and questions with answers - and save it through the API. Use when asked to add, complete or improve the content of a role, topic or subtopic, without the app's AI providers.
---

# Content for a role

You write the content yourself and look up facts that change; the app's AI providers (Gemini, Groq and so on) are never called.
`scripts/role-content.py` checks the files and saves them through the API, so the app's own rules apply. Never write to the
database directly.

## What waits for approval

New topics, subtopics and questions stay hidden until the admin approves them on the Admin page. A lesson has no approval
step: it shows as soon as its topic and subtopic are visible. Do not approve anything yourself.

Before the user approves questions the app's AI wrote, run `python3 scripts/check-code-answers.py` (all waiting questions) and
show them each CHECK with both results. A wrong answer or option is corrected with "Edit" on the Questions tab.

## Steps

1. **Look.** With the app running: `python3 scripts/role-content.py show "<Role>"`. If the role does not exist, ask the user
   to add it on the Admin page.
2. **Read the live prompts.** `python3 scripts/role-content.py rules` prints the prompts the admin saved and the lesson
   format. Follow `SUBTOPIC_LESSON` for every subtopic. A lesson for a whole topic is an overview of its parts.
3. **Plan.** Keep existing topics and subtopics. Propose 3 to 5 missing topics with 3 or 4 subtopics each, from what the role
   does at work and is asked in interviews. No name may repeat another in other words. Names repeated in another role are fine.
4. **Write** one file per topic in `role-content/<role-slug>/`, with the role's name in `role.txt`. About 8 new questions per
   subtopic, mixing EASY, MEDIUM and HARD and the types; read the existing questions first
   (`GET /admin/catalog/topics/{id}/content`) and do not repeat them.
5. **Check facts.** Search the web for versions, dates, limits and names of standards. Leave out what you cannot confirm.
   Run every code example or CODE_OUTPUT question that can be run.
6. **Check** until there are no problems: `python3 scripts/role-content.py check role-content/<role-slug>`.
   Then `python3 scripts/check-code-answers.py --folder role-content/<role-slug>`: it runs the code (Java, Python, JavaScript,
   SQL on a throwaway PostgreSQL server) of every "what is printed?" or "what is returned?" question and shows each
   answer that does not match. Look at every CHECK, and run by hand what it lists as NOT RUN.
7. **Back up, then save**: `bash scripts/backup-db.sh`, then
   `python3 scripts/role-content.py save role-content/<role-slug> --model <your model id>`. Saving again is safe: it skips
   what is there. After changing a lesson add `--replace-lessons`. A changed question is a new question to the app; the old
   one has to be edited or removed on the Admin page.
8. **Verify**: `show` again, and read one saved lesson back. Tell the user what waits for approval.

Do one role at a time, and let the user check the first before starting the next.

## Questions

- `ANSWER:` what a strong candidate says: the direct answer first, then the reasons, 2 to 6 sentences. Lines starting with
  `- ` become a list. `WHY:` is shown on request: the deeper reason and the common mistake. `EXAMPLE:` a short code block, only
  when it helps.
- SCENARIO describes a realistic problem at work with its limits and asks what you would do.
- MULTIPLE_CHOICE has four options and exactly one right. Check that each other option is really false, spread the position
  of the right one, and do not make it the longest every time.
- `code` in backticks is allowed in questions and answers. In lessons everything outside a CODE section is plain text.

## Nested subtopics and large topics

- Name an existing nested subtopic by its path as `show` prints it: `# Subtopic: Language basics › Arrays and strings`. New
  nested subtopics cannot be added.
- A large topic may be split over several files that start with the same `# Topic:` line.

## File format

````
# Topic: Architecture Fundamentals

# Lesson

## TEXT Big picture
Paragraphs, with an empty line between them.

# Subtopic: Quality attributes

# Lesson

## TEXT Level 1: Basics
Text.

## LIST Remember
- A point.

## STEPS How it works
1. First.

## TABLE Key terms
A sentence before the table, if needed.
| Term | Meaning |
| Latency | Time one request takes |

## CODE First example
What the code shows.
```java
int x = 1;
```

## DIAGRAM The flow
Browser -> API : calls
API -> Database : reads

# Questions

## THEORY EASY
What is latency?
ANSWER: The time one request takes.
WHY: The reason and the common mistake.

## MULTIPLE_CHOICE MEDIUM
Which one is a quality attribute?
OPTIONS:
( ) A button
(*) Availability
( ) A user story
( ) A sprint
ANSWER: Why it is that one.
````

Diagrams have 3 to 10 connected boxes of at most 30 characters and labels of up to 4 words. Code stays under 60 lines.
