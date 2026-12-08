#!/usr/bin/env bash
# reset.sh - DESTRUCTIVE (local only): stops the PayPlay application and deletes the .run folder (pid file, logs, webhook secret, admin
# token, results). Opt-in only.
#
# Usage (from week-05):  bash scripts/reset.sh --yes
# Safety: without --yes nothing happens (exit 1). The folder to delete must be a real directory (not a symbolic link) whose real path,
# resolved with 'pwd -P', equals <project>/.run exactly, and the working copy must look like this project (pom.xml and
# src/main/java/com/senior/payplay exist); any other location is refused. target/ (the build) and the sources are kept; nothing outside
# .run is touched. There is no database and no container in this project.
# Exit status: 0 done (or nothing to delete); 1 refused or failed.
set -euo pipefail
. "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"

if [ "${1:-}" != "--yes" ]; then
  usage_of "$0" >&2
  echo "Refusing without --yes. This would stop the application and delete: $RUN_DIR" >&2
  exit 1
fi
if [ ! -f "$PROJECT_DIR/pom.xml" ] || [ ! -d "$PROJECT_DIR/src/main/java/com/senior/payplay" ]; then
  die "$PROJECT_DIR does not look like the week-05 project folder (pom.xml or src/main/java/com/senior/payplay missing); refusing to delete anything"
fi
if [ -L "$RUN_DIR" ]; then
  die "$RUN_DIR is a symbolic link; refusing to delete it"
fi

bash "$PROJECT_DIR/scripts/stop.sh" || true

if [ ! -e "$RUN_DIR" ]; then
  log "no .run folder to delete"
  exit 0
fi
if [ ! -d "$RUN_DIR" ]; then
  die "$RUN_DIR is not a directory; refusing to delete it"
fi
REAL="$(cd "$RUN_DIR" && pwd -P)"
EXPECTED="$(cd "$PROJECT_DIR" && pwd -P)/.run"
if [ "$REAL" != "$EXPECTED" ]; then
  die "refusing to delete unexpected path: $REAL (expected $EXPECTED)"
fi
rm -rf -- "$REAL"
log "removed $REAL"
