#!/bin/bash
# Starts the whole app (PostgreSQL, API, UI) in Docker Desktop's Kubernetes and shows its address.
# Double-click this file in Finder. If macOS asks, right-click it, choose Open, then Open.
cd "$(dirname "$0")" || exit 1
bash scripts/start-local.sh k8s
status=$?
echo
read -r -p "Press Enter to close this window. " _
exit $status
