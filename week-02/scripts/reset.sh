#!/usr/bin/env bash
# reset.sh - DESTRUCTIVE: stops both application instances and the database container, removes THIS project's Compose containers,
# network and the data volume phonerush-w02-pgdata ('docker compose -p phonerush-w02 down -v'), and deletes the .run folder (logs, pid
# files, admin token, generated database passwords, JFR files, dumps, results). Opt-in only.
#
# Usage (from week-02):  bash scripts/reset.sh --yes
# Safety: without --yes nothing happens. Docker is only ever addressed with -p phonerush-w02 (never 'docker system prune', never another
# container, image, volume or network). The folder to delete is resolved with 'pwd -P' and must equal <project>/.run exactly; symbolic
# links and any other location are refused. target/ and the sources are kept. If 'down -v' FAILS, nothing is deleted (exit 1), because the
# volume would otherwise outlive the passwords stored in .run; without docker installed the .run folder is simply deleted.
set -euo pipefail
. "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"

if [ "${1:-}" != "--yes" ]; then
  sed -n "2,10p" "$0" >&2
  echo "Refusing without --yes. This would remove the $COMPOSE_PROJECT containers and volume and delete: $RUN_DIR" >&2
  exit 1
fi
if [ -L "$RUN_DIR" ]; then
  die "$RUN_DIR is a symbolic link; refusing to delete it"
fi

bash "$PROJECT_DIR/scripts/stop.sh" --with-db || true

if command -v docker >/dev/null 2>&1 && docker compose version >/dev/null 2>&1; then
  load_db_passwords_for_teardown
  log "removing the $COMPOSE_PROJECT containers, network and volume (docker compose -p $COMPOSE_PROJECT down -v)"
  if ! dc down -v; then
    # Deleting .run now would destroy the database passwords while the data volume (initialised with them) survives: the next
    # db-up.sh would generate NEW passwords that the old volume does not accept. So stop here and leave .run untouched.
    log "ERROR: 'docker compose -p $COMPOSE_PROJECT down -v' failed (see above); .run/ was NOT deleted."
    log "Fix the cause (is Docker Desktop running?) and run 'bash scripts/reset.sh --yes' again, or remove the leftovers by hand"
    log "  docker compose -p $COMPOSE_PROJECT -f compose.yaml down -v   (and/or: docker volume rm $COMPOSE_PROJECT-pgdata)"
    log "and only then delete the .run folder."
    exit 1
  fi
else
  log "docker compose is not available: containers and volume were not touched"
fi

if [ ! -e "$RUN_DIR" ]; then
  log "no .run folder to delete"
  exit 0
fi
REAL="$(cd "$RUN_DIR" && pwd -P)"
EXPECTED="$(cd "$PROJECT_DIR" && pwd -P)/.run"
if [ "$REAL" != "$EXPECTED" ]; then
  die "refusing to delete unexpected path: $REAL (expected $EXPECTED)"
fi
rm -rf -- "$REAL"
log "removed $REAL"
