#!/usr/bin/env bash
# start.sh - starts PhoneRush in the background (loopback only), after making sure the database container is up.
#
# Usage (from week-02):
#   bash scripts/start.sh [--heap 512m] [--vthreads [--carriers N]] [--lab [--unbounded] [--gap-ms N]]
#                         [--pool N] [--tomcat-threads N] [--ttl-seconds N] [--checkout-max-wait-ms N] [--no-worker]
#                         [--baseline] [--port N] [--jfr .run/FILE.jfr] [--trace-pinned]
#
#   --heap 512m        -Xms and -Xmx (default PHONERUSH_HEAP or 512m)
#   --vthreads         serve requests on Java 21 virtual threads (-Dspring.threads.virtual.enabled=true)
#   --carriers N       with --vthreads: -Djdk.virtualThreadScheduler.parallelism=N and ...maxPoolSize=N (1..64)
#   --lab              enable the /lab/* endpoints (PHONERUSH_LAB_ENABLED=true)
#   --unbounded        admission lanes unbounded (PHONERUSH_ADMISSION_MODE=unbounded); requires --lab
#   --gap-ms N         widen the unsafe read-modify-write window (PHONERUSH_LAB_UNSAFE_GAP_MS, 0..5000); requires --lab
#   --pool N           HikariCP maximum-pool-size AND minimum-idle (SPRING_DATASOURCE_HIKARI_..., 1..100)
#   --tomcat-threads N SERVER_TOMCAT_THREADS_MAX (1..1000)
#   --ttl-seconds N    reservation time to live (PHONERUSH_RESERVATION_TTL_SECONDS, 1..86400)
#   --checkout-max-wait-ms N   how long a checkout may wait for an admission permit (PHONERUSH_ADMISSION_CHECKOUT_MAX_WAIT_MS,
#                      100..60000; application default 500). Scenarios with a first burst of concurrent checkouts use 5000.
#   --no-worker        disable the background expiry worker (PHONERUSH_EXPIRY_WORKER_ENABLED=false); scenarios call /admin/expire
#   --baseline         start the SECOND, flawed instance: port 20203, schema "baseline", PHONERUSH_RESERVATION_MODE=unsafe,
#                      implies --lab, own pid/log/port files (.run/baseline.*). It can run next to the normal instance.
#   --port N           port of this instance (1024..65535; default PHONERUSH_PORT or 20201; baseline default 20203)
#   --jfr FILE         record with Java Flight Recorder (recording named "phonerush"); FILE must start with .run/ and end in .jfr
#   --trace-pinned     add -Djdk.tracePinnedThreads=short (prints a line when a virtual thread blocks while pinned)
#
# KNOWN LIMITATION: PHONERUSH_POOL_SIZE, PHONERUSH_TOMCAT_THREADS and PHONERUSH_TTL_SECONDS from the environment or from .env also
# apply to scenarios that do not pass the flag themselves. Every start therefore prints one line each (pool, tomcat threads, ttl,
# checkout wait) with the effective value and where it came from: flag, environment, .env or application default.
#
# The chosen port and mode are persisted to .run/port + .run/mode (baseline: .run/baseline.port + .run/baseline.mode), and every other
# script reads them, so a non-default --port is not forgotten (Week 01 defect). If PHONERUSH_PORT is exported it overrides .run/port.
#
# SECURITY: a random admin token is generated for every run of the first instance into .run/admin-token (mode 600), and REUSED by
# the second instance while the first is still running (both must accept the same token file). The token goes to the JVM ONLY
# through the environment variable PHONERUSH_ADMIN_TOKEN, the database password ONLY through PHONERUSH_DB_PASSWORD (read from
# .run/db-app-password); neither is on a command line and neither is printed. JFR event jdk.InitialEnvironmentVariable is switched
# off for --jfr recordings so the environment is not written to the file (UNVERIFIED option syntax, check C-17/C-20), but heap
# dumps and 'ps eww' can still show it: treat .run/ as sensitive and delete it with: bash scripts/reset.sh --yes
set -euo pipefail
umask 077
. "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"

HEAP="${PHONERUSH_HEAP:-512m}"
POOL="${PHONERUSH_POOL_SIZE:-}"
TOMCAT="${PHONERUSH_TOMCAT_THREADS:-}"
TTL="${PHONERUSH_TTL_SECONDS:-}"
CHECKOUT_WAIT="${PHONERUSH_ADMISSION_CHECKOUT_MAX_WAIT_MS:-}"
# where each tunable came from (printed at start): flag | environment | .env | (empty = application default)
POOL_SRC=""; TOMCAT_SRC=""; TTL_SRC=""; CHECKOUT_WAIT_SRC=""
env_src() { # ENV_VAR_NAME -> "environment" or ".env" (the variable is known to be set)
  case " $ENV_FROM_FILE " in
    *" $1 "*) printf '.env (%s)' "$1" ;;
    *) printf 'environment (%s)' "$1" ;;
  esac
}
if [ -n "$POOL" ]; then POOL_SRC="$(env_src PHONERUSH_POOL_SIZE)"; fi
if [ -n "$TOMCAT" ]; then TOMCAT_SRC="$(env_src PHONERUSH_TOMCAT_THREADS)"; fi
if [ -n "$TTL" ]; then TTL_SRC="$(env_src PHONERUSH_TTL_SECONDS)"; fi
if [ -n "$CHECKOUT_WAIT" ]; then CHECKOUT_WAIT_SRC="environment (PHONERUSH_ADMISSION_CHECKOUT_MAX_WAIT_MS)"; fi
VTHREADS="false"
CARRIERS=""
LAB="false"
UNBOUNDED="false"
GAP=""
NOWORKER="false"
BASELINE="false"
PORT=""
JFR=""
TRACE_PINNED="false"

usage() { sed -n '2,39p' "$0"; }
need_val() { # option, then the argument list from the caller: the value must exist and must not look like an option
  [ "$#" -ge 2 ] && [ "${2#--}" = "$2" ] || die "$1 needs a value"
}

while [ $# -gt 0 ]; do
  case "$1" in
    --heap) need_val "$@"; HEAP="$2"; shift 2 ;;
    --vthreads) VTHREADS="true"; shift ;;
    --carriers) need_val "$@"; CARRIERS="$2"; shift 2 ;;
    --lab) LAB="true"; shift ;;
    --unbounded) UNBOUNDED="true"; shift ;;
    --gap-ms) need_val "$@"; GAP="$2"; shift 2 ;;
    --pool) need_val "$@"; POOL="$2"; POOL_SRC="flag --pool"; shift 2 ;;
    --tomcat-threads) need_val "$@"; TOMCAT="$2"; TOMCAT_SRC="flag --tomcat-threads"; shift 2 ;;
    --ttl-seconds) need_val "$@"; TTL="$2"; TTL_SRC="flag --ttl-seconds"; shift 2 ;;
    --checkout-max-wait-ms) need_val "$@"; CHECKOUT_WAIT="$2"; CHECKOUT_WAIT_SRC="flag --checkout-max-wait-ms"; shift 2 ;;
    --no-worker) NOWORKER="true"; shift ;;
    --baseline) BASELINE="true"; shift ;;
    --port) need_val "$@"; PORT="$2"; shift 2 ;;
    --jfr) need_val "$@"; JFR="$2"; shift 2 ;;
    --trace-pinned) TRACE_PINNED="true"; shift ;;
    -h|--help) usage; exit 0 ;;
    *) usage >&2; die "unknown option: $1" ;;
  esac
done

range_check() { # name value min max
  is_int "$2" || die "$1 must be an integer"
  { [ "$2" -ge "$3" ] && [ "$2" -le "$4" ]; } || die "$1 must be between $3 and $4"
}

KIND="app"
if [ "$BASELINE" = "true" ]; then KIND="baseline"; LAB="true"; fi
if [ -z "$PORT" ]; then
  if [ "$KIND" = "baseline" ]; then PORT="20203"; else PORT="${PHONERUSH_PORT:-20201}"; fi
fi

printf '%s' "$HEAP" | grep -Eq '^[0-9]{1,5}[mMgG]$' || die "--heap must look like 512m or 2g"
is_port "$PORT" || die "--port must be a number between 1024 and 65535"
[ "$PORT" != "20202" ] || die "port 20202 is the database port"
if [ -n "$CARRIERS" ]; then
  range_check "--carriers" "$CARRIERS" 1 64
  [ "$VTHREADS" = "true" ] || die "--carriers only makes sense with --vthreads"
fi
if [ -n "$GAP" ]; then
  range_check "--gap-ms" "$GAP" 0 5000
  [ "$LAB" = "true" ] || die "--gap-ms is a lab-only amplifier: add --lab"
fi
if [ -n "$POOL" ]; then range_check "--pool" "$POOL" 1 100; fi
if [ -n "$TOMCAT" ]; then range_check "--tomcat-threads" "$TOMCAT" 1 1000; fi
if [ -n "$TTL" ]; then range_check "--ttl-seconds" "$TTL" 1 86400; fi
if [ -n "$CHECKOUT_WAIT" ]; then range_check "--checkout-max-wait-ms" "$CHECKOUT_WAIT" 100 60000; fi
if [ "$UNBOUNDED" = "true" ] && [ "$LAB" != "true" ]; then die "--unbounded is a lab-only flawed baseline: add --lab"; fi
if [ -n "$JFR" ]; then
  printf '%s' "$JFR" | grep -Eq '^\.run/[A-Za-z0-9._/-]+\.jfr$' || die "--jfr must be a path under .run/ ending in .jfr, using only letters, digits, . _ / -"
  case "$JFR" in *..*) die "--jfr must not contain '..'" ;; esac
fi

require_java21
need_cmd curl
mkdir -p "$RUN_DIR/logs"

if pid="$(app_pid "$KIND")"; then
  die "the $KIND instance is already running (pid $pid). Stop it first: bash scripts/stop.sh --only $KIND"
fi
rm -f "$(pid_file "$KIND")" "$(port_file "$KIND")" "$(mode_file "$KIND")"
if port_in_use "$PORT"; then
  die "port $PORT on 127.0.0.1 is already in use by something else. Pick another with --port N"
fi

bash "$PROJECT_DIR/scripts/db-up.sh" || die "the database could not be started (see above)"
ensure_jar

# Admin token: new one when nothing is running; reused when the other instance is still up (it was started with that token).
OTHER="baseline"
if [ "$KIND" = "baseline" ]; then OTHER="app"; fi
TOKEN=""
if app_pid "$OTHER" >/dev/null 2>&1 && [ -s "$RUN_DIR/admin-token" ]; then
  TOKEN="$(cat "$RUN_DIR/admin-token")"
else
  new_token() {
    if command -v openssl >/dev/null 2>&1; then
      openssl rand -hex 24
    else
      od -An -N24 -tx1 /dev/urandom | tr -d ' \n'
    fi
  }
  TOKEN="$(new_token)"
  [ -n "$TOKEN" ] || die "could not generate an admin token"
  printf '%s' "$TOKEN" > "$RUN_DIR/admin-token"
  chmod 600 "$RUN_DIR/admin-token"
fi
DBPW="$(cat "$RUN_DIR/db-app-password")"
[ -n "$DBPW" ] || die "empty .run/db-app-password: run 'bash scripts/reset.sh --yes' and start again"

JVM_OPTS=("-Xms$HEAP" "-Xmx$HEAP" "-XX:+UseG1GC")
if [ -f "$PROJECT_DIR/.run/kafka.enabled" ]; then
  JVM_OPTS+=("-Dlab.kafka.enabled=true")
fi
if [ "$VTHREADS" = "true" ]; then JVM_OPTS+=("-Dspring.threads.virtual.enabled=true"); fi
if [ -n "$CARRIERS" ]; then
  JVM_OPTS+=("-Djdk.virtualThreadScheduler.parallelism=$CARRIERS" "-Djdk.virtualThreadScheduler.maxPoolSize=$CARRIERS")
fi
if [ "$TRACE_PINNED" = "true" ]; then JVM_OPTS+=("-Djdk.tracePinnedThreads=short"); fi
if [ -n "$JFR" ]; then
  JVM_OPTS+=("-XX:StartFlightRecording=name=phonerush,filename=$JFR,settings=profile,dumponexit=true,jdk.InitialEnvironmentVariable#enabled=false")
fi
APP_ARGS=("--server.port=$PORT")

DB_URL="jdbc:postgresql://127.0.0.1:20202/phonerush?currentSchema=phonerush"
RESERVATION_MODE="atomic"
if [ "$KIND" = "baseline" ]; then
  DB_URL="jdbc:postgresql://127.0.0.1:20202/phonerush?currentSchema=baseline"
  RESERVATION_MODE="unsafe"
fi
ADMISSION="bounded"
if [ "$UNBOUNDED" = "true" ]; then ADMISSION="unbounded"; fi

LOG="$(log_file "$KIND")"
cd "$PROJECT_DIR"
# One line per tunable: effective value and where it came from (a default from .env or the environment can leak into a scenario).
effective_line() { # label value source application-property-key
  if [ -n "$2" ]; then
    log "effective $1 = $2  (source: $3)"
  else
    log "effective $1 = $(prop_default "$4")  (source: application default, application.properties)"
  fi
}
effective_line "hikari pool size      " "$POOL" "$POOL_SRC" "spring.datasource.hikari.maximum-pool-size"
effective_line "tomcat threads max    " "$TOMCAT" "$TOMCAT_SRC" "server.tomcat.threads.max"
effective_line "reservation ttl (s)   " "$TTL" "$TTL_SRC" "phonerush.reservation.ttl-seconds"
effective_line "checkout max wait (ms)" "$CHECKOUT_WAIT" "$CHECKOUT_WAIT_SRC" "phonerush.admission.checkout.max-wait-ms"
log "starting $KIND: heap=$HEAP vthreads=$VTHREADS carriers=${CARRIERS:-default} lab=$LAB admission=$ADMISSION reservation=$RESERVATION_MODE pool=${POOL:-default} tomcat-threads=${TOMCAT:-default} ttl=${TTL:-default} checkout-wait-ms=${CHECKOUT_WAIT:-default} worker=$([ "$NOWORKER" = "true" ] && echo off || echo on) port=$PORT"

# The environment is assembled inside a subshell that then exec's java, so values live only in that process's environment
# (never in the argument list of 'env' or of anything else). $! is the pid of the subshell, which becomes the JVM.
(
  export PHONERUSH_ADMIN_TOKEN="$TOKEN"
  export PHONERUSH_DB_PASSWORD="$DBPW"
  export PHONERUSH_DB_URL="$DB_URL"
  export PHONERUSH_RESERVATION_MODE="$RESERVATION_MODE"
  export PHONERUSH_ADMISSION_MODE="$ADMISSION"
  unset PHONERUSH_DB_ADMIN_PASSWORD PGPASSWORD PHONERUSH_PORT
  if [ "$LAB" = "true" ]; then export PHONERUSH_LAB_ENABLED="true"; fi
  if [ -n "$GAP" ]; then export PHONERUSH_LAB_UNSAFE_GAP_MS="$GAP"; fi
  if [ -n "$TTL" ]; then export PHONERUSH_RESERVATION_TTL_SECONDS="$TTL"; fi
  if [ "$NOWORKER" = "true" ]; then export PHONERUSH_EXPIRY_WORKER_ENABLED="false"; fi
  if [ -n "$POOL" ]; then
    export SPRING_DATASOURCE_HIKARI_MAXIMUM_POOL_SIZE="$POOL"
    export SPRING_DATASOURCE_HIKARI_MINIMUM_IDLE="$POOL"
  fi
  if [ -n "$TOMCAT" ]; then export SERVER_TOMCAT_THREADS_MAX="$TOMCAT"; fi
  if [ -n "$CHECKOUT_WAIT" ]; then export PHONERUSH_ADMISSION_CHECKOUT_MAX_WAIT_MS="$CHECKOUT_WAIT"; fi
  exec nohup java "${JVM_OPTS[@]}" -jar target/phonerush.jar "${APP_ARGS[@]}" >> "$LOG" 2>&1 < /dev/null
) &
echo "$!" > "$(pid_file "$KIND")"
unset TOKEN DBPW

printf '%s\n' "$PORT" > "$(port_file "$KIND")"
printf 'kind=%s port=%s heap=%s vthreads=%s carriers=%s lab=%s admission=%s reservation=%s pool=%s tomcat_threads=%s gap_ms=%s ttl_seconds=%s checkout_wait_ms=%s worker=%s jfr=%s\n' \
  "$KIND" "$PORT" "$HEAP" "$VTHREADS" "${CARRIERS:-none}" "$LAB" "$ADMISSION" "$RESERVATION_MODE" "${POOL:-default}" "${TOMCAT:-default}" \
  "${GAP:-0}" "${TTL:-default}" "${CHECKOUT_WAIT:-default}" "$([ "$NOWORKER" = "true" ] && echo off || echo on)" "${JFR:-none}" > "$(mode_file "$KIND")"

if [ "$KIND" = "app" ]; then
  if [ -n "${PHONERUSH_PORT:-}" ] && [ "$PHONERUSH_PORT" != "$PORT" ]; then
    log "WARNING: PHONERUSH_PORT=$PHONERUSH_PORT is exported and differs from --port $PORT; other scripts prefer PHONERUSH_PORT. Unset it or set it to $PORT."
  fi
  PHONERUSH_PORT="$PORT"
fi

if wait_ready 90 "$KIND"; then
  log "ready: http://127.0.0.1:$PORT  ($KIND, pid $(sed -n '1p' "$(pid_file "$KIND")"), log ${LOG#"$PROJECT_DIR"/})"
  log "admin token file: .run/admin-token (mode 600; never printed; delete the .run folder when finished)"
  exit 0
fi
log "the $KIND instance did not become ready within 90 seconds (or exited); last log lines:"
tail -n 25 "$LOG" >&2 || true
bash "$PROJECT_DIR/scripts/stop.sh" --only "$KIND" >/dev/null 2>&1 || true
exit 1
