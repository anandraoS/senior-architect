#!/usr/bin/env bash
# start.sh - starts ONE OrderTown application in the background (127.0.0.1 only, cleartext HTTP). The three apps may run together.
#
# Usage (from week-07):
#   bash scripts/start.sh --app modular|baseline|fulfilment [--fulfilment-mode in-process|remote] [--fulfilment-url URL]
#                         [--lab] [--heap 256m]
#
#   --app NAME             required: modular (port 20701), baseline (20702) or fulfilment (20703, the extracted service, jar
#                          apps/fulfilment-service/target/fulfilment-service.jar)
#   --fulfilment-mode M    modular ONLY: in-process (default) or remote (the module fulfilment calls the service through HttpFulfilmentPort);
#                          passed as --ordertown.fulfilment.mode=M. Any other app or value is refused (exit 1)
#   --fulfilment-url URL   modular ONLY and only together with --fulfilment-mode remote: passed as --ordertown.fulfilment.url=URL
#                          (default of the app: http://127.0.0.1:20703). The URL is on the command line, which is fine: it holds no secret.
#                          Only the characters of a plain URL are accepted here; WHETHER the URL is acceptable (loopback only) is decided
#                          by the application itself (StartupChecks), so a non-loopback URL makes the JVM exit and this script exit 1
#   --lab                  enable the /lab/** endpoints (--ordertown.lab.enabled=true for modular and baseline,
#                          --fulfilment.lab.enabled=true for the service); without it /lab/** answers 404
#   --heap 256m            -Xmx of the JVM (default OT_HEAP from the environment or .env, else 256m)
# There is no --port: the ports are fixed.
#
# What it does, in order: validates every option (before anything is built or stopped); REFUSES (exit 1) when a live pid file of this
# app exists (stop it first: bash scripts/stop.sh NAME) or when the port is already used by a process that is not ours; builds the
# app's jar when it is missing or stale (ensure_built); starts  java -jar apps/<dir>/target/<jar>  with the settings as spring arguments
# (--server.port, --server.address=127.0.0.1, the lab flag, the fulfilment mode); records .run/NAME.pid, NAME.log, NAME.lab and
# NAME.mode (mode: in-process or remote for modular, in-process for baseline, service for fulfilment); waits at most 60 seconds for
# GET /actuator/health and prints one line:
#   started app=<n> mode=<m> lab=<true|false> url=http://127.0.0.1:<port>
# On failure it prints the last 30 log lines, stops what it started and exits 1. Exit status: 0 started, 1 any failure or refusal.
#
# ENVIRONMENT HYGIENE: the JVM starts with a cleaned environment: only PATH, HOME, LANG and TMPDIR are inherited, so no ambient
# SPRING_*, SERVER_*, ORDERTOWN_*, FULFILMENT_*, OT_*, JAVA_TOOL_OPTIONS or JDK_JAVA_OPTIONS can change the behaviour. This is done by
# unsetting everything else inside a subshell right before exec (the effect of 'env -i'). No secret exists in this week.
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
HEAP="${OT_HEAP:-}"
HEAP_SRC="script default"
if [ -n "$HEAP" ]; then HEAP_SRC="$(env_src OT_HEAP)"; else HEAP="256m"; fi
OPT_APP=""
OPT_MODE=""
OPT_URL=""
OPT_LAB="false"

while [ $# -gt 0 ]; do
  case "$1" in
    --app) need_val "$@"; OPT_APP="$2"; shift 2 ;;
    --fulfilment-mode) need_val "$@"; OPT_MODE="$2"; shift 2 ;;
    --fulfilment-url) need_val "$@"; OPT_URL="$2"; shift 2 ;;
    --lab) OPT_LAB="true"; shift ;;
    --heap) need_val "$@"; HEAP="$2"; HEAP_SRC="flag --heap"; shift 2 ;;
    --port|--port=*) die "--port is not offered: the ports are fixed (20701, 20702, 20703)" ;;
    -h|--help) usage_of "$0"; exit 0 ;;
    *) usage_of "$0" >&2; die "unknown option: $1" ;;
  esac
done

# ---- 2. validation (before anything is built or stopped)
[ -n "$OPT_APP" ] || { usage_of "$0" >&2; die "--app is required (one of: $APPS)"; }
is_app "$OPT_APP" || die "unknown app '$OPT_APP': --app must be one of: $APPS"
APP="$OPT_APP"
PORT="$(port_of "$APP")"
JAR_NAME="$(jar_name_of "$APP")"

MODE="in-process"
if [ "$APP" = "fulfilment" ]; then MODE="service"; fi
if [ -n "$OPT_MODE" ]; then
  [ "$APP" = "modular" ] || die "--fulfilment-mode is only valid for --app modular (got --app $APP)"
  case "$OPT_MODE" in
    in-process|remote) MODE="$OPT_MODE" ;;
    *) die "unknown fulfilment mode '$OPT_MODE': --fulfilment-mode must be in-process or remote" ;;
  esac
fi
if [ -n "$OPT_URL" ]; then
  [ "$APP" = "modular" ] || die "--fulfilment-url is only valid for --app modular (got --app $APP)"
  [ "$MODE" = "remote" ] || die "--fulfilment-url needs --fulfilment-mode remote"
  printf '%s' "$OPT_URL" | grep -Eq '^[A-Za-z][A-Za-z0-9+.-]*://[A-Za-z0-9._:@/%-]{1,200}$' \
    || die "--fulfilment-url must look like a plain URL (scheme://host:port, letters, digits and . _ : @ / % - only)"
fi
printf '%s' "$HEAP" | grep -Eq '^[0-9]{1,5}[mMgG]$' || die "--heap must look like 256m or 2g"

require_java21
need_cmd curl

mkdir -p "$RUN_DIR"
chmod 700 "$RUN_DIR" 2>/dev/null || true
VLOG="$RUN_DIR/$APP.log"
VPID="$RUN_DIR/$APP.pid"

# ---- 3. refuse to start twice: a live pid file of this app, or a port used by something that is not ours (nothing is stopped here)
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
for _prefix in OT_ ORDERTOWN_ FULFILMENT_ SPRING_ SERVER_ MANAGEMENT_; do
  for _v in $(compgen -A export "$_prefix" || true); do
    case "$_v" in
      OT_HEAP) ;;   # consumed above as a tunable default, not "ignored"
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

# ---- 5. report: effective settings
log "effective app             = $APP"
log "effective fulfilment mode = $MODE"
if [ -n "$OPT_URL" ]; then log "effective fulfilment url  = $OPT_URL"; fi
log "effective lab endpoints   = $OPT_LAB"
log "effective heap            = $HEAP  (source: $HEAP_SRC)"
log "effective port            = $PORT (127.0.0.1 only, cleartext HTTP)"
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

# ---- 6. the JVM command (arrays are never empty: bash 3.2 fails on an empty array under set -u)
JAR_FILE="$(jar_rel "$APP")"
JVM_OPTS=("-Xmx$HEAP")
if [ -f "$PROJECT_DIR/.run/kafka.enabled" ]; then
  JVM_OPTS+=("-Dlab.kafka.enabled=true")
fi
APP_ARGS=("--server.port=$PORT" "--server.address=127.0.0.1")
case "$APP" in
  modular)
    APP_ARGS+=("--ordertown.lab.enabled=$OPT_LAB" "--ordertown.fulfilment.mode=$MODE")
    if [ -n "$OPT_URL" ]; then APP_ARGS+=("--ordertown.fulfilment.url=$OPT_URL"); fi
    ;;
  baseline)
    APP_ARGS+=("--ordertown.lab.enabled=$OPT_LAB")
    ;;
  fulfilment)
    APP_ARGS+=("--fulfilment.lab.enabled=$OPT_LAB")
    ;;
esac

: > "$VLOG"
rm -f "$VPID" "$RUN_DIR/$APP.mode" "$RUN_DIR/$APP.lab"
# If an ambient exported variable happens to have the name of one of this script's variables (APP, MODE, JAR_FILE ...), a plain
# assignment keeps it exported and the scrub in the subshell would unset it, so 'set -u' would then kill the subshell before java
# starts. 'export -n' drops the export attribute of OUR variables (their values stay) so that only foreign variables are scrubbed.
export -n APP PORT MODE JAR_NAME JAR_FILE JVM_OPTS APP_ARGS PROJECT_DIR LIB_DIR RUN_DIR VLOG VPID HEAP HEAP_SRC OPT_APP OPT_MODE OPT_URL OPT_LAB LIVE SCRUBBED
# The environment is assembled inside a subshell that then exec's java. $! is the pid of the subshell, which becomes the JVM a moment
# later (exec nohup java is the same process).
(
  cd "$PROJECT_DIR"
  _scrub_environment
  exec nohup java "${JVM_OPTS[@]}" -jar "$JAR_FILE" "${APP_ARGS[@]}" >> "$VLOG" 2>&1 < /dev/null
) &
PID_NEW="$!"
echo "$PID_NEW" > "$VPID"

printf '%s\n' "$MODE" > "$RUN_DIR/$APP.mode"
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
  abort_start "app $APP did not become ready within 60 seconds (or exited); mode=$MODE"
fi

log "pid $PID_NEW, log .run/$APP.log (stop with: bash scripts/stop.sh $APP)"
printf 'started app=%s mode=%s lab=%s url=http://127.0.0.1:%s\n' "$APP" "$MODE" "$OPT_LAB" "$PORT"
exit 0
