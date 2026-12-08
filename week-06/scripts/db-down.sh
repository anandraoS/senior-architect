#!/usr/bin/env bash
# db-down.sh - stops and removes the PostgreSQL container of this project (docker compose -p pocketbank-w06 down). Idempotent.
#
# Usage (from week-06):  bash scripts/db-down.sh [--volumes]
#   (default)   the container and its network are removed, the data volume pocketbank-w06-pgdata is KEPT: the next db-up.sh starts
#               with the same data and the same passwords (.run/db-password and .run/db-admin-password are kept as well)
#   --volumes   also removes the volume pocketbank-w06-pgdata: all data of the four schemas is lost and the next db-up.sh runs the init
#               script again (role and schemas are recreated with the password in .run/db-password)
# Only this Compose project is addressed (-p pocketbank-w06); nothing here prunes or removes any other container, image, network or
# volume, and the running application variants are not touched (stop them with: bash scripts/stop.sh all).
# Exit status: 0 done; 1 refused or failed.
set -euo pipefail
. "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"

VOLUMES="false"
case "${1:-}" in
  '') ;;
  --volumes) VOLUMES="true" ;;
  -h|--help) usage_of "$0"; exit 0 ;;
  *) usage_of "$0" >&2; die "unknown option: $1" ;;
esac
[ "$#" -le 1 ] || die "at most one option is accepted"

need_docker
[ -f "$PROJECT_DIR/compose.yaml" ] || die "compose.yaml not found in $PROJECT_DIR"

if [ "$VOLUMES" = "true" ]; then
  log "removing the container AND the volume pocketbank-w06-pgdata (all database data of this lab is deleted)"
  dc down --volumes >/dev/null || die "docker compose down --volumes failed (see the message above)"
else
  log "removing the container (the volume pocketbank-w06-pgdata is kept)"
  dc down >/dev/null || die "docker compose down failed (see the message above)"
fi
log "done"
