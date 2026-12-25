#!/usr/bin/env bash
# Dumps the local database and the uploaded images to backups/ (git-ignored). Restore: see docs/backup.md.
set -euo pipefail
cd "$(dirname "$0")/.."
# The value of KEY in .env, without executing the file.
read_env() { [ -f .env ] && sed -n "s/^$1=//p" .env | tail -1 || true; }
export PGPASSWORD="${LOCAL_DB_PASSWORD:-$(read_env LOCAL_DB_PASSWORD)}"
PGPASSWORD="${PGPASSWORD:-admin}"
stamp="$(date +%Y%m%d-%H%M%S)"
trap 'rm -f "backups/study_track-${stamp}.partial"' EXIT
mkdir -p backups && chmod 700 backups
pg_dump -h "${DB_HOST:-localhost}" -U "${DB_USER:-study_track}" -d "${DB_NAME:-study_track}" -Fc -f "backups/study_track-${stamp}.partial"
# Named .dump only once complete, so a failed run is never taken for a backup.
mv "backups/study_track-${stamp}.partial" "backups/study_track-${stamp}.dump"
if [ -d data ]; then tar -czf "backups/media-${stamp}.tar.gz" data; fi
# Keep the newest 7 of each kind. Only reached when this backup succeeded; folders in backups/ are left alone.
for kind in 'study_track-*.dump' 'media-*.tar.gz'; do
  find backups -maxdepth 1 -type f -name "$kind" | sort -r | tail -n +8 | while IFS= read -r old; do rm -f -- "$old"; done
done
echo "backups/study_track-${stamp}.dump"
