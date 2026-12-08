#!/usr/bin/env bash
# build.sh - builds the PayPlay module once: mvn -q -Dmaven.test.skip=true package (from the project root).
#
# Usage (from week-05):  bash scripts/build.sh
# Needs JDK 21 and Maven (whatever 'java' and 'mvn' are on PATH; JAVA_HOME is never read or changed) and, on the first run, internet
# access so Maven can download the pinned dependencies. No Maven Wrapper is committed.
# Expected artefacts (printed, and checked after the build):
#   target/payplay.jar                                      Spring Boot repackaged jar (java -jar, REST 20501)
#   target/classes/com/senior/payplay/lab/Cli.class         lab tools (java -cp target/classes, JDK classes only)
# Idempotent: running it again rebuilds only what Maven finds changed. The artefacts are touched afterwards so that lib.sh ensure_built
# (which compares source and pom.xml times with the artefacts) does not rebuild an unchanged tree.
# Tests are neither compiled nor run here (-Dmaven.test.skip=true, so a broken test source never blocks the lab); run them with: bash scripts/test.sh
# Exit status: 0 built and all artefacts present; 1 build failed or an artefact is missing.
set -euo pipefail
. "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"

case "${1:-}" in
  '') ;;
  -h|--help) usage_of "$0"; exit 0 ;;
  *) usage_of "$0" >&2; die "unknown option: $1" ;;
esac

require_java21
need_cmd mvn

log "building: mvn -q -Dmaven.test.skip=true package   (in $PROJECT_DIR)"
if ! ( cd "$PROJECT_DIR" && mvn -q -Dmaven.test.skip=true package ); then
  die "Maven build failed; see the output above (first run: internet access is needed; check C-01 in docs/17-VERIFICATION.md)"
fi

missing=0
while IFS= read -r art; do
  if [ -e "$art" ]; then
    touch "$art"
    log "artefact ok:      ${art#"$PROJECT_DIR"/}"
  else
    log "artefact MISSING: ${art#"$PROJECT_DIR"/}"
    missing=1
  fi
done < <(build_artefacts)
[ "$missing" -eq 0 ] || die "the build finished but some artefacts are missing (see above)"
log "build complete"
