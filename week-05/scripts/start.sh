#!/usr/bin/env bash
# start.sh - starts the ONE PayPlay application in the background (127.0.0.1:20501, cleartext HTTP, no other process).
#
# Usage (from week-05):
#   bash scripts/start.sh [--engine refactored|legacy] [--routing BY_METHOD|FAILOVER|LOWEST_FEE] [--providers a,b,c] [--lab]
#                         [--timeout-ms N] [--min-age-ms N] [--heap 512m]
#
#   --engine X        refactored (default: the pattern-based gateway) or legacy (the coupled if/else baseline; lab only: needs --lab)
#   --routing X       BY_METHOD (default), FAILOVER or LOWEST_FEE: the routing strategy at start (changeable at runtime in lab mode)
#   --providers LIST  enabled providers, a comma list of names from: cardco upinet walletly zenpay (default cardco,upinet,walletly;
#                     adding zenpay is the "new provider" of scenario S05-01)
#   --lab             enable the /lab/* endpoints and the lab-only options (payplay.lab.enabled=true)
#   --timeout-ms N    provider timeout of the guard decorator, 1..10000 (default: the application default, 800)
#   --min-age-ms N    minimum age of a PENDING/UNKNOWN payment before reconciliation examines it, 0..3600000 (default: application default, 0)
#   --heap 512m       -Xmx of the JVM (default PAYPLAY_HEAP from the environment or .env, else 512m)
# There is no --port: the port is fixed (20501).
#
# What it does, in order: validates every option (before anything is built or stopped), builds when an artefact is missing or stale,
# stops a running application, REFUSES to start when port 20501 is in use by a process that is not ours, prints the effective
# configuration (never a secret), generates NEW secrets into .run/webhook-secret and .run/admin-token (48 hex characters each from
# /dev/urandom, mode 600, .run mode 700) at EVERY start, starts the JVM and waits at most 60 seconds for GET /actuator/health. On
# success it prints one line:
#   started engine=<e> routing=<r> providers=<list> lab=<true|false> url=http://127.0.0.1:20501
# and records .run/app.pid, port, lab, engine, routing, providers. On failure it prints the last 30 log lines, stops what it started
# and exits 1. Exit status: 0 started, 1 any failure.
#
# ENVIRONMENT HYGIENE: the JVM starts with a cleaned environment: only PATH, HOME, LANG and TMPDIR are inherited, plus the two secret
# variables, so no ambient SPRING_*, SERVER_*, PAYPLAY_*, JAVA_TOOL_OPTIONS or JDK_JAVA_OPTIONS can change the behaviour. This is done
# by unsetting everything else inside a subshell right before exec (the effect of 'env -i') instead of 'env -i NAME=value java',
# because a value after 'env' would sit on a command line. Only non-secret settings are program arguments (--payplay.engine=...).
# SECRETS: the webhook secret goes to the JVM ONLY as environment variable PAYPLAY_WEBHOOK_SECRET and the admin token ONLY as
# PAYPLAY_ADMIN_TOKEN; neither is on a command line or printed. The lab Cli reads the webhook secret from the file (--secret-file) and
# curl gets the admin token through 'curl -K -' on stdin. Same-user visibility through 'ps eww' and the files under .run/ (mode 600)
# is an accepted local-lab residual risk (known defect 14, check C-11).
set -euo pipefail
umask 077
. "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"

env_src() { # ENV_VAR_NAME -> ".env (NAME)" or "environment (NAME)" (the variable is known to be set)
  case " $ENV_FROM_FILE " in
    *" $1 "*) printf '.env (%s)' "$1" ;;
    *) printf 'environment (%s)' "$1" ;;
  esac
}

# validate_providers <list>: every name known, none empty, none twice. Dies with a clear message otherwise.
validate_providers() {
  local rest="$1," name seen=","
  while [ -n "$rest" ]; do
    name="${rest%%,*}"
    rest="${rest#*,}"
    case "$name" in
      cardco|upinet|walletly|zenpay) ;;
      '') die "--providers must be a comma list of names without empty entries (available: cardco, upinet, walletly, zenpay)" ;;
      *) die "--providers: unknown provider '$name' (available: cardco, upinet, walletly, zenpay)" ;;
    esac
    case "$seen" in
      *",$name,"*) die "--providers: '$name' is listed twice" ;;
    esac
    seen="$seen$name,"
  done
  return 0
}

# ---- 1. tunable defaults from the environment or .env (read BEFORE the scrub), then the flags
HEAP="${PAYPLAY_HEAP:-}"
HEAP_SRC="script default"
if [ -n "$HEAP" ]; then HEAP_SRC="$(env_src PAYPLAY_HEAP)"; else HEAP="512m"; fi
OPT_ENGINE="refactored"
OPT_ROUTING="BY_METHOD"
OPT_PROVIDERS="cardco,upinet,walletly"
OPT_LAB="false"
OPT_TIMEOUT=""
OPT_MINAGE=""

while [ $# -gt 0 ]; do
  case "$1" in
    --engine) need_val "$@"; OPT_ENGINE="$2"; shift 2 ;;
    --routing) need_val "$@"; OPT_ROUTING="$2"; shift 2 ;;
    --providers) need_val "$@"; OPT_PROVIDERS="$2"; shift 2 ;;
    --lab) OPT_LAB="true"; shift ;;
    --timeout-ms) need_val "$@"; OPT_TIMEOUT="$2"; shift 2 ;;
    --min-age-ms) need_val "$@"; OPT_MINAGE="$2"; shift 2 ;;
    --heap) need_val "$@"; HEAP="$2"; HEAP_SRC="flag --heap"; shift 2 ;;
    --port|--port=*) die "--port is not offered: the port is fixed (20501)" ;;
    -h|--help) usage_of "$0"; exit 0 ;;
    *) usage_of "$0" >&2; die "unknown option: $1" ;;
  esac
done

# ---- 2. validation (before anything is built or stopped)
case "$OPT_ENGINE" in
  refactored|legacy) ;;
  *) die "--engine must be refactored or legacy" ;;
esac
if [ "$OPT_ENGINE" = "legacy" ] && [ "$OPT_LAB" != "true" ]; then
  die "--engine legacy is the coupled lab baseline (defective on purpose): it is refused without --lab"
fi
case "$OPT_ROUTING" in
  BY_METHOD|FAILOVER|LOWEST_FEE) ;;
  *) die "--routing must be BY_METHOD, FAILOVER or LOWEST_FEE" ;;
esac
validate_providers "$OPT_PROVIDERS"
printf '%s' "$HEAP" | grep -Eq '^[0-9]{1,5}[mMgG]$' || die "--heap must look like 512m or 2g"
if [ -n "$OPT_TIMEOUT" ]; then range_check "--timeout-ms" "$OPT_TIMEOUT" 1 10000; fi
if [ -n "$OPT_MINAGE" ]; then range_check "--min-age-ms" "$OPT_MINAGE" 0 3600000; fi

require_java21
need_cmd curl
need_cmd od
need_cmd tr
ensure_built

# ---- 3. scrub the ambient environment of THIS script (exported variables only); the JVM gets a cleaned environment anyway
SCRUBBED=""
for _prefix in PAYPLAY_ SPRING_ SERVER_ MANAGEMENT_; do
  for _v in $(compgen -A export "$_prefix" || true); do
    case "$_v" in
      PAYPLAY_HEAP) ;;   # consumed above as a tunable default, not "ignored"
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

mkdir -p "$RUN_DIR/logs"
chmod 700 "$RUN_DIR" "$RUN_DIR/logs" 2>/dev/null || true

# ---- 4. stop a running application, then refuse to start when the port is used by something that is not ours
bash "$PROJECT_DIR/scripts/stop.sh" || true
if port_in_use "$APP_PORT"; then
  log "ERROR: port $APP_PORT is already in use by a process that is not ours (it has no matching .run/app.pid). Stop that process or free the port:"
  port_owner_hint "$APP_PORT"
  exit 1
fi

# ---- 5. report: effective settings (never a secret)
log "effective engine          = $OPT_ENGINE"
log "effective routing         = $OPT_ROUTING"
log "effective providers       = $OPT_PROVIDERS"
log "effective lab endpoints   = $OPT_LAB"
if [ -n "$OPT_TIMEOUT" ]; then
  log "effective provider timeout = $OPT_TIMEOUT ms (flag --timeout-ms)"
else
  log "effective provider timeout = application default (800 ms)"
fi
if [ -n "$OPT_MINAGE" ]; then
  log "effective reconcile min age = $OPT_MINAGE ms (flag --min-age-ms)"
else
  log "effective reconcile min age = application default (0 ms)"
fi
log "effective heap            = $HEAP  (source: $HEAP_SRC)"
log "effective port            = $APP_PORT (127.0.0.1 only, cleartext HTTP)"
log "secrets                   = new webhook secret and admin token in .run/ (mode 600, never printed)"
if [ -n "$SCRUBBED" ]; then
  log "ignored inherited variables (names only, removed from this script; the JVM gets a cleaned environment):$SCRUBBED"
else
  log "ignored inherited variables: none"
fi

# abort_start <message>: prints the message and the last 30 log lines, stops what this call started, exits 1.
abort_start() {
  log "$1"
  if [ -f "$APP_LOG" ]; then
    log "last 30 lines of .run/logs/app.log:"
    tail -n 30 "$APP_LOG" >&2 || true
  fi
  bash "$PROJECT_DIR/scripts/stop.sh" >/dev/null 2>&1 || true
  exit 1
}

# ---- 6. secrets of this start: NEW ones every time (48 hex characters each from /dev/urandom), files mode 600
WEBHOOK_SECRET="$(od -An -N24 -tx1 /dev/urandom | tr -d ' \n')"
ADMIN_TOKEN="$(od -An -N24 -tx1 /dev/urandom | tr -d ' \n')"
[ "${#WEBHOOK_SECRET}" -eq 48 ] || abort_start "could not generate the webhook secret"
[ "${#ADMIN_TOKEN}" -eq 48 ] || abort_start "could not generate the admin token"
printf '%s' "$WEBHOOK_SECRET" > "$WEBHOOK_SECRET_FILE"
chmod 600 "$WEBHOOK_SECRET_FILE"
printf '%s' "$ADMIN_TOKEN" > "$ADMIN_TOKEN_FILE"
chmod 600 "$ADMIN_TOKEN_FILE"

# ---- 7. the JVM command: only non-secret settings (arrays are never empty: bash 3.2 fails on an empty array under set -u)
JVM_OPTS=("-Xmx$HEAP")
if [ -f "$PROJECT_DIR/.run/kafka.enabled" ]; then
  JVM_OPTS+=("-Dlab.kafka.enabled=true")
fi
APP_ARGS=("--payplay.engine=$OPT_ENGINE" "--payplay.routing=$OPT_ROUTING" "--payplay.providers.enabled=$OPT_PROVIDERS" "--payplay.lab.enabled=$OPT_LAB")
if [ -n "$OPT_TIMEOUT" ]; then APP_ARGS+=("--payplay.provider.timeout-ms=$OPT_TIMEOUT"); fi
if [ -n "$OPT_MINAGE" ]; then APP_ARGS+=("--payplay.reconcile.min-age-ms=$OPT_MINAGE"); fi

: > "$APP_LOG"
rm -f "$APP_PID_FILE"
# If an ambient exported variable happens to have the name of one of this script's variables (WEBHOOK_SECRET, ADMIN_TOKEN, JAR_REL ...),
# a plain assignment keeps it exported and the scrub in the subshell would unset it, so 'set -u' would then kill the subshell before
# java starts. 'export -n' drops the export attribute of OUR variables (their values stay) so that only foreign variables are scrubbed.
export -n WEBHOOK_SECRET ADMIN_TOKEN JAR_REL JVM_OPTS APP_ARGS PROJECT_DIR APP_LOG
# The environment is assembled inside a subshell that then exec's java, so the secrets live only in that process's environment (never
# in an argument list). $! is the pid of the subshell, which becomes the JVM a moment later.
(
  cd "$PROJECT_DIR"
  _scrub_environment
  export PAYPLAY_WEBHOOK_SECRET="$WEBHOOK_SECRET"
  export PAYPLAY_ADMIN_TOKEN="$ADMIN_TOKEN"
  exec nohup java "${JVM_OPTS[@]}" -jar "$JAR_REL" "${APP_ARGS[@]}" >> "$APP_LOG" 2>&1 < /dev/null
) &
APP_PID_NEW="$!"
echo "$APP_PID_NEW" > "$APP_PID_FILE"
unset WEBHOOK_SECRET ADMIN_TOKEN

printf '%s\n' "$APP_PORT" > "$RUN_DIR/port"
printf '%s\n' "$OPT_LAB" > "$RUN_DIR/lab"
printf '%s\n' "$OPT_ENGINE" > "$RUN_DIR/engine"
printf '%s\n' "$OPT_ROUTING" > "$RUN_DIR/routing"
printf '%s\n' "$OPT_PROVIDERS" > "$RUN_DIR/providers"

# ---- 8. bounded wait (60 s): GET /actuator/health answers UP
ready_now() {
  local body
  body="$(curl -sS --max-time 2 "http://127.0.0.1:$APP_PORT/actuator/health" 2>/dev/null || true)"
  printf '%s' "$body" | grep -Eq '"status" *: *"UP"'
}

START_TS="$(date +%s)"
DEADLINE=$((START_TS + 60))
READY="false"
while [ "$(date +%s)" -lt "$DEADLINE" ]; do
  if ! app_pid >/dev/null 2>&1; then
    # the recorded pid is the subshell that becomes java; accept it for the first 5 seconds, then insist on the jar name
    if ! kill -0 "$APP_PID_NEW" 2>/dev/null || [ $(( $(date +%s) - START_TS )) -ge 5 ]; then break; fi
  fi
  if ready_now; then READY="true"; break; fi
  sleep 0.5
done

if [ "$READY" != "true" ]; then
  abort_start "the application did not become ready within 60 seconds (or exited); engine=$OPT_ENGINE"
fi

log "pid $APP_PID_NEW, log .run/logs/app.log, secret files .run/webhook-secret and .run/admin-token (mode 600, never printed; delete .run with: bash scripts/reset.sh --yes)"
printf 'started engine=%s routing=%s providers=%s lab=%s url=http://127.0.0.1:%s\n' "$OPT_ENGINE" "$OPT_ROUTING" "$OPT_PROVIDERS" "$OPT_LAB" "$APP_PORT"
exit 0
