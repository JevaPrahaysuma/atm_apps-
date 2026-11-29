#!/usr/bin/env bash
# Builds the application (downloading Maven via the wrapper on first run) and starts the ATM CLI.
# All state lives in memory, so every run starts with a fresh, empty bank.
set -euo pipefail

cd "$(dirname "$0")"

# Build output is only shown if the build fails, so the CLI starts with a clean screen.
if ! build_log="$(./mvnw --quiet --batch-mode -DskipTests package 2>&1)"; then
    echo "$build_log" >&2
    echo "Build failed, see the output above." >&2
    exit 1
fi

exec java -jar target/atm.jar
