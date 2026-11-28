#!/bin/bash
# Stops the whole app, in Docker and in Kubernetes. Your data is kept.
# Double-click this file in Finder. If macOS asks, right-click it, choose Open, then Open.
cd "$(dirname "$0")" || exit 1
bash scripts/start-local.sh stop
status=$?
echo
read -r -p "Press Enter to close this window. " _
exit $status
