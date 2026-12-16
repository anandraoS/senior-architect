#!/usr/bin/env bash
# start.sh - starts ONE CoinLedger application in the background (127.0.0.1 only, cleartext HTTP). The two apps may run together.
#
# Usage (from week-08):
#   bash scripts/start.sh --app eventsourced|crud [--storage memory|jdbc] [--projection auto|manual] [--snapshot-every N]
#                         [--lab] [--heap 256m]
#
#   --app NAME            required: eventsourced (port 20801, jar apps/eventsourced/target/coinledger-eventsourced.jar) or
#                         crud (port 20802, jar apps/crud/target/coinledger-crud.jar)
#   --storage S           eventsourced ONLY: memory (default of the app) or jdbc (PostgreSQL 16 on 127.0.0.1:20202); passed as
#                         --coinledger.storage=S. jdbc needs the database (bash scripts/db-up.sh) and .run/db-password. For crud only
#                         memory is accepted (it has no database); jdbc is refused
#   --projection M        eventsourced ONLY: auto (a worker thread projects) or manual (nothing projects until a lab 'step');
#                         passed as --coinledger.projection.mode=M
#   --snapshot-every N    eventsourced ONLY: snapshot interval 0..1000 (0 turns snapshots off); passed as
#                         --coinledger.snapshot.every=N
#   --lab                 enable the /lab/** endpoints (--coinledger.lab.enabled=true); without it /lab/** answers 404
#   --heap 256m           -Xmx of the JVM (default CL_HEAP from the environment or .env, else 256m)
# There is no --port: the ports are fixed. Options that are not given are NOT passed: the application's own defaults apply.
#
# What it does, in order: validates every option VALUE (before anything is built, stopped or started; a bad value exits 1 at once);
# for jdbc requires .run/db-password (created by scripts/db-up.sh) and a database answering on 127.0.0.1:20202; REFUSES (exit 1) when
# a live pid file of this app exists (stop it first: bash scripts/stop.sh NAME) or when the port is already used by a process that is
# not ours; builds the app's jar when it is missing or stale (ensure_built); starts  java -jar apps/<name>/target/<jar>  with the
# settings as spring arguments; records .run/NAME.pid, NAME.log, NAME.lab and NAME.storage (memory or jdbc); waits at most 60 seconds
# for GET /actuator/health and prints one line:
#   started app=<n> storage=<memory|jdbc> lab=<true|false> url=http://127.0.0.1:<port>
# On failure it prints the last 30 log lines, stops what it started and exits 1. Exit status: 0 started, 1 any failure or refusal.
#
# ENVIRONMENT HYGIENE: the JVM starts with a cleaned environment: only PATH, HOME, LANG and TMPDIR are inherited, so no ambient
# SPRING_*, SERVER_*, COINLEDGER_*, CL_*, JAVA_TOOL_OPTIONS or JDK_JAVA_OPTIONS can change the behaviour. This is done by unsetting
# everything else inside a subshell right before exec (the effect of 'env -i') instead of 'env -i NAME=value java', because a value
# after 'env' would sit on a command line. Only non-secret settings are program arguments.
# SECRET: the database password goes to the JVM ONLY as the environment variable CL_DB_PASSWORD (read from .run/db-password), and only
# when the storage is jdbc. It is on no command line, in no URL and is never printed or logged. Same-user visibility through
# 'ps eww' and through the files under .run/ (mode 600) is an accepted local-lab residual risk (known defect 17, check C-17).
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
HEAP="${CL_HEAP:-}"
HEAP_SRC="script default"
if [ -n "$HEAP" ]; then HEAP_SRC="$(env_src CL_HEAP)"; else HEAP="256m"; fi
OPT_APP=""
OPT_STORAGE=""
OPT_PROJECTION=""
OPT_SNAPSHOT=""
OPT_LAB="false"

while [ $# -gt 0 ]; do
  case "$1" in
    --app) need_val "$@"; OPT_APP="$2"; shift 2 ;;
    --storage) need_val "$@"; OPT_STORAGE="$2"; shift 2 ;;
    --projection) need_val "$@"; OPT_PROJECTION="$2"; shift 2 ;;
    --snapshot-every) need_val "$@"; OPT_SNAPSHOT="$2"; shift 2 ;;
    --lab) OPT_LAB="true"; shift ;;
    --heap) need_val "$@"; HEAP="$2"; HEAP_SRC="flag --heap"; shift 2 ;;
    --port|--port=*) die "--port is not offered: the ports are fixed (20801, 20802)" ;;
    -h|--help) usage_of "$0"; exit 0 ;;
    *) usage_of "$0" >&2; die "unknown option: $1" ;;
  esac
done

# ---- 2. validation of every value (before anything is built, stopped or started)
[ -n "$OPT_APP" ] || { usage_of "$0" >&2; die "--app is required (one of: $APPS)"; }
is_app "$OPT_APP" || die "unknown app '$OPT_APP': --app must be one of: $APPS"
APP="$OPT_APP"
PORT="$(port_of "$APP")"
JAR_NAME="$(jar_name_of "$APP")"

STORAGE="memory"
if [ -n "$OPT_STORAGE" ]; then
  case "$OPT_STORAGE" in
    memory) STORAGE="memory" ;;
    jdbc)
      [ "$APP" = "eventsourced" ] || die "--storage jdbc is only valid for --app eventsourced (crud has no database)"
      STORAGE="jdbc"
      ;;
    *) die "--storage must be memory or jdbc (got: $OPT_STORAGE)" ;;
  esac
fi
if [ -n "$OPT_PROJECTION" ]; then
  [ "$APP" = "eventsourced" ] || die "--projection is only valid for --app eventsourced (got --app $APP)"
  case "$OPT_PROJECTION" in
    auto|manual) ;;
    *) die "--projection must be auto or manual (got: $OPT_PROJECTION)" ;;
  esac
fi
if [ -n "$OPT_SNAPSHOT" ]; then
  [ "$APP" = "eventsourced" ] || die "--snapshot-every is only valid for --app eventsourced (got --app $APP)"
  is_uint "$OPT_SNAPSHOT" || die "--snapshot-every must be an unsigned integer 0..1000 (got: $OPT_SNAPSHOT)"
  [ "$OPT_SNAPSHOT" -le 1000 ] || die "--snapshot-every must be at most 1000 (got: $OPT_SNAPSHOT)"
fi
printf '%s' "$HEAP" | grep -Eq '^[0-9]{1,5}[mMgG]$' || die "--heap must look like 256m or 2g"

DB_PW=""
if [ "$STORAGE" = "jdbc" ]; then
  [ -s "$DB_PASSWORD_FILE" ] || die "storage jdbc needs .run/db-password: start the database first with: bash scripts/db-up.sh"
  chmod 600 "$DB_PASSWORD_FILE" 2>/dev/null || true
  DB_PW="$(cat "$DB_PASSWORD_FILE")"
  printf '%s' "$DB_PW" | grep -Eq '^[A-Za-z0-9._-]{16,128}$' || die ".run/db-password has an unexpected format (letters, digits, dot, underscore, dash; 16..128 characters)"
  port_in_use "$DB_PORT" || die "storage jdbc needs the database on 127.0.0.1:$DB_PORT, which does not answer: bash scripts/db-up.sh"
fi

require_java21
need_cmd curl

mkdir -p "$RUN_DIR"
chmod 700 "$RUN_DIR" 2>/dev/null || true
VLOG="$RUN_DIR/$APP.log"
VPID="$RUN_DIR/$APP.pid"

# ---- 3. refuse to start twice: a live pid file of this app, or a port used by something that is not ours (nothing is stopped here)
LIVE=""
if LIVE="$(live_pid "$VPID" "$JAR_NAME")"; then
  die "app $APP is already running (pid $LIVE): stop it first with: bash scripts/stop.sh $APP"
fi
rm -f "$VPID"
if port_in_use "$PORT"; then
  log "ERROR: port $PORT is already in use by a process that is not ours (it has no live .run/$APP.pid). Stop that process or free the port:"
  port_owner_hint "$PORT"
  exit 1
fi

ensure_built "$APP"

# ---- 4. scrub the ambient environment of THIS script (exported variables only); the JVM gets a cleaned environment anyway
SCRUBBED=""
for _prefix in CL_ COINLEDGER_ SPRING_ SERVER_ MANAGEMENT_; do
  for _v in $(compgen -A export "$_prefix" || true); do
    case "$_v" in
      CL_HEAP) ;;   # consumed above as a tunable default, not "ignored"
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

# ---- 5. report: effective settings (never a secret)
log "effective app             = $APP"
log "effective storage         = $STORAGE"
if [ -n "$OPT_PROJECTION" ]; then log "effective projection mode = $OPT_PROJECTION"; elif [ "$APP" = "eventsourced" ]; then log "effective projection mode = application default"; fi
if [ -n "$OPT_SNAPSHOT" ]; then log "effective snapshot every  = $OPT_SNAPSHOT"; elif [ "$APP" = "eventsourced" ]; then log "effective snapshot every  = application default"; fi
log "effective lab endpoints   = $OPT_LAB"
log "effective heap            = $HEAP  (source: $HEAP_SRC)"
log "effective port            = $PORT (127.0.0.1 only, cleartext HTTP)"
if [ "$STORAGE" = "jdbc" ]; then
  log "database password         = from .run/db-password, handed to the JVM as environment variable CL_DB_PASSWORD only (never printed)"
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
    log "last 30 lines of .run/$APP.log:"
    tail -n 30 "$VLOG" >&2 || true
  fi
  bash "$PROJECT_DIR/scripts/stop.sh" "$APP" >/dev/null 2>&1 || true
  exit 1
}

# ---- 6. the JVM command: only non-secret settings (arrays are never empty: bash 3.2 fails on an empty array under set -u)
JAR_FILE="$(jar_rel "$APP")"
JVM_OPTS=("-Xmx$HEAP")
if [ -f "$PROJECT_DIR/.run/kafka.enabled" ]; then
  JVM_OPTS+=("-Dlab.kafka.enabled=true")
fi
APP_ARGS=("--server.port=$PORT" "--server.address=127.0.0.1" "--coinledger.lab.enabled=$OPT_LAB")
if [ "$APP" = "eventsourced" ]; then
  APP_ARGS+=("--coinledger.storage=$STORAGE")
  if [ -n "$OPT_PROJECTION" ]; then APP_ARGS+=("--coinledger.projection.mode=$OPT_PROJECTION"); fi
  if [ -n "$OPT_SNAPSHOT" ]; then APP_ARGS+=("--coinledger.snapshot.every=$OPT_SNAPSHOT"); fi
fi

: > "$VLOG"
rm -f "$VPID" "$RUN_DIR/$APP.storage" "$RUN_DIR/$APP.lab"
# If an ambient exported variable happens to have the name of one of this script's variables (APP, DB_PW, JAR_FILE, STORAGE ...), a
# plain assignment keeps it exported and the scrub in the subshell would unset it, so 'set -u' would then kill the subshell before java
# starts. 'export -n' drops the export attribute of OUR variables (their values stay) so that only foreign variables are scrubbed.
export -n APP PORT STORAGE JAR_NAME JAR_FILE JVM_OPTS APP_ARGS PROJECT_DIR LIB_DIR RUN_DIR VLOG VPID HEAP HEAP_SRC DB_PW OPT_APP OPT_STORAGE OPT_PROJECTION OPT_SNAPSHOT OPT_LAB LIVE SCRUBBED
# The environment is assembled inside a subshell that then exec's java, so the password lives only in that process's environment (never
# in an argument list). $! is the pid of the subshell, which becomes the JVM a moment later (exec nohup java is the same process).
(
  cd "$PROJECT_DIR"
  _scrub_environment
  if [ "$STORAGE" = "jdbc" ]; then
    export CL_DB_PASSWORD="$DB_PW"
  fi
  exec nohup java "${JVM_OPTS[@]}" -jar "$JAR_FILE" "${APP_ARGS[@]}" >> "$VLOG" 2>&1 < /dev/null
) &
PID_NEW="$!"
echo "$PID_NEW" > "$VPID"
DB_PW=""
unset DB_PW

printf '%s\n' "$STORAGE" > "$RUN_DIR/$APP.storage"
printf '%s\n' "$OPT_LAB" > "$RUN_DIR/$APP.lab"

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
  if ! app_pid "$APP" >/dev/null 2>&1; then
    # the recorded pid is the subshell that becomes java; accept it for the first 5 seconds, then insist on the jar name
    if ! kill -0 "$PID_NEW" 2>/dev/null || [ $(( $(date +%s) - START_TS )) -ge 5 ]; then break; fi
  fi
  if ready_now; then READY="true"; break; fi
  sleep 0.5
done

if [ "$READY" != "true" ]; then
  abort_start "app $APP did not become ready within 60 seconds (or exited); storage=$STORAGE"
fi

log "pid $PID_NEW, log .run/$APP.log (stop with: bash scripts/stop.sh $APP)"
printf 'started app=%s storage=%s lab=%s url=http://127.0.0.1:%s\n' "$APP" "$STORAGE" "$OPT_LAB" "$PORT"
exit 0
