#!/usr/bin/env bash
# Checks that the docs match the code. Run from the repository root: bash scripts/check-docs.sh [base-ref]
#   1. every *Controller.java is listed in docs/code-map.md
#   2. every Flyway migration (none here yet; checked if the directory appears) is listed in docs/code-map.md
#   3. every relative link in README.md and docs/*.md points at a file that exists
#   4. docs/api-reference.md matches docs/openapi.json (when scripts/openapi-to-md.py exists)
#   5. with a base ref (pull requests, e.g. origin/main): a changed controller or migration needs a changed
#      docs/code-map.md
set -uo pipefail
cd "$(dirname "$0")/.."

map=docs/code-map.md
fail=0
problem() { printf 'docs check: %s\n' "$1" >&2; fail=1; }

# 1. controllers
while read -r file; do
  grep -qF "$(basename "$file" .java)" "$map" || problem "controller $file is not in $map"
done < <(find src/main/java -name '*Controller.java' 2>/dev/null | sort)

# 2. migrations
if [[ -d src/main/resources/db/migration ]]; then
  for file in src/main/resources/db/migration/*.sql; do
    grep -qF "$(basename "$file")" "$map" || problem "migration $file is not in $map"
  done
fi

# 3. links
for doc in README.md docs/*.md; do
  while read -r link; do
    target=${link%%#*}
    [[ -z "$target" ]] && continue
    [[ -e "$(dirname "$doc")/$target" ]] || problem "$doc links to $link, which does not exist"
  done < <(grep -oE '\]\([^)#:]+(#[^)]*)?\)' "$doc" | sed -E 's/^\]\(//; s/\)$//')
done

# 4. generated API reference
if [[ -f scripts/openapi-to-md.py && -f docs/openapi.json ]]; then
  python3 scripts/openapi-to-md.py --check || fail=1
fi

# 5. changed code needs a changed map
if [[ -n "${1:-}" ]]; then
  changed=$(git diff --name-only "$1"...HEAD 2>/dev/null) || { problem "cannot compare with $1"; changed=''; }
  if grep -qE '(Controller\.java|db/migration/.*\.sql)$' <<<"$changed" && ! grep -qxF "$map" <<<"$changed"; then
    problem "a controller or migration changed, but $map did not; update it (see docs/INDEX.md)"
  fi
fi

[[ $fail -eq 0 ]] && echo 'docs check: ok'
exit $fail
