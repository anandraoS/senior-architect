#!/usr/bin/env bash
# start.sh - starts the courier simulator and ONE ParcelPath tracking runtime in the background (loopback only).
#
# Usage (from week-04):
#   bash scripts/start.sh [--runtime mvc-platform|mvc-virtual|reactive] [--tomcat-threads N] [--lab] [--tls]
#                         [--unbounded-courier] [--courier-delay-ms N] [--no-courier] [--grpc-off] [--heap 512m]
#
#   --runtime X          mvc-platform (default: tracking-mvc, platform threads, REST 20401, gRPC 20402), mvc-virtual (tracking-mvc with
#                        spring.threads.virtual.enabled=true) or reactive (tracking-reactive, WebFlux REST 20404, no gRPC, no TLS)
#   --tomcat-threads N   Tomcat worker threads, 1..500 (default PARCELPATH_TOMCAT_THREADS or 200). Ignored by the reactive runtime.
#   --lab                enable the /lab/* endpoints and the lab-only options (parcelpath.lab.enabled=true)
#   --tls                add the TLS connector on 20403 (mvc runtimes only; needs: bash scripts/tls-setup.sh)
#   --unbounded-courier  flawed baseline: the ETA call waits without any timeout or deadline (needs --lab)
#   --courier-delay-ms N default delay of the courier simulator, 0..10000 (default 0)
#   --no-courier         do not start the courier simulator (a healthy one that already runs is left alone)
#   --grpc-off           do not start the gRPC server on 20402 (mvc runtimes only)
#   --heap 512m          -Xmx of the JVM (default PARCELPATH_HEAP or 512m)
# There is no --port: the ports are fixed (20401 REST, 20402 gRPC, 20403 TLS, 20404 WebFlux, 20405 courier simulator).
#
# What it does, in order: validates, builds when an artefact is missing or stale, stops a running tracking runtime (the courier simulator
# is kept and reused when it is healthy), refuses to start when a needed port is in use by a process that is not ours, starts the courier
# simulator, generates a NEW courier token into .run/courier-token (mode 600, 48 hex characters) at EVERY start, starts the runtime
# and waits at most 60 seconds for REST (GET /actuator/health), gRPC (TCP connect), TLS (GET with the local certificate) and the
# courier (GET /courier/health). On success it prints one line:
#   started runtime=<mode> rest=<url> grpc=<host:port|off> tls=<url|off> courier=<url|off> lab=<true|false>
# and records .run/tracking.pid, mode, port (20401 or 20404), lab, tls-enabled, grpc, courier.pid. On failure it prints the last 30 log lines,
# stops what it started and exits 1. Exit status: 0 started, 1 any failure.
#
# ENVIRONMENT HYGIENE: the JVM starts with a cleaned environment: only PATH, HOME, LANG and TMPDIR are inherited, so no ambient SPRING_*,
# SERVER_*, PARCELPATH_*, PB_*, JAVA_TOOL_OPTIONS or JDK_JAVA_OPTIONS can change the behaviour. This is done by unsetting everything else
# inside a subshell right before exec (the effect of 'env -i') instead of 'env -i NAME=value java', because a value after 'env' would sit
# on a command line. Only non-secret flags are program arguments or system properties.
# SECRETS: the courier token goes to the JVM ONLY as environment variable PB_COURIER_TOKEN and the TLS keystore password ONLY as
# PB_TLS_KEYSTORE_PASSWORD (read from .run/tls/keystore.pass); neither is on a command line or printed. Same-user visibility through
# 'ps eww' and the files under .run/ (mode 600) is an accepted local-lab residual risk (known defect 11, check C-17).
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
HEAP="${PARCELPATH_HEAP:-}"
THREADS="${PARCELPATH_TOMCAT_THREADS:-}"
HEAP_SRC="script default"
THREADS_SRC="application default (200)"
if [ -n "$HEAP" ]; then HEAP_SRC="$(env_src PARCELPATH_HEAP)"; else HEAP="512m"; fi
if [ -n "$THREADS" ]; then THREADS_SRC="$(env_src PARCELPATH_TOMCAT_THREADS)"; fi
RUNTIME="mvc-platform"
LAB="false"
TLS="false"
UNBOUNDED="false"
DELAY="0"
NO_COURIER="false"
GRPC_OFF="false"

while [ $# -gt 0 ]; do
  case "$1" in
    --runtime) need_val "$@"; RUNTIME="$2"; shift 2 ;;
    --tomcat-threads) need_val "$@"; THREADS="$2"; THREADS_SRC="flag --tomcat-threads"; shift 2 ;;
    --lab) LAB="true"; shift ;;
    --tls) TLS="true"; shift ;;
    --unbounded-courier) UNBOUNDED="true"; shift ;;
    --courier-delay-ms) need_val "$@"; DELAY="$2"; shift 2 ;;
    --no-courier) NO_COURIER="true"; shift ;;
    --grpc-off) GRPC_OFF="true"; shift ;;
    --heap) need_val "$@"; HEAP="$2"; HEAP_SRC="flag --heap"; shift 2 ;;
    --port|--port=*) die "--port is not offered: the ports are fixed (20401 REST, 20402 gRPC, 20403 TLS, 20404 WebFlux, 20405 courier simulator)" ;;
    -h|--help) usage_of "$0"; exit 0 ;;
    *) usage_of "$0" >&2; die "unknown option: $1" ;;
  esac
done

# ---- 2. validation (before anything is built or stopped)
case "$RUNTIME" in
  mvc-platform|mvc-virtual|reactive) ;;
  *) die "--runtime must be mvc-platform, mvc-virtual or reactive" ;;
esac
printf '%s' "$HEAP" | grep -Eq '^[0-9]{1,5}[mMgG]$' || die "--heap must look like 512m or 2g"
if [ -n "$THREADS" ]; then range_check "--tomcat-threads" "$THREADS" 1 500; fi
range_check "--courier-delay-ms" "$DELAY" 0 10000
if [ "$UNBOUNDED" = "true" ] && [ "$LAB" != "true" ]; then
  die "--unbounded-courier is the flawed lab baseline (no timeout, no deadline): it is refused without --lab"
fi
if [ "$RUNTIME" = "reactive" ] && [ "$TLS" = "true" ]; then
  die "--tls is supported by the mvc runtimes only (the WebFlux variant has no TLS connector, known defect 4); use --runtime mvc-platform or mvc-virtual"
fi
if [ "$RUNTIME" = "reactive" ] && [ "$GRPC_OFF" = "true" ]; then
  die "--grpc-off is only meaningful for the mvc runtimes (the WebFlux variant has no gRPC server)"
fi
if [ "$TLS" = "true" ]; then
  if [ ! -f "$RUN_DIR/tls/keystore.p12" ] || [ ! -s "$RUN_DIR/tls/keystore.pass" ] || [ ! -f "$RUN_DIR/tls/parcelpath-localhost.pem" ]; then
    log "TLS needs a local keystore, its password file and the certificate in .run/tls/ (none exists yet). Create them with:"
    log "  bash scripts/tls-setup.sh"
    exit 1
  fi
fi
if [ "$RUNTIME" = "reactive" ] && [ -n "$THREADS" ]; then
  log "note: --tomcat-threads / PARCELPATH_TOMCAT_THREADS has no effect on the reactive runtime (Netty event loops); it is not passed"
fi
if [ "$NO_COURIER" = "true" ] && [ "$DELAY" != "0" ]; then
  log "note: --courier-delay-ms is ignored with --no-courier"
fi

require_java21
need_cmd curl
ensure_built

# ---- 3. scrub the ambient environment of THIS script (exported variables only); the JVM gets a cleaned environment anyway
SCRUBBED=""
for _prefix in PARCELPATH_ SPRING_ SERVER_ MANAGEMENT_ PB_; do
  for _v in $(compgen -A export "$_prefix" || true); do
    case "$_v" in
      PARCELPATH_HEAP|PARCELPATH_TOMCAT_THREADS) ;;   # consumed above as tunable defaults, not "ignored"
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

# ---- 4. derived settings
case "$RUNTIME" in
  reactive) REST_P="$REACTIVE_PORT"; JAR_REL="$REACTIVE_JAR_REL"; GRPC="off" ;;
  *) REST_P="$REST_PORT"; JAR_REL="$MVC_JAR_REL"; GRPC="on"; if [ "$GRPC_OFF" = "true" ]; then GRPC="off"; fi ;;
esac
REST_URL="http://127.0.0.1:$REST_P"
COURIER_BASE="http://127.0.0.1:$COURIER_PORT"
TLS_CERT="$RUN_DIR/tls/parcelpath-localhost.pem"

mkdir -p "$RUN_DIR/logs"
chmod 700 "$RUN_DIR" "$RUN_DIR/logs" 2>/dev/null || true

# ---- 5. stop a running tracking runtime (the healthy courier simulator is kept and reused), check the ports
bash "$PROJECT_DIR/scripts/stop.sh" --keep-courier || true
check_port_free() { # port label
  if port_in_use "$1"; then
    log "ERROR: port $1 ($2) is already in use by a process that is not ours (it has no matching .run pid file). Stop that process or free the port:"
    port_owner_hint "$1"
    exit 1
  fi
}
check_port_free "$REST_P" "REST of the $RUNTIME runtime"
if [ "$GRPC" = "on" ]; then check_port_free "$GRPC_PORT" "gRPC"; fi
if [ "$TLS" = "true" ]; then check_port_free "$TLS_PORT" "TLS"; fi

# ---- 6. report: effective settings and their source
log "effective runtime         = $RUNTIME"
log "effective lab endpoints   = $LAB"
log "effective heap            = $HEAP  (source: $HEAP_SRC)"
if [ "$RUNTIME" = "reactive" ]; then
  log "effective tomcat threads  = n/a (reactive)"
elif [ -n "$THREADS" ]; then
  log "effective tomcat threads  = $THREADS  (source: $THREADS_SRC)"
else
  log "effective tomcat threads  = $THREADS_SRC"
fi
log "effective grpc / tls      = $GRPC / $(if [ "$TLS" = "true" ]; then echo on; else echo off; fi)"
log "effective unbounded ETA   = $UNBOUNDED"
if [ "$NO_COURIER" = "true" ]; then
  log "effective courier         = not started by this call (--no-courier)"
else
  log "effective courier delay   = $DELAY ms"
fi
if [ -n "$SCRUBBED" ]; then
  log "ignored inherited variables (names only, removed from this script; the JVM gets a cleaned environment):$SCRUBBED"
else
  log "ignored inherited variables: none"
fi

# ---- 7. courier simulator
COURIER_STARTED_NOW="false"
if [ "$NO_COURIER" = "false" ]; then
  if ! start_courier "$DELAY"; then
    die "the courier simulator could not be started (see above)"
  fi
  if [ "$COURIER_REUSED" = "false" ]; then COURIER_STARTED_NOW="true"; fi
fi

# abort_start <message>: prints the message and the last 30 log lines, stops what this call started, exits 1.
abort_start() {
  log "$1"
  if [ -f "$TRACKING_LOG" ]; then
    log "last 30 lines of .run/logs/tracking.log:"
    tail -n 30 "$TRACKING_LOG" >&2 || true
  fi
  if [ "$COURIER_STARTED_NOW" = "true" ]; then
    bash "$PROJECT_DIR/scripts/stop.sh" >/dev/null 2>&1 || true
  else
    bash "$PROJECT_DIR/scripts/stop.sh" --keep-courier >/dev/null 2>&1 || true
  fi
  exit 1
}

# ---- 8. secrets of this start: a NEW courier token every time (48 hex characters from /dev/urandom), the keystore password from .run/tls/
TOKEN="$(od -An -N24 -tx1 /dev/urandom | tr -d ' \n')"
[ "${#TOKEN}" -eq 48 ] || abort_start "could not generate the courier token"
printf '%s' "$TOKEN" > "$COURIER_TOKEN_FILE"
chmod 600 "$COURIER_TOKEN_FILE"
TLSPW=""
if [ "$TLS" = "true" ]; then
  TLSPW="$(cat "$RUN_DIR/tls/keystore.pass")"
  [ -n "$TLSPW" ] || abort_start "empty .run/tls/keystore.pass: run 'bash scripts/tls-setup.sh --force'"
fi

# ---- 9. the JVM command: only non-secret flags (arrays are never empty: bash 3.2 fails on an empty array under set -u)
JVM_OPTS=("-Xmx$HEAP")
if [ -f "$PROJECT_DIR/.run/kafka.enabled" ]; then
  JVM_OPTS+=("-Dlab.kafka.enabled=true")
fi
APP_ARGS=("--parcelpath.lab.enabled=$LAB" "--parcelpath.courier.base-url=$COURIER_BASE")
if [ "$RUNTIME" != "reactive" ]; then
  if [ "$RUNTIME" = "mvc-virtual" ]; then
    APP_ARGS+=("--spring.threads.virtual.enabled=true")
  else
    APP_ARGS+=("--spring.threads.virtual.enabled=false")
  fi
  if [ -n "$THREADS" ]; then APP_ARGS+=("--server.tomcat.threads.max=$THREADS"); fi
  if [ "$GRPC" = "off" ]; then APP_ARGS+=("--parcelpath.grpc.enabled=false"); fi
  if [ "$TLS" = "true" ]; then
    APP_ARGS+=("--parcelpath.tls.enabled=true" "--parcelpath.tls.keystore-path=$RUN_DIR/tls/keystore.p12")
  fi
fi
if [ "$UNBOUNDED" = "true" ]; then APP_ARGS+=("--parcelpath.lab.unbounded-courier=true"); fi

: > "$TRACKING_LOG"
rm -f "$TRACKING_PID_FILE"
# If an ambient exported variable happens to have the name of one of this script's variables (TOKEN, TLSPW, JAR_REL ...), a plain
# assignment keeps it exported and the scrub in the subshell would unset it, so 'set -u' would then kill the subshell before java starts.
# 'export -n' drops the export attribute of OUR variables (their values stay) so that only foreign variables are scrubbed.
export -n TOKEN TLSPW JAR_REL JVM_OPTS APP_ARGS PROJECT_DIR TRACKING_LOG
# The environment is assembled inside a subshell that then exec's java, so the secrets live only in that process's environment (never in
# an argument list). $! is the pid of the subshell, which becomes the JVM a moment later.
(
  cd "$PROJECT_DIR"
  _scrub_environment
  export PB_COURIER_TOKEN="$TOKEN"
  if [ -n "$TLSPW" ]; then export PB_TLS_KEYSTORE_PASSWORD="$TLSPW"; fi
  exec nohup java "${JVM_OPTS[@]}" -jar "$JAR_REL" "${APP_ARGS[@]}" >> "$TRACKING_LOG" 2>&1 < /dev/null
) &
TPID="$!"
echo "$TPID" > "$TRACKING_PID_FILE"
unset TOKEN TLSPW

printf '%s\n' "$RUNTIME" > "$RUN_DIR/mode"
printf '%s\n' "$REST_P" > "$RUN_DIR/port"
printf '%s\n' "$LAB" > "$RUN_DIR/lab"
printf '%s\n' "$TLS" > "$RUN_DIR/tls-enabled"   # not ".run/tls": that name is the keystore directory
if [ "$GRPC" = "on" ]; then printf 'true\n' > "$RUN_DIR/grpc"; else printf 'false\n' > "$RUN_DIR/grpc"; fi

# ---- 10. bounded wait (60 s): REST UP, gRPC port open, TLS answering with the local certificate, courier UP
ready_all() {
  local body
  body="$(curl -sS --max-time 2 "$REST_URL/actuator/health" 2>/dev/null || true)"
  printf '%s' "$body" | grep -Eq '"status" *: *"UP"' || return 1
  if [ "$GRPC" = "on" ]; then port_in_use "$GRPC_PORT" || return 1; fi
  if [ "$TLS" = "true" ]; then
    body="$(curl -sS --max-time 2 --cacert "$TLS_CERT" "https://localhost:$TLS_PORT/actuator/health" 2>/dev/null || true)"
    printf '%s' "$body" | grep -Eq '"status" *: *"UP"' || return 1
  fi
  if [ "$NO_COURIER" = "false" ]; then courier_healthy || return 1; fi
  return 0
}

START_TS="$(date +%s)"
DEADLINE=$((START_TS + 60))
READY="false"
while [ "$(date +%s)" -lt "$DEADLINE" ]; do
  if ! tracking_pid >/dev/null 2>&1; then
    # the recorded pid is the subshell that becomes java; accept it for the first 5 seconds, then insist on the jar name
    if ! kill -0 "$TPID" 2>/dev/null || [ $(( $(date +%s) - START_TS )) -ge 5 ]; then break; fi
  fi
  if ready_all; then READY="true"; break; fi
  sleep 0.5
done

if [ "$READY" != "true" ]; then
  abort_start "the runtime did not become ready within 60 seconds (or exited); runtime=$RUNTIME"
fi

if [ "$GRPC" = "on" ]; then GRPC_OUT="127.0.0.1:$GRPC_PORT"; else GRPC_OUT="off"; fi
if [ "$TLS" = "true" ]; then TLS_OUT="https://localhost:$TLS_PORT"; else TLS_OUT="off"; fi
if courier_healthy; then COURIER_OUT="$COURIER_BASE"; else COURIER_OUT="off"; fi
log "pid $TPID, log .run/logs/tracking.log, courier token file .run/courier-token (mode 600, never printed; delete .run with: bash scripts/reset.sh --yes)"
printf 'started runtime=%s rest=%s grpc=%s tls=%s courier=%s lab=%s\n' "$RUNTIME" "$REST_URL" "$GRPC_OUT" "$TLS_OUT" "$COURIER_OUT" "$LAB"
exit 0
