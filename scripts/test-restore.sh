#!/usr/bin/env bash
# Restores a dump into a throwaway PostgreSQL container and compares row counts with the live database. Needs Docker.
# Usage: scripts/test-restore.sh [dump file]   (default: the newest in backups/)
set -euo pipefail
cd "$(dirname "$0")/.."
dump="${1:-$(ls -t backups/*.dump | head -1)}"
read_env() { [ -f .env ] && sed -n "s/^$1=//p" .env | tail -1 || true; }
export PGPASSWORD="${LOCAL_DB_PASSWORD:-$(read_env LOCAL_DB_PASSWORD)}"
PGPASSWORD="${PGPASSWORD:-admin}"
name="study-track-restore-test-$$"
docker run -d --rm --name "$name" -e POSTGRES_HOST_AUTH_METHOD=trust postgres:16-alpine >/dev/null
trap 'docker rm -f "$name" >/dev/null 2>&1 || true' EXIT
for _ in $(seq 60); do docker exec "$name" pg_isready -q -h 127.0.0.1 -U postgres && break; sleep 1; done
docker exec "$name" createdb -U postgres restored
docker exec -i "$name" pg_restore -U postgres -d restored --no-owner --no-privileges --exit-on-error <"$dump"
counts="select string_agg(t || '=' || (xpath('/row/c/text()', query_to_xml('select count(*) c from study_track.' || t, false, true, '')))[1]::text, ' ' order by t) from (select tablename::text t from pg_tables where schemaname = 'study_track') tables"
restored="$(docker exec "$name" psql -U postgres -d restored -Atc "$counts")"
live="$(psql -h "${DB_HOST:-localhost}" -U "${DB_USER:-study_track}" -d "${DB_NAME:-study_track}" -Atc "$counts")"
if [ "$restored" = "$live" ]; then
  echo "restore test ok: $(echo "$live" | wc -w | tr -d ' ') tables, row counts match"
else
  echo "restore test FAILED (or the database changed since the dump)"
  diff <(tr ' ' '\n' <<<"$live") <(tr ' ' '\n' <<<"$restored") || true
  exit 1
fi
