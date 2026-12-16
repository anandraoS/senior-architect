#!/usr/bin/env bash
# start.sh - starts PocketBank in the background (loopback only), after making sure the database container is up.
#
# Usage (from week-03):
#   bash scripts/start.sh [--persistence jdbc|jpa|mongo] [--lab] [--pool N] [--heap 512m] [--port N]
#                         [--strategy NAME] [--isolation NAME] [--lock-order ID|REQUEST] [--max-attempts N] [--jfr .run/FILE.jfr]
#
#   --persistence X    adapter of the TRANSFER write path (and of the reads for mongo): jdbc (default), jpa, or mongo. mongo starts the
#                      MongoDB replica-set container too (db-up.sh --mongo) and is UNVERIFIED (checks C-13, C-14).
#   --lab              enable the /lab/* endpoints and the lab-only options (POCKETBANK_LAB_ENABLED=true)
#   --pool N           HikariCP maximum-pool-size AND minimum-idle (1..50; the isolation probe needs 3 or more)
#   --heap 512m        -Xms and -Xmx (default POCKETBANK_HEAP or 512m)
#   --port N           port of the instance (1024..65535; default POCKETBANK_PORT or 20301)
#   --strategy NAME    DEFAULT strategy: CONDITIONAL_UPDATE | PESSIMISTIC | OPTIMISTIC | UNSAFE_READ_MODIFY_WRITE (the last needs --lab
#                      and --persistence jdbc; PESSIMISTIC is not supported by mongo)
#   --isolation NAME   DEFAULT isolation: READ_COMMITTED | REPEATABLE_READ | SERIALIZABLE (ignored by mongo)
#   --lock-order X     DEFAULT lock order: ID | REQUEST (REQUEST needs --lab: opposite-direction transfers can deadlock)
#   --max-attempts N   retry attempts of the transfer service (1..50)
#   --jfr FILE         record with Java Flight Recorder (recording named "pocketbank"); FILE must start with .run/ and end in .jfr
#
# ENVIRONMENT HYGIENE (Week 02 defect 51): the JVM must not inherit stray configuration. Right after the tunable defaults
# POCKETBANK_PORT, POCKETBANK_HEAP and POCKETBANK_POOL_SIZE (exported or from .env) have been read, this script UNSETS every exported
# POCKETBANK_*, SPRING_*, SERVER_*, MANAGEMENT_* and PB_* variable (the same scrub as test.sh), and only then applies the flags. Every
# start prints one line per flag-controlled setting with the effective value and its source (flag, environment, .env, script default
# or application default) and the NAMES (never the values) of the inherited variables that were ignored.
#
# The chosen port and mode are persisted to .run/port + .run/mode, and every other script reads them (they win over POCKETBANK_PORT),
# so a non-default --port is not forgotten (Week 01 defect).
#
# SECURITY: a random admin token is generated for every start into .run/admin-token (mode 600). The token goes to the JVM ONLY through
# the environment variable PB_ADMIN_TOKEN, the database password ONLY through PB_DB_PASSWORD (read from .run/db-app-password) and, for
# --persistence mongo, the Mongo root password ONLY through PB_MONGO_ROOT_PASSWORD; none is on a command line and none is printed. The
# flags travel as POCKETBANK_* / SPRING_* variables (non-secret). JFR event jdk.InitialEnvironmentVariable is switched off for --jfr
# recordings so the environment is not written to the file (UNVERIFIED option syntax, check C-17/C-20), but heap dumps and 'ps eww' can
# still show it: treat .run/ as sensitive and delete it with: bash scripts/reset.sh --yes
set -euo pipefail
umask 077
. "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"

usage() { awk 'NR > 1 && /^set -euo pipefail/ { exit } NR > 1 { print }' "$0"; }
need_val() { # option, then the argument list from the caller: the value must exist and must not look like an option
  [ "$#" -ge 2 ] && [ "${2#--}" = "$2" ] || die "$1 needs a value"
}
env_src() { # ENV_VAR_NAME -> ".env (NAME)" or "environment (NAME)" (the variable is known to be set)
  case " $ENV_FROM_FILE " in
    *" $1 "*) printf '.env (%s)' "$1" ;;
    *) printf 'environment (%s)' "$1" ;;
  esac
}
range_check() { # name value min max
  is_int "$2" || die "$1 must be an integer"
  { [ "$2" -ge "$3" ] && [ "$2" -le "$4" ]; } || die "$1 must be between $3 and $4"
}

# ---- 1. tunable defaults from the environment or .env (read BEFORE the scrub), then the flags
HEAP="${POCKETBANK_HEAP:-}"
POOL="${POCKETBANK_POOL_SIZE:-}"
PORT="${POCKETBANK_PORT:-}"
HEAP_SRC="script default"; POOL_SRC=""; PORT_SRC="script default"
if [ -n "$HEAP" ]; then HEAP_SRC="$(env_src POCKETBANK_HEAP)"; else HEAP="512m"; fi
if [ -n "$POOL" ]; then POOL_SRC="$(env_src POCKETBANK_POOL_SIZE)"; fi
if [ -n "$PORT" ]; then PORT_SRC="$(env_src POCKETBANK_PORT)"; else PORT="$APP_PORT_DEFAULT"; fi
PERSISTENCE=""; LAB=""; STRATEGY=""; ISOLATION=""; LOCK_ORDER=""; MAX_ATTEMPTS=""; JFR=""

while [ $# -gt 0 ]; do
  case "$1" in
    --persistence) need_val "$@"; PERSISTENCE="$2"; shift 2 ;;
    --lab) LAB="true"; shift ;;
    --pool) need_val "$@"; POOL="$2"; POOL_SRC="flag --pool"; shift 2 ;;
    --heap) need_val "$@"; HEAP="$2"; HEAP_SRC="flag --heap"; shift 2 ;;
    --port) need_val "$@"; PORT="$2"; PORT_SRC="flag --port"; shift 2 ;;
    --strategy) need_val "$@"; STRATEGY="$2"; shift 2 ;;
    --isolation) need_val "$@"; ISOLATION="$2"; shift 2 ;;
    --lock-order) need_val "$@"; LOCK_ORDER="$2"; shift 2 ;;
    --max-attempts) need_val "$@"; MAX_ATTEMPTS="$2"; shift 2 ;;
    --jfr) need_val "$@"; JFR="$2"; shift 2 ;;
    -h|--help) usage; exit 0 ;;
    *) usage >&2; die "unknown option: $1" ;;
  esac
done

# ---- 2. scrub the ambient environment (exported variables only), keeping the names for the report
SCRUBBED=""
for _prefix in POCKETBANK_ SPRING_ SERVER_ MANAGEMENT_ PB_; do
  for _v in $(compgen -A export "$_prefix" || true); do
    case "$_v" in
      POCKETBANK_PORT|POCKETBANK_HEAP|POCKETBANK_POOL_SIZE) ;;   # consumed above as tunable defaults, not "ignored"
      *) SCRUBBED="$SCRUBBED $_v" ;;
    esac
    unset "$_v"
  done
done

# ---- 3. validation
printf '%s' "$HEAP" | grep -Eq '^[0-9]{1,5}[mMgG]$' || die "--heap must look like 512m or 2g"
is_port "$PORT" || die "--port must be a number between 1024 and 65535"
case "$PORT" in 20202|20303) die "port $PORT is a database port (PostgreSQL 20202, MongoDB 20303)" ;; esac
if [ -n "$POOL" ]; then
  # 50 and not 100: PostgreSQL max_connections=100 minus the reserved superuser slots, the tests and the psql helper sessions (Week 02 item 39)
  range_check "--pool" "$POOL" 1 50
fi
if [ -n "$MAX_ATTEMPTS" ]; then range_check "--max-attempts" "$MAX_ATTEMPTS" 1 50; fi
case "$PERSISTENCE" in ''|jdbc|jpa|mongo) ;; *) die "--persistence must be jdbc, jpa or mongo" ;; esac
case "$STRATEGY" in
  ''|CONDITIONAL_UPDATE|PESSIMISTIC|OPTIMISTIC|UNSAFE_READ_MODIFY_WRITE) ;;
  *) die "--strategy must be CONDITIONAL_UPDATE, PESSIMISTIC, OPTIMISTIC or UNSAFE_READ_MODIFY_WRITE" ;;
esac
case "$ISOLATION" in
  ''|READ_COMMITTED|REPEATABLE_READ|SERIALIZABLE) ;;
  *) die "--isolation must be READ_COMMITTED, REPEATABLE_READ or SERIALIZABLE" ;;
esac
case "$LOCK_ORDER" in ''|ID|REQUEST) ;; *) die "--lock-order must be ID or REQUEST" ;; esac
if [ "$STRATEGY" = "UNSAFE_READ_MODIFY_WRITE" ] && [ "$LAB" != "true" ]; then
  die "--strategy UNSAFE_READ_MODIFY_WRITE is the flawed lab baseline (it loses updates): it is refused without --lab"
fi
if [ "$LOCK_ORDER" = "REQUEST" ] && [ "$LAB" != "true" ]; then
  die "--lock-order REQUEST lets opposite-direction transfers deadlock: it is refused without --lab"
fi
EFF_PERSISTENCE="${PERSISTENCE:-$(prop_default pocketbank.persistence)}"
case "$EFF_PERSISTENCE" in jdbc|jpa|mongo) ;; *) EFF_PERSISTENCE="jdbc" ;; esac
if [ "$STRATEGY" = "UNSAFE_READ_MODIFY_WRITE" ] && [ "$EFF_PERSISTENCE" != "jdbc" ]; then
  die "UNSAFE_READ_MODIFY_WRITE is supported by --persistence jdbc only (jpa and mongo answer 400 unsupported_option)"
fi
if [ "$STRATEGY" = "PESSIMISTIC" ] && [ "$EFF_PERSISTENCE" = "mongo" ]; then
  die "PESSIMISTIC is not supported by --persistence mongo (400 unsupported_option)"
fi
if [ -n "$JFR" ]; then
  printf '%s' "$JFR" | grep -Eq '^\.run/[A-Za-z0-9._/-]+\.jfr$' || die "--jfr must be a path under .run/ ending in .jfr, using only letters, digits, . _ / -"
  case "$JFR" in *..*) die "--jfr must not contain '..'" ;; esac
fi

require_java21
need_cmd curl
mkdir -p "$RUN_DIR/logs"

if pid="$(app_pid)"; then
  die "the application is already running (pid $pid). Stop it first: bash scripts/stop.sh"
fi
rm -f "$(pid_file)" "$(port_file)" "$(mode_file)"
if port_in_use "$PORT"; then
  die "port $PORT on 127.0.0.1 is already in use by something else. Pick another with --port N"
fi

if [ "$EFF_PERSISTENCE" = "mongo" ]; then
  bash "$PROJECT_DIR/scripts/db-up.sh" --mongo || die "the databases could not be started (see above)"
else
  bash "$PROJECT_DIR/scripts/db-up.sh" || die "the database could not be started (see above)"
fi
ensure_jar

# ---- 4. secrets for this start: a NEW admin token every time, the generated passwords from .run/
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
DBPW="$(cat "$RUN_DIR/db-app-password")"
[ -n "$DBPW" ] || die "empty .run/db-app-password: run 'bash scripts/reset.sh --yes' and start again"
MONGOPW=""
if [ "$EFF_PERSISTENCE" = "mongo" ]; then
  MONGOPW="$(cat "$RUN_DIR/mongo-root-password")"
  [ -n "$MONGOPW" ] || die "empty .run/mongo-root-password: run 'bash scripts/reset.sh --yes' and start again"
fi

JVM_OPTS=("-Xms$HEAP" "-Xmx$HEAP" "-XX:+UseG1GC")
if [ -f "$PROJECT_DIR/.run/kafka.enabled" ]; then
  JVM_OPTS+=("-Dlab.kafka.enabled=true")
fi
if [ -n "$JFR" ]; then
  JVM_OPTS+=("-XX:StartFlightRecording=name=pocketbank,filename=$JFR,settings=profile,dumponexit=true,jdk.InitialEnvironmentVariable#enabled=false")
fi
APP_ARGS=("--server.port=$PORT")

LOG="$(log_file)"
cd "$PROJECT_DIR"

# ---- 5. report: one line per flag-controlled setting, with its source
effective_line() { # label value source application-property-key
  if [ -n "$2" ]; then
    log "effective $1 = $2  (source: $3)"
  else
    log "effective $1 = $(prop_default "$4")  (source: application default, application.properties)"
  fi
}
effective_line "persistence      " "$PERSISTENCE" "flag --persistence" "pocketbank.persistence"
effective_line "lab endpoints    " "$LAB" "flag --lab" "pocketbank.lab.enabled"
effective_line "default strategy " "$STRATEGY" "flag --strategy" "pocketbank.transfer.strategy"
effective_line "default isolation" "$ISOLATION" "flag --isolation" "pocketbank.transfer.isolation"
effective_line "default lockorder" "$LOCK_ORDER" "flag --lock-order" "pocketbank.transfer.lock-order"
effective_line "retry attempts   " "$MAX_ATTEMPTS" "flag --max-attempts" "pocketbank.retry.max-attempts"
effective_line "hikari pool size " "$POOL" "$POOL_SRC" "spring.datasource.hikari.maximum-pool-size"
log "effective heap            = $HEAP  (source: $HEAP_SRC)"
log "effective port            = $PORT  (source: $PORT_SRC)"
if [ -n "$SCRUBBED" ]; then
  log "ignored inherited variables (names only, removed before the flags were applied):$SCRUBBED"
else
  log "ignored inherited variables: none"
fi
if [ -n "${JAVA_TOOL_OPTIONS:-}${JDK_JAVA_OPTIONS:-}${_JAVA_OPTIONS:-}" ]; then
  log "WARNING: JAVA_TOOL_OPTIONS / JDK_JAVA_OPTIONS / _JAVA_OPTIONS is set in your shell; the JVM applies it (not scrubbed: Maven and proxies may need it)"
fi
if [ "$EFF_PERSISTENCE" = "mongo" ]; then
  log "UNVERIFIED: persistence mongo uses the MongoDB 7 replica-set container (checks C-13, C-14)"
fi

# The environment is assembled inside a subshell that then exec's java, so values live only in that process's environment
# (never in the argument list of 'env' or of anything else). $! is the pid of the subshell, which becomes the JVM.
# Non-secret flags are exported ONLY when given; otherwise application.properties decides (the ambient environment was scrubbed).
# Relaxed binding (UNVERIFIED, C-19): pocketbank.transfer.lock-order <- POCKETBANK_TRANSFER_LOCKORDER, pocketbank.retry.max-attempts
# <- POCKETBANK_RETRY_MAXATTEMPTS (dashes are dropped in the environment form).
(
  export PB_ADMIN_TOKEN="$TOKEN"
  export PB_DB_PASSWORD="$DBPW"
  if [ -n "$MONGOPW" ]; then export PB_MONGO_ROOT_PASSWORD="$MONGOPW"; fi
  if [ -n "$PERSISTENCE" ]; then export POCKETBANK_PERSISTENCE="$PERSISTENCE"; fi
  if [ "$LAB" = "true" ]; then export POCKETBANK_LAB_ENABLED="true"; fi
  if [ -n "$STRATEGY" ]; then export POCKETBANK_TRANSFER_STRATEGY="$STRATEGY"; fi
  if [ -n "$ISOLATION" ]; then export POCKETBANK_TRANSFER_ISOLATION="$ISOLATION"; fi
  if [ -n "$LOCK_ORDER" ]; then export POCKETBANK_TRANSFER_LOCKORDER="$LOCK_ORDER"; fi
  if [ -n "$MAX_ATTEMPTS" ]; then export POCKETBANK_RETRY_MAXATTEMPTS="$MAX_ATTEMPTS"; fi
  if [ -n "$POOL" ]; then
    export SPRING_DATASOURCE_HIKARI_MAXIMUM_POOL_SIZE="$POOL"
    export SPRING_DATASOURCE_HIKARI_MINIMUM_IDLE="$POOL"
  fi
  unset PGPASSWORD
  exec nohup java "${JVM_OPTS[@]}" -jar "target/$JAR_NAME" "${APP_ARGS[@]}" >> "$LOG" 2>&1 < /dev/null
) &
echo "$!" > "$(pid_file)"
unset TOKEN DBPW MONGOPW

printf '%s\n' "$PORT" > "$(port_file)"
printf 'port=%s persistence=%s heap=%s lab=%s strategy=%s isolation=%s lock_order=%s max_attempts=%s pool=%s jfr=%s\n' \
  "$PORT" "$EFF_PERSISTENCE" "$HEAP" "${LAB:-false}" "${STRATEGY:-default}" "${ISOLATION:-default}" "${LOCK_ORDER:-default}" \
  "${MAX_ATTEMPTS:-default}" "${POOL:-default}" "${JFR:-none}" > "$(mode_file)"

if wait_ready 90; then
  log "ready: http://127.0.0.1:$PORT  (pid $(sed -n '1p' "$(pid_file)"), log ${LOG#"$PROJECT_DIR"/})"
  log "admin token file: .run/admin-token (mode 600; never printed; delete the .run folder when finished)"
  exit 0
fi
log "the application did not become ready within 90 seconds (or exited); last log lines:"
tail -n 25 "$LOG" >&2 || true
bash "$PROJECT_DIR/scripts/stop.sh" >/dev/null 2>&1 || true
exit 1
