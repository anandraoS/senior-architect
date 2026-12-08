#!/usr/bin/env bash
# build.sh - builds one or all PocketBank variants: mvn -q -f variants/V/pom.xml -Dmaven.test.skip=true package
#
# Usage (from week-06):  bash scripts/build.sh [layered|clean|hexagonal|onion|all]      (default: all)
# Needs JDK 21 and Maven (whatever 'java' and 'mvn' are on PATH; JAVA_HOME is never read or changed) and, on the first run, internet
# access so Maven can download the pinned dependencies (UNVERIFIED, checks C-01 and C-02: Spring Boot 4.0.0, ArchUnit 1.4.1).
# Every variant is its OWN Maven build (own pom.xml, own target/, no parent POM shared, no aggregation); the loop below runs four
# independent builds and keeps going after a failed one, so one broken variant does not hide the state of the others.
# Expected artefact per variant (printed, and checked after the build):
#   variants/<V>/target/pocketbank-<V>.jar        Spring Boot repackaged jar (java -jar)
# Tests are neither compiled nor run here (-Dmaven.test.skip=true, so a broken test source never blocks the lab); run them with:
#   bash scripts/test.sh
# The jars are touched after the build so that lib.sh ensure_built (which compares source and pom.xml times with the jar) does not
# rebuild an unchanged tree.
# Exit status: 0 every selected variant built and its jar is present; 1 a build failed or a jar is missing.
set -euo pipefail
. "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"

case "${1:-}" in
  -h|--help) usage_of "$0"; exit 0 ;;
esac
[ "$#" -le 1 ] || die "at most one argument is accepted (layered|clean|hexagonal|onion|all)"

SELECTED="$(variants_of "${1:-all}")"

require_java21
need_cmd mvn

FAILED=""
for v in $SELECTED; do
  pom="$PROJECT_DIR/variants/$v/pom.xml"
  [ -f "$pom" ] || die "missing $pom"
  log "$v: mvn -q -f variants/$v/pom.xml -Dmaven.test.skip=true package"
  if ! ( cd "$PROJECT_DIR" && mvn -q -f "$pom" -Dmaven.test.skip=true package ); then
    log "$v: Maven build FAILED (first run: internet access is needed; check C-01 in docs/17-VERIFICATION.md)"
    FAILED="$FAILED $v"
    continue
  fi
  art="$PROJECT_DIR/$(jar_rel "$v")"
  if [ -e "$art" ]; then
    touch "$art"
    log "$v: artefact ok:      $(jar_rel "$v")"
  else
    log "$v: artefact MISSING: $(jar_rel "$v")"
    FAILED="$FAILED $v"
  fi
done

if [ -n "$FAILED" ]; then
  die "build failed for:$FAILED (see the output above)"
fi
log "build complete: $SELECTED"
