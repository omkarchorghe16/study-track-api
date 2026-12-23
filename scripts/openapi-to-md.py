#!/usr/bin/env python3
"""Write docs/api-reference.md, a compact endpoint table, from docs/openapi.json (the generated OpenAPI document).

    python3 scripts/openapi-to-md.py            write docs/api-reference.md
    python3 scripts/openapi-to-md.py --check    exit 1 if docs/api-reference.md is out of date

The output has one table per tag: method, path, summary, parameters (* = required), request body and response codes.
Do not edit docs/api-reference.md by hand; change the @Operation annotations, refresh docs/openapi.json
(mvn test -Dtest=OpenApiSnapshotTest -Dopenapi.update=true) and run this script.
"""
import json
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
SOURCE = ROOT / "docs" / "openapi.json"
TARGET = ROOT / "docs" / "api-reference.md"
METHODS = ["get", "post", "put", "patch", "delete"]


def ref_name(schema):
    if not schema:
        return ""
    if "$ref" in schema:
        return schema["$ref"].rsplit("/", 1)[-1]
    if schema.get("type") == "array":
        return ref_name(schema.get("items")) + "[]"
    if "content" in schema:
        return ""
    return schema.get("format") or schema.get("type", "")


def body_of(operation):
    content = (operation.get("requestBody") or {}).get("content") or {}
    for media in content.values():
        return ref_name(media.get("schema"))
    return ""


def cell(text):
    return (text or "").replace("|", "\\|").replace("\n", " ").strip()


def render(document):
    info = document.get("info", {})
    groups = {}
    for path, item in document["paths"].items():
        for method in METHODS:
            operation = item.get(method)
            if operation:
                tag = (operation.get("tags") or ["Other"])[0]
                groups.setdefault(tag, []).append((path, METHODS.index(method), method, operation))
    out = [
        "# API reference",
        "",
        "Generated from `docs/openapi.json` by `scripts/openapi-to-md.py`. Do not edit by hand.",
        "",
        "**%s** (%s). %d endpoints. `*` marks a required parameter." % (
            info.get("title", ""), info.get("version", ""), sum(len(v) for v in groups.values())),
    ]
    for tag in sorted(groups):
        out += ["", "## " + tag, "", "| Method | Path | Summary | Parameters | Body | Responses |", "|---|---|---|---|---|---|"]
        for path, _, method, operation in sorted(groups[tag], key=lambda row: (row[0], row[1])):
            params = ", ".join(
                "%s%s (%s)" % (p["name"], "*" if p.get("required") else "", p["in"])
                for p in operation.get("parameters", []))
            codes = ", ".join(sorted(operation.get("responses", {})))
            out.append("| %s | `%s` | %s | %s | %s | %s |" % (
                method.upper(), path, cell(operation.get("summary")), cell(params), cell(body_of(operation)), codes))
    return "\n".join(out) + "\n"


def main():
    if not SOURCE.exists():
        print("missing %s" % SOURCE.relative_to(ROOT), file=sys.stderr)
        return 1
    text = render(json.loads(SOURCE.read_text()))
    if "--check" in sys.argv:
        if not TARGET.exists() or TARGET.read_text() != text:
            print("docs check: docs/api-reference.md is out of date; run: python3 scripts/openapi-to-md.py", file=sys.stderr)
            return 1
        return 0
    TARGET.write_text(text)
    print("wrote %s" % TARGET.relative_to(ROOT))
    return 0


if __name__ == "__main__":
    sys.exit(main())
