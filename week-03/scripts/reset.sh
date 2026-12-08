#!/usr/bin/env bash
# reset.sh - DESTRUCTIVE: stops the application and the database containers, removes THIS project's Compose containers, network and
# data volumes pocketbank-w03-pgdata and pocketbank-w03-mongodata ('docker compose -p pocketbank-w03 --profile mongo down -v'), and deletes
# the .run folder (logs, pid files, admin token, generated database passwords, Mongo root password and keyfile content, JFR files,
# dumps, results). Opt-in only.
#
# Usage (from week-03):  bash scripts/reset.sh --yes
# Safety: without --yes nothing happens. Docker is only ever addressed with -p pocketbank-w03 and the two volume names above (never
# 'docker system prune', never another container, image, volume or network). The folder to delete is resolved with 'pwd -P' and must
# equal <project>/.run exactly; symbolic links and any other location are refused. target/ and the sources are kept. If 'down -v' or the
# removal of the Mongo volume FAILS, nothing is deleted (exit 1), because the volume would otherwise outlive the secrets stored in .run;
# without docker installed the .run folder is simply deleted.
set -euo pipefail
. "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"

if [ "${1:-}" != "--yes" ]; then
  sed -n "2,12p" "$0" >&2
  echo "Refusing without --yes. This would remove the $COMPOSE_PROJECT containers and volumes and delete: $RUN_DIR" >&2
  exit 1
fi
if [ -L "$RUN_DIR" ]; then
  die "$RUN_DIR is a symbolic link; refusing to delete it"
fi

bash "$PROJECT_DIR/scripts/stop.sh" --with-db || true

if command -v docker >/dev/null 2>&1 && docker compose version >/dev/null 2>&1; then
  load_db_passwords_for_teardown
  log "removing the $COMPOSE_PROJECT containers, network and volumes (docker compose -p $COMPOSE_PROJECT --profile mongo down -v --remove-orphans)"
  if ! dc --profile mongo down -v --remove-orphans; then
    # Deleting .run now would destroy the database passwords while the data volume (initialised with them) survives: the next
    # db-up.sh would generate NEW passwords that the old volume does not accept. So stop here and leave .run untouched.
    log "ERROR: 'docker compose -p $COMPOSE_PROJECT --profile mongo down -v' failed (see above); .run/ was NOT deleted."
    log "Fix the cause (is Docker Desktop running?) and run 'bash scripts/reset.sh --yes' again, or remove the leftovers by hand"
    log "  docker compose -p $COMPOSE_PROJECT -f compose.yaml --profile mongo down -v   (and/or: docker volume rm $COMPOSE_PROJECT-pgdata $COMPOSE_PROJECT-mongodata)"
    log "and only then delete the .run folder."
    exit 1
  fi
  # 'down -v' may leave a named volume of a service whose profile was inactive when it was created; remove the two exact names.
  for _vol in "$COMPOSE_PROJECT-pgdata" "$COMPOSE_PROJECT-mongodata"; do
    if docker volume inspect "$_vol" >/dev/null 2>&1; then
      log "removing leftover volume $_vol"
      if ! docker volume rm "$_vol" >/dev/null; then
        log "ERROR: could not remove volume $_vol (is a container still using it?); .run/ was NOT deleted."
        exit 1
      fi
    fi
  done
else
  log "docker compose is not available: containers and volumes were not touched"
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
