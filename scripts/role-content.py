#!/usr/bin/env python3
"""Check and save the content of a role (topics, subtopics, lessons, questions) that was written outside the app.

    python3 scripts/role-content.py show  "Software Architect"              what the role has and what is missing
    python3 scripts/role-content.py rules                                   the saved AI prompts and the lesson format
    python3 scripts/role-content.py check role-content/software-architect   check the files; saves nothing
    python3 scripts/role-content.py save  role-content/software-architect   save what the role does not have yet

It talks to a running API only (--api, default http://localhost:8088/api/v1) and never calls an AI provider. Questions, and
topics and subtopics the role lacks, wait for approval. Saving again skips questions and lessons that are there;
--replace-lessons writes the lessons again. The file format is in .claude/skills/role-content/SKILL.md.
"""
import argparse
import http.client
import json
import re
import sys
import urllib.error
import urllib.request
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
LESSON_PROMPT = ROOT / "src/main/java/com/studytrack/api/lesson/LessonPrompt.java"
KINDS = {"TEXT", "LIST", "STEPS", "TABLE", "CODE", "DIAGRAM"}
TYPES = {"THEORY", "MULTIPLE_CHOICE", "CODE_OUTPUT", "CODING", "SCENARIO"}
DIFFICULTIES = {"EASY", "MEDIUM", "HARD"}
LEVELS = ["Level 1: Basics", "Level 2: Working knowledge", "Level 3: Advanced", "Level 4: Architect"]
MOST_SECTIONS, MOST_ITEMS, LONGEST_BOX, MOST_CODE_LINES, BATCH = 18, 20, 30, 60, 100


class ContentError(Exception):
    pass


# ---- API ----

class Api:
    def __init__(self, base):
        self.base = base.rstrip("/")

    def call(self, method, path, body=None):
        data = None if body is None else json.dumps(body).encode()
        request = urllib.request.Request(self.base + path, data=data, method=method,
                                         headers={"Content-Type": "application/json"})
        try:
            with urllib.request.urlopen(request, timeout=60) as response:
                return json.loads(response.read() or "null")
        except urllib.error.HTTPError as error:
            raise ContentError(f"{method} {path}: {error.code} {error.read().decode()[:300]}")
        except (OSError, http.client.HTTPException, json.JSONDecodeError) as error:
            raise ContentError(f"{method} {path}: {error}. Is the API running at {self.base}?")

    def role_topics(self, role):
        """{lower-case topic name: topic} of the role, hidden topics included."""
        for track in self.call("GET", "/admin/catalog/visibility"):
            if track["name"].lower() == role.lower():
                return {topic["name"].lower(): topic for topic in track["topics"]}
        raise ContentError(f"no role named {role}; add it on the admin page first")


# ---- Reading the files ----

def blocks(lines, marker):
    """Split at lines that start with the marker, but not inside code fences: [(heading, lines)]."""
    found, fenced = [], False
    for line in lines:
        if line.startswith("```"):
            fenced = not fenced
        if not fenced and line.startswith(marker):
            found.append((line[len(marker):].strip(), []))
        elif found:
            found[-1][1].append(line)
        elif line.strip():
            raise ContentError(f"text before the first '{marker.strip()}' heading: {line[:60]}")
    return found


def split_fence(lines):
    """(text outside the fence, language, code); code is None when there is no fence."""
    marks = [n for n, line in enumerate(lines) if line.startswith("```")]
    if not marks:
        return "\n".join(lines).strip(), "", None
    if len(marks) != 2:
        raise ContentError("a code section has one block between two ``` lines")
    start, end = marks
    return "\n".join(lines[:start] + lines[end + 1:]).strip(), lines[start][3:].strip(), "\n".join(lines[start + 1:end])


def read_section(heading, lines):
    kind, _, title = heading.partition(" ")
    if kind not in KINDS or not title.strip():
        raise ContentError(f"section heading must be '## KIND Title': {heading}")
    section = {"title": title.strip(), "kind": kind, "text": "", "items": [], "headers": [], "rows": [],
               "language": "", "code": "", "arrows": []}
    rest = []
    if kind == "CODE":
        section["text"], section["language"], code = split_fence(lines)
        section["code"] = code or ""
        return section
    for line in lines:
        if kind == "LIST" and line.startswith("- "):
            section["items"].append(line[2:].strip())
        elif kind == "STEPS" and re.match(r"\d+\. ", line):
            section["items"].append(line.split(". ", 1)[1].strip())
        elif kind == "TABLE" and line.startswith("|"):
            section["rows"].append([cell.strip() for cell in line.strip().strip("|").split("|")])
        elif kind == "DIAGRAM" and " -> " in line:
            boxes, _, label = line.partition(" : ")
            source, target = boxes.split(" -> ")
            section["arrows"].append({"from": source.strip(), "to": target.strip(), "label": label.strip()})
        else:
            rest.append(line)
    if section["rows"]:
        section["headers"] = section["rows"].pop(0)
    section["text"] = "\n".join(rest).strip()
    return section


def read_question(heading, lines):
    kind, _, difficulty = heading.partition(" ")
    parts, current, fenced = {"question": []}, "question", False
    names = {"ANSWER:": "answer", "WHY:": "explanation", "EXAMPLE:": "code", "OPTIONS:": "options"}
    for line in lines:
        if line.startswith("```"):
            fenced = not fenced
        word = line.split(" ", 1)[0]
        if not fenced and word in names:
            current = names[word]
            parts[current] = [line[len(word):].strip()]
        else:
            parts[current].append(line)
    text = {name: "\n".join(value).strip() for name, value in parts.items()}
    question = {"type": kind, "difficulty": difficulty.strip(), "question": text["question"], "options": [],
                "correctOption": None, "answer": text.get("answer", ""), "explanation": text.get("explanation", ""),
                "code": ""}
    if "code" in text:
        question["code"] = split_fence(text["code"].split("\n"))[2] or ""
    for line in text.get("options", "").split("\n"):
        match = re.match(r"\(([ *])\) (.+)", line)
        if match:
            if match.group(1) == "*":
                if question["correctOption"] is not None:
                    raise ContentError(f"two right options: {text['question'][:60]}")
                question["correctOption"] = len(question["options"])
            question["options"].append(match.group(2).strip())
    return question


def read_file(path):
    """{'topic': name, 'places': [{'subtopic': name or None, 'lesson': sections, 'questions': [...]}]}"""
    topic, places = None, []
    for heading, lines in blocks(path.read_text(encoding="utf-8").split("\n"), "# "):
        word, _, name = heading.partition(": ")
        if word == "Topic" and topic is None:
            topic = name.strip()
            places.append({"subtopic": None, "lesson": [], "questions": []})
        elif word == "Subtopic" and topic:
            places.append({"subtopic": name.strip(), "lesson": [], "questions": []})
        elif heading not in ("Lesson", "Questions") or not topic:
            raise ContentError(f"unknown heading '# {heading}'")
        elif heading == "Lesson":
            places[-1]["lesson"] = [read_section(*each) for each in blocks(lines, "## ")]
        else:
            places[-1]["questions"] = [read_question(*each) for each in blocks(lines, "## ")]
    if topic is None:
        raise ContentError("the file must start with '# Topic: <name>'")
    return {"topic": topic, "places": places}


def read_folder(folder):
    role_file = folder / "role.txt"
    if not role_file.is_file():
        raise ContentError(f"{role_file} is missing; it holds the role's name")
    files = sorted(folder.glob("*.md"))
    topics = []
    for path in files:
        try:
            topics.append(read_file(path))
        except (ContentError, ValueError) as error:
            raise ContentError(f"{path.name}: {error}")
    return role_file.read_text(encoding="utf-8").strip(), topics


# ---- Checks ----

def lesson_problems(sections, whole_topic):
    if len(sections) > MOST_SECTIONS:
        yield f"{len(sections)} sections, at most {MOST_SECTIONS}"
    titles = [section["title"] for section in sections]
    if not whole_topic:
        for level in LEVELS:
            if not any(title.startswith(level) for title in titles):
                yield f"no section title starts with '{level}'"
    for section in sections:
        where = section["title"]
        words = json.dumps([section[key] for key in ("title", "text", "items", "headers", "rows")])
        if re.search(r"\*\*|`|<[a-z/]", words):
            yield f"{where}: Markdown or HTML in plain text"
        kind = section["kind"]
        if kind in ("LIST", "STEPS") and not 0 < len(section["items"]) <= MOST_ITEMS:
            yield f"{where}: needs 1 to {MOST_ITEMS} items"
        if kind == "TABLE":
            if len(section["headers"]) < 2 or not 0 < len(section["rows"]) <= MOST_ITEMS:
                yield f"{where}: needs 2 or more headers and 1 to {MOST_ITEMS} rows"
            if any(len(row) != len(section["headers"]) for row in section["rows"]):
                yield f"{where}: a row has not one cell per header"
        if kind == "CODE" and not 0 < len(section["code"].split("\n")) < MOST_CODE_LINES:
            yield f"{where}: code must be under {MOST_CODE_LINES} lines"
        if kind == "CODE" and not section["code"].strip():
            yield f"{where}: no code"
        if kind == "TEXT" and not section["text"]:
            yield f"{where}: no text"
        if kind == "DIAGRAM":
            yield from (f"{where}: {problem}" for problem in diagram_problems(section["arrows"]))


def diagram_problems(arrows):
    neighbours = {}
    for arrow in arrows:
        neighbours.setdefault(arrow["from"], set()).add(arrow["to"])
        neighbours.setdefault(arrow["to"], set()).add(arrow["from"])
        if len(arrow["label"].split()) > 4:
            yield f"label over 4 words: {arrow['label']}"
        if arrow["from"] == arrow["to"]:
            yield f"arrow to itself: {arrow['from']}"
    yield from (f"box over {LONGEST_BOX} characters: {box}" for box in neighbours if len(box) > LONGEST_BOX)
    if not 3 <= len(neighbours) <= 10:
        yield f"{len(neighbours)} boxes, wanted 3 to 10"
        return
    seen, waiting = set(), [next(iter(neighbours))]
    while waiting:
        box = waiting.pop()
        if box not in seen:
            seen.add(box)
            waiting.extend(neighbours[box])
    if len(seen) != len(neighbours):
        yield f"boxes not connected to the rest: {sorted(set(neighbours) - seen)}"


def question_problems(question):
    if question["type"] not in TYPES or question["difficulty"] not in DIFFICULTIES:
        yield "heading must be '## TYPE DIFFICULTY'"
    if not question["question"] or not question["answer"]:
        yield "question or ANSWER is empty"
    if len(question["question"]) > 1000:
        yield "question over 1000 characters"
    if question["type"] == "MULTIPLE_CHOICE":
        if len(set(question["options"])) != 4 or question["correctOption"] is None:
            yield "needs four different options and one marked (*)"
    elif question["options"]:
        yield "only MULTIPLE_CHOICE has options"
    if question["type"] == "CODE_OUTPUT" and "```" not in question["question"]:
        yield "CODE_OUTPUT must show its code"


def words_in(sections):
    texts = [text for section in sections for text in
             [section["text"], *section["items"], *section["headers"], *(cell for row in section["rows"] for cell in row)]]
    return sum(len(text.split()) for text in texts)


def bank_questions(role, topics):
    return [{"track": role, "topic": topic["topic"], "subtopic": place["subtopic"], **question}
            for topic in topics for place in topic["places"] for question in place["questions"]]


def nested_paths(api, role, topics):
    """The lower-case "topic > parent › child" of every subtopic the role has in these topics."""
    existing = api.role_topics(role)
    names = {topic["topic"].lower() for topic in topics} & set(existing)
    return {f"{name} > {(each.get('path') or '').lower()}" for name in names
            for each in api.call("GET", f"/admin/catalog/topics/{existing[name]['id']}/lessons")}


def print_check(topics, known_paths):
    """Print one line per place and every problem; returns the number of problems."""
    count, asked = 0, set()
    for topic in topics:
        for place in topic["places"]:
            name = topic["topic"] + (f" > {place['subtopic']}" if place["subtopic"] else "")
            problems = list(lesson_problems(place["lesson"], place["subtopic"] is None)) if place["lesson"] else []
            if place["subtopic"] is None and place["questions"]:
                problems.append("questions belong under a subtopic")
            nested = place["subtopic"] and (">" in place["subtopic"] or "›" in place["subtopic"])
            if nested and name.lower() not in known_paths:
                problems.append("no such nested subtopic (only top-level subtopics can be added)")
            for question in place["questions"]:
                start = question["question"][:60].replace("\n", " ")
                problems += [f"question '{start}': {each}" for each in question_problems(question)]
                key = (topic["topic"], " ".join(question["question"].lower().split()))
                if key in asked:
                    problems.append(f"question '{start}' is there twice")
                asked.add(key)
            print(f"{name}: lesson {words_in(place['lesson'])} words, {len(place['questions'])} questions")
            for problem in problems:
                print(f"  PROBLEM {problem}")
            count += len(problems)
    return count


# ---- Commands ----

def show(api, role):
    for topic in api.role_topics(role).values():
        lessons = api.call("GET", f"/admin/catalog/topics/{topic['id']}/lessons")
        coverage = {each["path"]: each for each in api.call("GET", f"/admin/catalog/topics/{topic['id']}/coverage")}
        state = "" if topic["visible"] else " (hidden)"
        print(f"{topic['name']}{state} [catalog topic {topic['id']}]: lesson {'saved' if lessons[0]['saved'] else 'MISSING'}")
        for lesson in lessons[1:]:
            count = coverage.get(lesson["path"], {})
            print(f"  {lesson['path']}: lesson {'saved' if lesson['saved'] else 'MISSING'}, "
                  f"{count.get('published', 0)} questions, {count.get('drafts', 0)} waiting for approval")


def rules(api):
    for prompt in api.call("GET", "/admin/ai/prompts"):
        print(f"==== {prompt['key']}: {prompt['name']} ====\n{prompt['content']}\n")
    source = LESSON_PROMPT.read_text(encoding="utf-8")
    print("==== Lesson format (LessonPrompt) ====\n" + source.split('FORMAT_RULES = """')[1].split('""";')[0])


def check(api, folder):
    role, topics = read_folder(folder)
    problems = print_check(topics, nested_paths(api, role, topics))
    # The API's preview knows the questions already there, but only subtopics that exist.
    existing = api.role_topics(role)
    known = [question for question in bank_questions(role, topics) if question["topic"].lower() in existing]
    repeated = 0
    for start in range(0, len(known), BATCH):
        batch = known[start:start + BATCH]
        for question, result in zip(batch, api.call("POST", "/admin/catalog/questions/preview", batch)):
            if result["status"] == "DUPLICATE":
                repeated += 1
                print(f"  already there: {question['question'][:90]}")
    total = len(bank_questions(role, topics))
    print(f"{role}: {len(topics)} topics, {total} questions ({repeated} already there), {problems} problems")
    return problems


def save(api, folder, model, replace_lessons):
    role, topics = read_folder(folder)
    if print_check(topics, nested_paths(api, role, topics)):
        raise ContentError("nothing saved: fix the problems first")
    questions = bank_questions(role, topics)
    for start in range(0, len(questions), BATCH):
        result = api.call("POST", "/admin/catalog/questions/import?awaitApproval=true", questions[start:start + BATCH])
        print(f"questions: {result['added']} added, {result['duplicates']} already there, rejected {result['rejected']}")
    existing = api.role_topics(role)
    failed = []
    for topic in topics:
        if topic["topic"].lower() not in existing:
            failed.append(f"{topic['topic']}: no such topic (a new one needs at least one question)")
            continue
        path = f"/admin/catalog/topics/{existing[topic['topic'].lower()]['id']}/lessons"
        saved = {(each.get("path") or "").lower(): each for each in api.call("GET", path)}
        for place in topic["places"]:
            name = f"{topic['topic']} > {place['subtopic'] or '(whole topic)'}"
            there = saved.get((place["subtopic"] or "").lower())
            if not place["lesson"]:
                continue
            if there is None:
                failed.append(f"{name}: no such subtopic (a new one needs at least one question)")
            elif there["saved"] and not replace_lessons:
                print(f"lesson already there: {name}")
            else:
                query = f"?subtopicId={there['subtopicId']}" if place["subtopic"] else ""
                api.call("PUT", path + query, {"provider": "ANTHROPIC", "model": model,
                                               "content": {"sections": place["lesson"]}})
                print(f"lesson saved: {name}")
    if failed:
        raise ContentError("not saved:\n  " + "\n  ".join(failed))


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("command", choices=["show", "rules", "check", "save"])
    parser.add_argument("target", nargs="?", help="the role's name for show, the content folder for check and save")
    parser.add_argument("--api", default="http://localhost:8088/api/v1")
    parser.add_argument("--model", help="save: the model that wrote the lessons, shown with them")
    parser.add_argument("--replace-lessons", action="store_true", help="save: write lessons that are there again")
    options = parser.parse_args()
    if options.command != "rules" and not options.target:
        parser.error(f"{options.command} needs a role or a folder")
    if options.command == "save" and not options.model:
        parser.error("save needs --model, for example --model claude-opus-5-6")
    api = Api(options.api)
    try:
        if options.command == "show":
            show(api, options.target)
        elif options.command == "rules":
            rules(api)
        elif options.command == "check":
            return 1 if check(api, Path(options.target)) else 0
        else:
            save(api, Path(options.target), options.model, options.replace_lessons)
    except ContentError as error:
        print(f"role-content: {error}", file=sys.stderr)
        return 1
    return 0


if __name__ == "__main__":
    sys.exit(main())
