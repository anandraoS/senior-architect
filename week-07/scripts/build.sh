#!/usr/bin/env bash
# build.sh - builds one or all OrderTown apps: mvn -q -f apps/<dir>/pom.xml -Dmaven.test.skip=true package
#
# Usage (from week-07):  bash scripts/build.sh [modular|baseline|fulfilment|all]      (default: all)
# The service is named 'fulfilment', its directory is apps/fulfilment-service.
# Needs JDK 21 and Maven (whatever 'java' and 'mvn' are on PATH; JAVA_HOME is never read or changed) and, on the first run, internet
# access so Maven can download the pinned dependencies (UNVERIFIED, checks C-01 and C-02: Spring Boot 4.0.0, ArchUnit 1.4.1).
# Every app is its OWN Maven build (own pom.xml, own target/, no parent POM shared, no aggregation); the loop below runs independent
# builds and keeps going after a failed one, so one broken app does not hide the state of the others.
# Expected artefact per app (printed, and checked after the build):
#   apps/modular/target/ordertown-modular.jar   apps/baseline/target/ordertown-baseline.jar
#   apps/fulfilment-service/target/fulfilment-service.jar
# Tests are neither compiled nor run here (-Dmaven.test.skip=true, so a broken test source never blocks the lab jars); run them with:
#   bash scripts/test.sh
# The jars are touched after the build so that lib.sh ensure_built (which compares source and pom.xml times with the jar) does not
# rebuild an unchanged tree.
# Exit status: 0 every selected app built and its jar is present; 1 a build failed or a jar is missing.
set -euo pipefail
. "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"

case "${1:-}" in
  -h|--help) usage_of "$0"; exit 0 ;;
esac
[ "$#" -le 1 ] || die "at most one argument is accepted (modular|baseline|fulfilment|all)"

SELECTED="$(apps_of "${1:-all}")"

require_java21
need_cmd mvn

FAILED=""
for a in $SELECTED; do
  dir="$(app_dir_of "$a")"
  pom="$PROJECT_DIR/$dir/pom.xml"
  [ -f "$pom" ] || die "missing $pom"
  log "$a: mvn -q -f $dir/pom.xml -Dmaven.test.skip=true package"
  if ! ( cd "$PROJECT_DIR" && mvn -q -f "$pom" -Dmaven.test.skip=true package ); then
    log "$a: Maven build FAILED (first run: internet access is needed; check C-01 in docs/17-VERIFICATION.md)"
    FAILED="$FAILED $a"
    continue
  fi
  art="$PROJECT_DIR/$(jar_rel "$a")"
  if [ -e "$art" ]; then
    touch "$art"
    log "$a: artefact ok:      $(jar_rel "$a")"
  else
    log "$a: artefact MISSING: $(jar_rel "$a")"
    FAILED="$FAILED $a"
  fi
done

if [ -n "$FAILED" ]; then
  die "build failed for:$FAILED (see the output above)"
fi
log "build complete: $SELECTED"
