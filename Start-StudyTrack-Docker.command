#!/bin/bash
# Starts the whole app (PostgreSQL, API, UI) with Docker Compose; it then shows in Docker Desktop.
# Double-click this file in Finder. If macOS asks, right-click it, choose Open, then Open.
cd "$(dirname "$0")" || exit 1
bash scripts/start-local.sh docker
status=$?
echo
read -r -p "Press Enter to close this window. " _
exit $status
