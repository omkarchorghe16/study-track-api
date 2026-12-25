# Backups

```bash
bash scripts/backup-db.sh                    # writes backups/study_track-<time>.dump and data-<time>.tar.gz
bash scripts/test-restore.sh                 # restores the newest dump into a throwaway PostgreSQL and compares rows
```

`backups/` is not in git and is on the same disk as the database: copy it elsewhere to survive a lost disk.
Each successful run keeps the newest 7 database dumps and the newest 7 file archives and deletes older
ones; folders in `backups/` are left alone. Nothing runs on a schedule. Docker and Kubernetes use the same database, so this backup covers it; images uploaded
in Kubernetes stay in the pod's volume and are not included.

## The database password

The database on this machine uses `LOCAL_DB_PASSWORD` from `.env` (git-ignored). The API, these scripts and
`scripts/start-local.sh` read it; a saved connection in IntelliJ or pgAdmin needs it typed in.

## Restore for real

Stop the API first, then:

```bash
pg_restore -h localhost -U study_track -d study_track --clean --if-exists backups/study_track-<time>.dump
```
