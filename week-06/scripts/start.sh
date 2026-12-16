#!/usr/bin/env bash
# start.sh - starts ONE PocketBank variant in the background (127.0.0.1 only, cleartext HTTP). The four variants may run together.
#
# Usage (from week-06):
#   bash scripts/start.sh --variant layered|clean|hexagonal|onion [--persistence jdbc|memory] [--lab] [--heap 256m]
#
#   --variant V        required: layered (port 20601), clean (20602), hexagonal (20603) or onion (20604)
#   --persistence P    jdbc or memory. Default: memory, except layered which is jdbc only. layered with memory is REFUSED here
#                      (its @Transactional service layer ties rollback to the JDBC transaction manager: ADR-003, ADR-007)
#   --lab              enable the /lab/** endpoints (pocketbank.lab.enabled=true); without it /lab/** answers 404
#   --heap 256m        -Xmx of the JVM (default PB_HEAP from the environment or .env, else 256m)
# There is no --port: the ports are fixed.
#
# What it does, in order: validates every option (before anything is built or stopped); for jdbc requires .run/db-password (created
# by scripts/db-up.sh) and a database answering on 127.0.0.1:20202; builds the variant's jar when it is missing or stale
# (ensure_built); stops a running instance of THIS variant; REFUSES to start when the port is in use by a process that is not ours;
# starts  java -jar variants/V/target/pocketbank-V.jar  with the settings as spring arguments (--server.port, --server.address,
# --pocketbank.persistence, --pocketbank.lab.enabled); records .run/V.pid, V.log, V.persistence, V.lab; waits at most 60 seconds for
# GET /actuator/health and prints one line:
#   started variant=<v> persistence=<p> lab=<true|false> url=http://127.0.0.1:<port>
# On failure it prints the last 30 log lines, stops what it started and exits 1. Exit status: 0 started, 1 any failure or refusal.
#
# ENVIRONMENT HYGIENE: the JVM starts with a cleaned environment: only PATH, HOME, LANG and TMPDIR are inherited, so no ambient
# SPRING_*, SERVER_*, PB_*, POCKETBANK_*, JAVA_TOOL_OPTIONS or JDK_JAVA_OPTIONS can change the behaviour. This is done by unsetting
# everything else inside a subshell right before exec (the effect of 'env -i') instead of 'env -i NAME=value java', because a value
# after 'env' would sit on a command line. Only non-secret settings are program arguments.
# SECRET: the database password goes to the JVM ONLY as the environment variable PB_DB_PASSWORD (read from .run/db-password), and only
# when the persistence is jdbc. It is on no command line, in no URL and is never printed or logged. Same-user visibility through
# 'ps eww' and through the files under .run/ (mode 600) is an accepted local-lab residual risk (known defect 5, check C-18).
set -euo pipefail
umask 077
. "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"

env_src() { # ENV_VAR_NAME -> ".env (NAME)" or "environment (NAME)" (the variable is known to be set)
  case " $ENV_FROM_FILE " in
    *" $1 "*) printf '.env (%s)' "$1" ;;
    *) printf 'environment (%s)' "$1" ;;
  esac
}

# ---- 1. tunable defaults from the environment or .env (read BEFORE the scrub), then the flags
HEAP="${PB_HEAP:-}"
HEAP_SRC="script default"
if [ -n "$HEAP" ]; then HEAP_SRC="$(env_src PB_HEAP)"; else HEAP="256m"; fi
OPT_VARIANT=""
OPT_PERSISTENCE=""
OPT_LAB="false"

while [ $# -gt 0 ]; do
  case "$1" in
    --variant) need_val "$@"; OPT_VARIANT="$2"; shift 2 ;;
    --persistence) need_val "$@"; OPT_PERSISTENCE="$2"; shift 2 ;;
    --lab) OPT_LAB="true"; shift ;;
    --heap) need_val "$@"; HEAP="$2"; HEAP_SRC="flag --heap"; shift 2 ;;
    --port|--port=*) die "--port is not offered: the ports are fixed (20601..20604)" ;;
    -h|--help) usage_of "$0"; exit 0 ;;
    *) usage_of "$0" >&2; die "unknown option: $1" ;;
  esac
done

# ---- 2. validation (before anything is built or stopped)
[ -n "$OPT_VARIANT" ] || { usage_of "$0" >&2; die "--variant is required (one of: $VARIANTS)"; }
is_variant "$OPT_VARIANT" || die "--variant must be one of: $VARIANTS (got: $OPT_VARIANT)"
VARIANT="$OPT_VARIANT"
PORT="$(port_of "$VARIANT")"
if [ -z "$OPT_PERSISTENCE" ]; then
  PERSISTENCE="$(default_persistence "$VARIANT")"
  PERSISTENCE_SRC="default for $VARIANT"
else
  PERSISTENCE="$OPT_PERSISTENCE"
  PERSISTENCE_SRC="flag --persistence"
fi
case "$PERSISTENCE" in
  jdbc|memory) ;;
  *) die "--persistence must be jdbc or memory (got: $PERSISTENCE)" ;;
esac
if [ "$VARIANT" = "layered" ] && [ "$PERSISTENCE" = "memory" ]; then
  die "layered supports only --persistence jdbc: its @Transactional service layer ties rollback to the JDBC transaction manager (ADR-003, ADR-007). Use clean, hexagonal or onion for memory."
fi
printf '%s' "$HEAP" | grep -Eq '^[0-9]{1,5}[mMgG]$' || die "--heap must look like 256m or 2g"

DB_PW=""
if [ "$PERSISTENCE" = "jdbc" ]; then
  [ -s "$DB_PASSWORD_FILE" ] || die "persistence jdbc needs .run/db-password: start the database first with: bash scripts/db-up.sh"
  chmod 600 "$DB_PASSWORD_FILE" 2>/dev/null || true
  DB_PW="$(cat "$DB_PASSWORD_FILE")"
  printf '%s' "$DB_PW" | grep -Eq '^[A-Za-z0-9._-]{16,128}$' || die ".run/db-password has an unexpected format (letters, digits, dot, underscore, dash; 16..128 characters)"
  port_in_use "$DB_PORT" || die "persistence jdbc needs the database on 127.0.0.1:$DB_PORT, which does not answer: bash scripts/db-up.sh"
fi

require_java21
need_cmd curl
ensure_built "$VARIANT"

# ---- 3. scrub the ambient environment of THIS script (exported variables only); the JVM gets a cleaned environment anyway
SCRUBBED=""
for _prefix in PB_ SPRING_ SERVER_ MANAGEMENT_ POCKETBANK_; do
  for _v in $(compgen -A export "$_prefix" || true); do
    case "$_v" in
      PB_HEAP) ;;   # consumed above as a tunable default, not "ignored"
      *) SCRUBBED="$SCRUBBED $_v" ;;
    esac
    unset "$_v"
  done
done
for _v in JAVA_TOOL_OPTIONS JDK_JAVA_OPTIONS _JAVA_OPTIONS; do
  if [ -n "${!_v:-}" ]; then
    SCRUBBED="$SCRUBBED $_v"
    unset "$_v"
  fi
done

mkdir -p "$RUN_DIR"
chmod 700 "$RUN_DIR" 2>/dev/null || true
VLOG="$RUN_DIR/$VARIANT.log"
VPID="$RUN_DIR/$VARIANT.pid"

# ---- 4. stop a running instance of this variant, then refuse to start when the port is used by something that is not ours
bash "$PROJECT_DIR/scripts/stop.sh" "$VARIANT" || true
if port_in_use "$PORT"; then
  log "ERROR: port $PORT is already in use by a process that is not ours (it has no matching .run/$VARIANT.pid). Stop that process or free the port:"
  port_owner_hint "$PORT"
  exit 1
fi

# ---- 5. report: effective settings (never a secret)
log "effective variant         = $VARIANT"
log "effective persistence     = $PERSISTENCE ($PERSISTENCE_SRC)"
log "effective lab endpoints   = $OPT_LAB"
log "effective heap            = $HEAP  (source: $HEAP_SRC)"
log "effective port            = $PORT (127.0.0.1 only, cleartext HTTP)"
if [ "$PERSISTENCE" = "jdbc" ]; then
  log "database password         = from .run/db-password, handed to the JVM as environment variable PB_DB_PASSWORD only (never printed)"
fi
if [ -n "$SCRUBBED" ]; then
  log "ignored inherited variables (names only, removed from this script; the JVM gets a cleaned environment):$SCRUBBED"
else
  log "ignored inherited variables: none"
fi

# abort_start <message>: prints the message and the last 30 log lines, stops what this call started, exits 1.
abort_start() {
  log "$1"
  if [ -f "$VLOG" ]; then
    log "last 30 lines of .run/$VARIANT.log:"
    tail -n 30 "$VLOG" >&2 || true
  fi
  bash "$PROJECT_DIR/scripts/stop.sh" "$VARIANT" >/dev/null 2>&1 || true
  exit 1
}

# ---- 6. the JVM command: only non-secret settings (arrays are never empty: bash 3.2 fails on an empty array under set -u)
JAR_FILE="$(jar_rel "$VARIANT")"
JVM_OPTS=("-Xmx$HEAP")
if [ -f "$PROJECT_DIR/.run/kafka.enabled" ]; then
  JVM_OPTS+=("-Dlab.kafka.enabled=true")
fi
APP_ARGS=("--server.port=$PORT" "--server.address=127.0.0.1" "--pocketbank.persistence=$PERSISTENCE" "--pocketbank.lab.enabled=$OPT_LAB")

: > "$VLOG"
rm -f "$VPID" "$RUN_DIR/$VARIANT.persistence" "$RUN_DIR/$VARIANT.lab"
# If an ambient exported variable happens to have the name of one of this script's variables (DB_PW, JAR_FILE, PERSISTENCE ...), a plain
# assignment keeps it exported and the scrub in the subshell would unset it, so 'set -u' would then kill the subshell before java
# starts. 'export -n' drops the export attribute of OUR variables (their values stay) so that only foreign variables are scrubbed.
export -n DB_PW JAR_FILE JVM_OPTS APP_ARGS PROJECT_DIR VLOG PERSISTENCE
# The environment is assembled inside a subshell that then exec's java, so the password lives only in that process's environment (never
# in an argument list). $! is the pid of the subshell, which becomes the JVM a moment later (exec nohup java is the same process).
(
  cd "$PROJECT_DIR"
  _scrub_environment
  if [ "$PERSISTENCE" = "jdbc" ]; then
    export PB_DB_PASSWORD="$DB_PW"
  fi
  exec nohup java "${JVM_OPTS[@]}" -jar "$JAR_FILE" "${APP_ARGS[@]}" >> "$VLOG" 2>&1 < /dev/null
) &
PID_NEW="$!"
echo "$PID_NEW" > "$VPID"
DB_PW=""
unset DB_PW

printf '%s\n' "$PERSISTENCE" > "$RUN_DIR/$VARIANT.persistence"
printf '%s\n' "$OPT_LAB" > "$RUN_DIR/$VARIANT.lab"

# ---- 7. bounded wait (60 s): GET /actuator/health answers UP
ready_now() {
  local body
  body="$(curl -sS --max-time 2 "http://127.0.0.1:$PORT/actuator/health" 2>/dev/null || true)"
  printf '%s' "$body" | grep -Eq '"status" *: *"UP"'
}

START_TS="$(date +%s)"
DEADLINE=$((START_TS + 60))
READY="false"
while [ "$(date +%s)" -lt "$DEADLINE" ]; do
  if ! variant_pid "$VARIANT" >/dev/null 2>&1; then
    # the recorded pid is the subshell that becomes java; accept it for the first 5 seconds, then insist on the jar name
    if ! kill -0 "$PID_NEW" 2>/dev/null || [ $(( $(date +%s) - START_TS )) -ge 5 ]; then break; fi
  fi
  if ready_now; then READY="true"; break; fi
  sleep 0.5
done

if [ "$READY" != "true" ]; then
  abort_start "variant $VARIANT did not become ready within 60 seconds (or exited); persistence=$PERSISTENCE"
fi

log "pid $PID_NEW, log .run/$VARIANT.log (stop with: bash scripts/stop.sh $VARIANT)"
printf 'started variant=%s persistence=%s lab=%s url=http://127.0.0.1:%s\n' "$VARIANT" "$PERSISTENCE" "$OPT_LAB" "$PORT"
exit 0
