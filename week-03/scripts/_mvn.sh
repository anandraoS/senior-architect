#!/usr/bin/env bash
# _mvn.sh - runs Maven inside the project folder, preferring a Maven Wrapper when one has been generated.
#
# Usage (from week-03):  bash scripts/_mvn.sh <maven arguments>
#   bash scripts/_mvn.sh -q -Dmaven.test.skip=true package     (also skips test COMPILATION; lib.sh uses exactly this)
#
# No wrapper is committed (binary wrapper files are never fabricated). Generate it once on the Mac, after checking
# 'mvn -v' prints Maven 3.9.x on Java 21:  mvn -N wrapper:wrapper -Dmaven=3.9.9   (see docs/02-SETUP.md).
set -euo pipefail
PROJECT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$PROJECT_DIR"
if [ -f "./mvnw" ]; then
  echo "[pocketbank] using the Maven Wrapper ./mvnw" >&2
  exec bash ./mvnw "$@"
fi
if ! command -v mvn >/dev/null 2>&1; then
  echo "[pocketbank] ERROR: Maven (mvn) was not found on PATH and there is no ./mvnw" >&2
  exit 1
fi
echo "[pocketbank] using installed Maven: $(command -v mvn)" >&2
exec mvn "$@"
