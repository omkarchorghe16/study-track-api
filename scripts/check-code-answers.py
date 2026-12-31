#!/usr/bin/env python3
"""Run the code of "What does this print?" questions and compare the real result with the stored answer.

    python3 scripts/check-code-answers.py                                   questions waiting for approval
    python3 scripts/check-code-answers.py --role "Software Architect"       every question of a role, approved ones too
    python3 scripts/check-code-answers.py --id 973 --id 1181                these questions
    python3 scripts/check-code-answers.py --folder role-content/<role>      files that are not saved yet

It only reads from a running API (--api, default http://localhost:8088/api/v1) and changes nothing. It runs Java, Python,
JavaScript and SQL; everything else is listed as not run. The code may come from an AI, so each program runs in macOS's
sandbox: no network (so no database or API either), no reading of your files, writing only in its own temporary folder, a time
limit. SQL runs on a new, empty PostgreSQL server in that folder, which is gone afterwards; the study_track database cannot be
reached from it.

OK means that every printed line stands in the answer, in order; for SQL, every value of the results, and no other number. CHECK means that it does not, or that the program failed
in a way the answer does not mention; the answer may still be right in other words, so a person decides. Exit code 1 when
there is something to check.
"""
import argparse
import importlib.util
import os
import re
import shutil
import signal
import subprocess
import sys
import tempfile
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
LANGUAGES = {"java": "java", "python": "python", "py": "python", "javascript": "javascript", "js": "javascript",
             "sql": "sql", "postgresql": "sql"}
ASKS_FOR_OUTPUT = re.compile(r"\b(prints?|printed|outputs?|logs?|logged|displays?|displayed)\b", re.IGNORECASE)
TYPE_DECLARATION = re.compile(r"\b(?:class|record|interface|enum)\s+(\w+)")
MAIN = re.compile(r"\bstatic\s+void\s+main\s*\(")
PUBLIC_TYPE = re.compile(r"^public\s+(?=(?:(?:final|abstract|sealed|non-sealed)\s+)*(?:class|record|interface|enum)\s+(\w+))", re.MULTILINE)
LOOSE_METHOD = re.compile(r"^(?!(?:if|for|while|switch|try|do|else|synchronized)\b)\w[\w<>\[\], ]* \w+\([^;]*\)[^;]*\{\s*$", re.MULTILINE)
LOG_LINE = re.compile(r"^(\d{2}:\d{2}:\d{2}\.\d{3} \[|\d{4}-\d{2}-\d{2}T\S+\s+(TRACE|DEBUG|INFO|WARN|ERROR) ).*\n?", re.MULTILINE)
MISSING = re.compile(r"symbol:\s+(class|variable|method) (\w+)|error: package ([\w.]+) does not exist")
BROWSER_ONLY = re.compile(r"ReferenceError: (document|window|localStorage|sessionStorage|navigator|location|alert) is not defined")
NOT_INSTALLED = re.compile(r"ModuleNotFoundError: No module named '([\w.]+)'|Cannot find (?:module|package) '([^']+)'")
OTHER_DATABASE = re.compile(r"\b(MySQL|MariaDB|Oracle|SQL Server|SQLite)\b", re.IGNORECASE)
NO_ROWS = re.compile(r"\b(no rows?|zero rows|0 rows|nothing|empty|no results?)\b", re.IGNORECASE)
TELLS_OF_ERROR = re.compile(r"error|fail|violat|refuse|reject|abort|not allowed|exception", re.IGNORECASE)
BETWEEN_VALUES = "\x1f"
# A new server for one script. It listens on a socket in the folder only, and psql goes on after an error.
RUN_SQL = """
"$BIN/initdb" -D db -U learner --auth=trust --encoding=UTF8 --no-sync >init.log 2>&1 || { cat init.log >&2; exit 90; }
"$BIN/postgres" -D db -k "$PWD" -c listen_addresses= -c fsync=off -c shared_buffers=16MB >server.log 2>&1 &
server=$!
until "$BIN/pg_isready" -q -h "$PWD"; do
  kill -0 $server 2>/dev/null || { cat server.log >&2; exit 91; }
  sleep 0.1
done
PGOPTIONS="-c statement_timeout=5s" "$BIN/psql" -X -q -A -F "$1" -P null=NULL -h "$PWD" -U learner -d postgres -f script.sql
status=$?
kill -INT $server
wait $server
exit $status
"""
SECONDS, MOST_OUTPUT = 20, 4000


def load_role_content():
    """The sibling script; its name has a dash, so it cannot be imported by name."""
    spec = importlib.util.spec_from_file_location("role_content", ROOT / "scripts/role-content.py")
    module = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(module)
    return module


role_content = load_role_content()


class NotRunnable(Exception):
    pass


# ---- Which questions ----

def is_candidate(question):
    if "```" not in question["question"]:
        return False
    if question["type"] != "MULTIPLE_CHOICE":
        return question["type"] == "CODE_OUTPUT"
    asked = outside_code(question["question"])
    return bool(ASKS_FOR_OUTPUT.search(asked) or "```sql" in question["question"] and re.search(r"\breturn", asked))


def collect(api, options):
    """[(where, question)] in the order they are stored."""
    if options.folder:
        _, topics = role_content.read_folder(Path(options.folder))
        found = [(f"{topic['topic']} > {place['subtopic']}", question)
                 for topic in topics for place in topic["places"] for question in place["questions"]]
    elif options.id:
        found = [("question", api.call("GET", f"/admin/catalog/questions/{each}")) for each in options.id]
    elif options.role:
        found = [(f"{topic['name']} > {subtopic['path']}", question)
                 for topic in api.role_topics(options.role).values()
                 for subtopic in api.call("GET", f"/admin/catalog/topics/{topic['id']}/content")
                 for question in subtopic["questions"]]
    else:
        found = [(f"{group['role']} > {group['topic']} > {group['name']}", question)
                 for group in api.call("GET", "/admin/catalog/drafts/pending") for question in group["questions"]]
    return [(where, question) for where, question in found if is_candidate(question)]


def outside_code(text):
    return " ".join(text.split("```")[::2])


def code_of(text):
    """(language, code) of the only code block; the language comes from the fence."""
    blocks = re.findall(r"```(\w*)[^\n]*\n(.*?)```", text, re.DOTALL)
    if len(blocks) != 1:
        raise NotRunnable(f"{len(blocks)} code blocks")
    language, code = blocks[0]
    if language.lower() not in LANGUAGES:
        raise NotRunnable(language or "no language named")
    return LANGUAGES[language.lower()], code


def expected_of(question):
    """What the learner is told: for multiple choice the option marked right, else the answer."""
    options, right = question.get("options") or [], question.get("correctOption")
    if question["type"] == "MULTIPLE_CHOICE":
        if right is None or not 0 <= right < len(options):
            raise NotRunnable("the API gives no options; it is older than this script")
        return options[right]
    return question["answer"] or ""


# ---- Running ----

def sandbox_profile(folder, own_sockets):
    home = Path.home().resolve()
    return f"""(version 1)
(allow default)
(deny network*)
(deny file-write*)
(allow file-write* (subpath "{folder}") (literal "/dev/null"))
(deny file-read* (subpath "{home}"))
(allow file-read-metadata (literal "{home}") (literal "{home}/.m2"))
(allow file-read* (subpath "{home}/.m2/repository"))""" + (f"""
(allow network-bind network-inbound (local unix-socket (subpath "{folder}")))
(allow network-outbound (remote unix-socket (subpath "{folder}")))""" if own_sockets else "")


def run(command, folder, own_sockets=False, **variables):
    """(exit code, stdout, stderr); the whole process group is stopped when the time is up.

    With own_sockets the program may talk to itself over a socket file in its folder."""
    # A bare environment: nothing of this shell, such as keys, reaches the program.
    environment = {"PATH": "/usr/bin:/bin", "HOME": str(folder), "TMPDIR": str(folder), "LANG": "en_US.UTF-8",
                   **variables}
    process = subprocess.Popen(["/usr/bin/sandbox-exec", "-p", sandbox_profile(folder, own_sockets), *command], cwd=folder,
                               env=environment, stdin=subprocess.DEVNULL, stdout=subprocess.PIPE,
                               stderr=subprocess.PIPE, text=True, errors="replace", start_new_session=True)
    try:
        out, err = process.communicate(timeout=SECONDS)
    except subprocess.TimeoutExpired:
        os.killpg(process.pid, signal.SIGKILL)
        process.communicate()
        raise NotRunnable(f"still running after {SECONDS} seconds")
    return process.returncode, out, err


def program(name):
    found = shutil.which(name)
    if not found:
        raise NotRunnable(f"{name} is not installed")
    return str(Path(found).resolve())


def java_source(code):
    """(source, name of the class with main); loose statements are put into a main method."""
    if re.search(r"^\s*(open\s+)?module\s+[\w.]+\s*\{", code, re.MULTILINE):
        raise NotRunnable("several files with modules")
    main = MAIN.search(code)
    if main:
        depth, owner = 0, None
        for match in re.finditer(r"[{}]|" + TYPE_DECLARATION.pattern, code[:main.start()]):
            if match.group() == "{":
                depth += 1
            elif match.group() == "}":
                depth -= 1
            elif depth == 0:
                owner = match.group(1)
        if owner is None:
            raise NotRunnable("no class around main")
        package = re.search(r"^\s*package\s+([\w.]+)\s*;", code, re.MULTILINE)
        return code, (package.group(1) + "." if package else "") + owner
    if TYPE_DECLARATION.search(code) or "@" in code or LOOSE_METHOD.search(code):
        raise NotRunnable("Java without a main method")
    lines = code.split("\n")
    imports = [line for line in lines if line.startswith("import ")]
    rest = [line for line in lines if not line.startswith("import ")]
    usual = ["import java.util.*;", "import java.util.function.*;", "import java.util.stream.*;"]
    return "\n".join([*usual, *imports, "public class Snippet { public static void main(String[] args) throws Exception {",
                      *rest, "} }"]), "Snippet"


def java_class_path():
    """The API's own libraries, for examples with Spring, Jackson and so on. Made once, again after pom.xml changes."""
    saved, pom = ROOT / "target/check-code-answers.classpath", ROOT / "pom.xml"
    if not saved.is_file() or saved.stat().st_mtime < pom.stat().st_mtime:
        saved.parent.mkdir(exist_ok=True)
        result = subprocess.run(["mvn", "-q", "-f", str(pom), "dependency:build-classpath", "-DincludeScope=test",
                                 f"-Dmdep.outputFile={saved}"], capture_output=True, text=True)
        if result.returncode:
            raise role_content.ContentError(f"mvn dependency:build-classpath failed: {result.stdout[-500:]}")
    return saved.read_text(encoding="utf-8").strip()


def java_version():
    """The major version, such as "21"."""
    return subprocess.run([program("javac"), "-version"], capture_output=True, text=True).stdout.split()[1].split(".")[0]


def run_java(code, folder, class_path):
    source, main_class = java_source(code)
    public = PUBLIC_TYPE.findall(source)
    if len(public) > 1:
        # Shown as one text, but meant as one file each; in one file only one type may be public.
        source = PUBLIC_TYPE.sub("", source)
    path = folder / f"{public[0] if len(public) == 1 else 'Snippet'}.java"
    path.write_text(source, encoding="utf-8")
    small = ["-XX:-UsePerfData", "-Xmx256m"]
    compiler = [program("javac"), *(f"-J{each}" for each in small), "-parameters", "-proc:none", "-nowarn",
                "-cp", class_path, "-d", str(folder)]
    preview = []
    status, out, err = run([*compiler, str(path)], folder)
    if status and "--enable-preview" in err:
        preview = ["--enable-preview"]
        status, out, err = run([*compiler, *preview, "--source", java_version(), str(path)], folder)
    if status:
        # A fragment that leans on names it does not show; in a whole program an unknown variable is a real mistake.
        missing = {name or package for kind, name, package in MISSING.findall(err)
                   if kind in ("", "class") or main_class == "Snippet"}
        if missing:
            raise NotRunnable("not shown or not in the libraries: " + ", ".join(sorted(missing)))
        return status, "", "does not compile\n" + (out + err).replace(f"{folder}/", "")
    # Spring Boot: the sandbox has no network, so no web server.
    spring = ["-Dspring.main.banner-mode=off", "-Dspring.main.web-application-type=none",
              "-Dlogging.level.root=OFF", f"-Djava.io.tmpdir={folder}"]
    # Mockito cannot attach itself inside the sandbox, so it is given to the program at the start.
    mockito = [f"-javaagent:{jar}" for jar in class_path.split(os.pathsep)
               if "mockito" in code.lower() and re.search(r"/mockito-core-[\d.]+\.jar$", jar)]
    status, out, err = run([program("java"), *small, *spring, *mockito, *preview, "-cp", f"{folder}{os.pathsep}{class_path}", main_class], folder)
    return status, LOG_LINE.sub("", out) or out, err


def run_sql(code, folder):
    if re.search(r"/\*\s*B\s*\*/", code):
        raise NotRunnable("two sessions at the same time")
    (folder / "script.sql").write_text(code, encoding="utf-8")
    status, out, err = run(["/bin/sh", "-c", RUN_SQL, "run-sql", BETWEEN_VALUES], folder, own_sockets=True,
                           BIN=str(Path(program("postgres")).parent))
    if status:
        raise NotRunnable(f"PostgreSQL did not start: {err.strip()[-300:]}")
    missing = {name for name in re.findall(r'relation "([^"]+)" does not exist', err)
               if not re.search(rf'\b(table|view|into)\s+(if\s+not\s+exists\s+)?"?{re.escape(name)}\b', code, re.IGNORECASE)}
    if missing:
        raise NotRunnable("not shown: table " + ", ".join(sorted(missing)))
    if not results_of(out) and not err:
        raise NotRunnable("no query whose result could be compared")
    return status, out, re.sub(r"psql:script\.sql:(\d+): ", r"line \1: ", err)


def run_code(language, code, class_path):
    with tempfile.TemporaryDirectory(prefix="code-answer-") as name:
        folder = Path(name).resolve()
        if language == "java":
            return run_java(code, folder, class_path)
        if language == "sql":
            return run_sql(code, folder)
        if language == "javascript" and re.match(r"\s*db\.", code):
            raise NotRunnable("MongoDB shell")
        path = folder / ("snippet.py" if language == "python" else "snippet.js")
        path.write_text(code, encoding="utf-8")
        command = [program("python3"), "-I", "-B"] if language == "python" else [program("node")]
        return run([*command, str(path)], folder)


# ---- Comparing ----

def plain(text):
    """Words and signs only: no Markdown marks, one space between words, one kind of quotation mark."""
    text = re.sub(r"```\w*", " ", text).replace("`", " ").replace("’", "'").replace("“", '"').replace("”", '"')
    text = " ".join(text.split())
    # Node prints [ 1, 2 ] where people write [1, 2].
    return re.sub(r"(?<=[\[{(]) | (?=[\]})])", "", text)


def stands_in(line, text, start):
    """Where the line ends in the text, or -1. "8" does not stand in "18" or "8.5"."""
    before = r"(?<![\w.])" if re.match(r"\w", line) else ""
    after = r"(?!\w|\.\d)" if re.search(r"\w$", line) else ""
    match = re.compile(before + re.escape(line) + after).search(text, start)
    return match.end() if match else -1


def agrees(status, out, err, expected):
    """Whether the answer tells what really happened."""
    said = plain(expected)
    if status and err.startswith("does not compile"):
        return bool(re.search(r"compil", said, re.IGNORECASE))
    position = 0
    for line in filter(None, map(plain, out.split("\n"))):
        position = stands_in(line, said, position)
        if position < 0:
            return False
    if status:
        thrown = re.findall(r"\b(\w*(?:Exception|Error))\b", err)
        return any(name in said for name in thrown)
    return bool(out.strip()) or bool(re.search(r"\b(nothing|no output|empty|blank)\b", said, re.IGNORECASE))


def results_of(out):
    """The rows of every query, each row a list of values; psql ends each result with "(2 rows)"."""
    results, lines = [], []
    for line in out.split("\n"):
        if re.fullmatch(r"\(\d+ rows?\)", line):
            # The first line holds the column names.
            results.append([row.split(BETWEEN_VALUES) for row in lines[1:]])
            lines = []
        else:
            lines.append(line)
    return results


def tells_results(results, said):
    """Whether the text gives every value in order, says so when there are no rows, and holds no number besides them."""
    if any(not rows for rows in results) and not NO_ROWS.search(said):
        return False
    rest, position = "", 0
    for value in (value for rows in results for row in rows for value in row if value):
        spoken = {"t": ["t", "true"], "f": ["f", "false"], "NULL": ["NULL", "null"]}.get(value, [plain(value)])
        ends = [(end, len(each)) for each in spoken if (end := stands_in(each, said, position)) >= 0]
        if not ends:
            return False
        end, length = min(ends)
        rest += said[position:end - length] + " "
        position = end
    rest += said[position:]
    return not re.search(r"(?<![\w.])\d", re.sub(r"\b0 rows\b", "", rest))


def agrees_sql(out, err, question, expected):
    """The result stands in the first sentence or two; what follows explains it."""
    results = results_of(out)
    if err and not TELLS_OF_ERROR.search(outside_code(question) + expected):
        return False
    if not results:
        return bool(err)
    sentences = re.split(r"(?<=[.:]) ", plain(expected))
    last_only = re.search(r"\b(last|final)\b", outside_code(question), re.IGNORECASE)
    wanted = [results] + ([results[-1:]] if last_only else [])
    return any(tells_results(each, " ".join(sentences[:count])) for each in wanted for count in (1, 2, 3))


def check(question, class_path):
    """(verdict, reason or real result)"""
    try:
        language, code = code_of(question["question"])
        other = OTHER_DATABASE.search(outside_code(question["question"])) if language == "sql" else None
        if other:
            raise NotRunnable(f"written for {other.group(1)}")
        expected = expected_of(question)
        status, out, err = run_code(language, code, class_path)
    except NotRunnable as reason:
        return "NOT RUN", str(reason)
    if language == "sql":
        if agrees_sql(out, err, question["question"], expected):
            return "OK", ""
        return "CHECK", (out.replace(BETWEEN_VALUES, " | ").rstrip() + "\n" + err.strip()).strip()[:MOST_OUTPUT]
    if agrees(status, out, err, expected):
        return "OK", ""
    missing = NOT_INSTALLED.search(err) or BROWSER_ONLY.search(err)
    if status and missing:
        return "NOT RUN", "needs " + next(filter(None, missing.groups()))
    if status and "SocketException: Operation not permitted" in err:
        return "NOT RUN", "needs the network"
    real = out.rstrip()[:MOST_OUTPUT] or "(prints nothing)"
    if status:
        real += f"\n[ended with an error] {err.strip()[:600]}"
    return "CHECK", real


def indent(text):
    return "\n".join("      " + line for line in text.split("\n"))


def report(found, results, show_all):
    counts = {"OK": 0, "CHECK": 0, "NOT RUN": 0}
    for (where, question), (verdict, detail) in zip(found, results):
        counts[verdict] += 1
        if verdict == "OK" and not show_all:
            continue
        start = " ".join(outside_code(question["question"]).split())[:90]
        name = f"question {question['id']}" if question.get("id") else "question"
        print(f"{verdict}: {name} in {where}: {start}" + (f" ({detail})" if verdict == "NOT RUN" else ""))
        if verdict == "CHECK":
            print(f"    Real result:\n{indent(detail)}\n    Stored answer:\n{indent(expected_of(question))}\n")
    print(f"{len(found)} code questions: {counts['OK']} OK, {counts['CHECK']} to check, {counts['NOT RUN']} not run")
    return counts["CHECK"]


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    which = parser.add_mutually_exclusive_group()
    which.add_argument("--role", help="every code question of this role, approved ones too")
    which.add_argument("--id", type=int, action="append", help="one catalog question; may be given several times")
    which.add_argument("--folder", help="a role-content folder that is not saved yet")
    parser.add_argument("--api", default="http://localhost:8088/api/v1")
    parser.add_argument("--all", action="store_true", help="list the questions that are OK too")
    options = parser.parse_args()
    if not Path("/usr/bin/sandbox-exec").is_file():
        print("check-code-answers: needs macOS's sandbox-exec; without it the code would run unprotected", file=sys.stderr)
        return 2
    try:
        found = collect(role_content.Api(options.api), options)
        class_path = java_class_path() if any("```java\n" in each["question"] for _, each in found) else ""
    except role_content.ContentError as error:
        print(f"check-code-answers: {error}", file=sys.stderr)
        return 2
    with ThreadPoolExecutor(max_workers=4) as pool:
        results = list(pool.map(lambda each: check(each[1], class_path), found))
    return 1 if report(found, results, options.all) else 0


if __name__ == "__main__":
    sys.exit(main())
