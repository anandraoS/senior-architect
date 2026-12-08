#!/usr/bin/env bash
# lib.sh - shared helpers for the Week 03 (PocketBank) scripts and scenarios. SOURCED, never executed directly:
#   . "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"
#
# Written for macOS bash 3.2 (no associative arrays, no ${var,,}, no mapfile). GENERATED / NOT EXECUTED: verify on the Mac
# (docs/17-VERIFICATION.md). Nothing here needs sudo or touches anything outside the project folder, and no secret is ever
# stored in a script or placed on a command line (tokens and passwords travel through environment variables, files with
# mode 600 under .run/, and curl's stdin configuration only).
#
# There is exactly ONE application instance (the persistence adapter is chosen at start: start.sh --persistence jdbc|jpa|mongo):
#   port 20301 (or --port, recorded in .run/port), files .run/pocketbank.pid  .run/port  .run/mode, log .run/logs/pocketbank.log
# Functions that took an instance "kind" in Week 02 still accept (and ignore) an optional kind argument, so copied helper calls work.

if [ -n "${POCKETBANK_LIB_LOADED:-}" ]; then
  return 0
fi
POCKETBANK_LIB_LOADED=1

LIB_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
PROJECT_DIR="$(cd "$LIB_DIR/.." && pwd)"
RUN_DIR="$PROJECT_DIR/.run"
# Files created from here on (.run/, passwords, tokens, logs, result files) are readable by this user only. This umask also
# applies to the sourcing script and to the programs it starts (Maven output, the JVM's logs).
umask 077
if [ -d "$RUN_DIR" ] && [ ! -L "$RUN_DIR" ]; then chmod 700 "$RUN_DIR" 2>/dev/null || true; fi
COMPOSE_PROJECT="pocketbank-w03"
DB_CONTAINER="pocketbank-w03-db"
MONGO_CONTAINER="pocketbank-w03-mongo"
DB_PORT="20302"
MONGO_PORT="20303"
APP_PORT_DEFAULT="20301"
JAR_NAME="pocketbank.jar"
LAB_PACKAGE="com.senior.pocketbank.lab"

PASS_COUNT=0
FAIL_COUNT=0
HTTP_CODE=""
HTTP_BODY=""
HTTP_TIME=""
# One id per sourcing shell (seconds since the epoch followed by the shell's pid), fixed at load time so that two calls of idem_key
# made through $(...) with the same arguments print the SAME key. Distinct scenario runs get distinct ids.
IDEM_RUN_ID="$(date +%s)$$"

# ------------------------------------------------------------------------------------------------ basics

log() { printf '[pocketbank] %s\n' "$*" >&2; }
die() { printf '[pocketbank] ERROR: %s\n' "$*" >&2; exit 1; }
note() { printf 'NOTE  %s\n' "$*"; }
need_cmd() { command -v "$1" >/dev/null 2>&1 || die "required command not found: $1"; }

# Strict signed integer: only -?[0-9]+ and at most 18 characters (so test(1) can never overflow).
is_int() {
  case "${1:-}" in
    ''|-|*[!0-9-]*|?*-*) return 1 ;;
  esac
  [ "${#1}" -le 18 ]
}

# Strict unsigned integer.
is_uint() {
  case "${1:-}" in
    ''|*[!0-9]*) return 1 ;;
  esac
  [ "${#1}" -le 18 ]
}

# TCP port 1024..65535.
is_port() {
  is_uint "${1:-}" || return 1
  [ "$1" -ge 1024 ] && [ "$1" -le 65535 ]
}

# Plain decimal number (optional sign and fraction).
is_num() {
  printf '%s' "${1:-}" | grep -Eq '^-?[0-9]+(\.[0-9]+)?$'
}

read_first_line() { if [ -f "$1" ]; then sed -n '1p' "$1"; fi; }

# ------------------------------------------------------------------------------------------------- .env

# Only these keys (the ones documented in env.example) are read from ".env". The file is parsed line by line and
# NEVER sourced, so it cannot execute code. A value must consist of letters, digits, dot, underscore or dash.
# A variable that is already exported in the environment always wins over the file. Secrets are never read from it.
ENV_KEYS="POCKETBANK_PORT POCKETBANK_HEAP POCKETBANK_POOL_SIZE"
# Keys whose value was taken from ".env" (not from the real environment); start.sh prints this so a leaking default is visible.
ENV_FROM_FILE=""
# KNOWN LIMITATION: values from ".env" (for example POCKETBANK_POOL_SIZE) also apply to scenarios that do not pass the flag
# themselves, which can change a scenario's result. start.sh prints the effective values and their source on every start.

# load_env_file: reads the three documented keys from .env into the environment (never overriding an exported variable).
# Sets ENV_FROM_FILE. Prints nothing except a log line for an ignored value.
load_env_file() {
  local file="$PROJECT_DIR/.env" line key value current
  [ -f "$file" ] || return 0
  while IFS= read -r line || [ -n "$line" ]; do
    case "$line" in
      ''|'#'*) continue ;;
    esac
    case "$line" in
      *=*) ;;
      *) continue ;;
    esac
    key="${line%%=*}"
    value="${line#*=}"
    key="$(printf '%s' "$key" | tr -d ' \t')"
    case " $ENV_KEYS " in
      *" $key "*) ;;
      *) continue ;;
    esac
    value="${value%\"}"
    value="${value#\"}"
    case "$value" in
      ''|*[!A-Za-z0-9._-]*)
        log "ignoring .env value for $key (empty or unsupported characters)"
        continue
        ;;
    esac
    current="${!key:-}"
    if [ -z "$current" ]; then
      export "$key=$value"
      ENV_FROM_FILE="$ENV_FROM_FILE $key"
    fi
  done < "$file"
}
load_env_file

# ----------------------------------------------------------------------------------------- instance and URLs

# pid_file, port_file, mode_file, log_file [ignored kind]: the paths of the single application instance.
pid_file() { printf '%s' "$RUN_DIR/pocketbank.pid"; }
port_file() { printf '%s' "$RUN_DIR/port"; }
mode_file() { printf '%s' "$RUN_DIR/mode"; }
log_file() { printf '%s' "$RUN_DIR/logs/pocketbank.log"; }

# app_port: the port start.sh persisted in .run/port (it exists only while the instance runs, so it always wins), else the
# exported POCKETBANK_PORT (also from .env), else 20301. This fixes the Week 01 problem where 'start.sh --port N' was forgotten by
# every other script, and the Week 02 problem that an exported variable beat the recorded port.
app_port() {
  local p=""
  p="$(read_first_line "$RUN_DIR/port")"
  if ! is_port "$p"; then p="${POCKETBANK_PORT:-}"; fi
  is_port "$p" || p="$APP_PORT_DEFAULT"
  printf '%s' "$p"
}

# url_of [ignored kind]: http://127.0.0.1:<port> of the application.
url_of() { printf 'http://127.0.0.1:%s' "$(app_port)"; }

# refresh_urls: sets the global BASE_URL (call it after start_app changed the port).
refresh_urls() {
  BASE_URL="$(url_of)"
}
refresh_urls

# ------------------------------------------------------------------------------------------------- Java

# Requires Java 21 on PATH. Never reads or changes JAVA_HOME (see docs/02-SETUP.md for the Mac commands).
require_java21() {
  need_cmd java
  local out first major
  out="$(java -version 2>&1 || true)"
  first="$(printf '%s\n' "$out" | sed -n '1p')"
  major="$(printf '%s\n' "$first" | sed -n 's/.*version "\([0-9][0-9]*\).*/\1/p')"
  if [ -z "$major" ]; then
    die "could not parse 'java -version' output: $first"
  fi
  if [ "$major" != "21" ]; then
    die "Java 21 is required but found major version $major ($first). Select a Java 21 JDK on PATH and retry."
  fi
}

# ------------------------------------------------------------------------------------------ app process

# app_pid [ignored kind]: prints the pid of the running instance and returns 0, or returns 1. The process command line must
# contain pocketbank.jar (the same check stop.sh makes), so a pid reused by an unrelated process after a reboot is not taken for the app.
app_pid() {
  local f pid cmd
  f="$(pid_file)"
  [ -f "$f" ] || return 1
  pid="$(sed -n '1p' "$f")"
  case "$pid" in
    ''|*[!0-9]*) return 1 ;;
  esac
  kill -0 "$pid" 2>/dev/null || return 1
  cmd="$(ps -p "$pid" -o command= 2>/dev/null || true)"
  case "$cmd" in
    *pocketbank.jar*) ;;
    *) return 1 ;;
  esac
  printf '%s' "$pid"
}

# port_in_use <port>: true when something accepts TCP connections on 127.0.0.1:<port> (bash /dev/tcp, no extra tools).
port_in_use() {
  ( exec 3<>"/dev/tcp/127.0.0.1/$1" ) 2>/dev/null
}

# admin_token: prints the admin token generated by start.sh (.run/admin-token). Dies when the file is missing.
admin_token() {
  local f="$RUN_DIR/admin-token"
  [ -f "$f" ] || die "no admin token file ($f): start the app with 'bash scripts/start.sh' first"
  cat "$f"
}

# curl_with_token <token> <curl args...>: the header goes to curl through a configuration read from standard
# input (-K -), so the token never appears in a process argument list (visible to 'ps').
curl_with_token() {
  local token="$1"
  shift
  printf 'header = "X-Admin-Token: %s"\n' "$token" | curl -K - "$@"
}

# http_status <url> [max seconds]: prints the HTTP status code, or 000 when the connection fails.
http_status() {
  curl -sS -o /dev/null -w '%{http_code}' --max-time "${2:-10}" "$1" 2>/dev/null || true
}

# wait_ready [seconds] [ignored kind]: bounded wait for /actuator/health UP. Returns 1 at once when the JVM died.
wait_ready() {
  local limit="${1:-60}" i=0 body url rec
  url="$(url_of)"
  while [ "$i" -lt "$limit" ]; do
    # the JVM died right after launch (bad option, port clash, database refused the login): stop waiting at once.
    # start.sh records the pid of a subshell that only BECOMES the java process a moment later (exec), and app_pid insists
    # on pocketbank.jar in the command line, so for the first 5 seconds a live recorded pid is accepted as it is.
    if ! app_pid >/dev/null 2>&1; then
      rec="$(read_first_line "$(pid_file)")"
      if [ "$i" -ge 5 ] || ! is_uint "$rec" || ! kill -0 "$rec" 2>/dev/null; then return 1; fi
    fi
    body="$(curl -sS --max-time 2 "$url/actuator/health" 2>/dev/null || true)"
    case "$body" in
      *'"status":"UP"'*) return 0 ;;
    esac
    i=$((i + 1))
    sleep 1
  done
  return 1
}

# api_get <url>: prints the body of a GET; fails (non-zero) on an HTTP error or a connection failure.
api_get() { curl -fsS --max-time 20 "$1"; }

# _http_parse <raw>: raw is "<body>\n<code> <time_total>" as produced by curl -w '\n%{http_code} %{time_total}'.
_http_parse() {
  local raw="$1" last
  if [ -z "$raw" ]; then
    HTTP_CODE="000"; HTTP_BODY=""; HTTP_TIME="0"
    return 0
  fi
  last="${raw##*$'\n'}"
  HTTP_CODE="${last%% *}"
  HTTP_TIME="${last#* }"
  if [ "$last" = "$raw" ]; then HTTP_BODY=""; else HTTP_BODY="${raw%$'\n'*}"; fi
  return 0
}

# http_call <curl args...>: sets HTTP_CODE (000 on connection failure), HTTP_BODY and HTTP_TIME (seconds). Always returns 0.
http_call() {
  local raw
  raw="$(curl -sS --max-time 30 -w '\n%{http_code} %{time_total}' "$@" 2>/dev/null || true)"
  _http_parse "$raw"
}

# http_call_token <token> <curl args...>: the same, with the admin header delivered through curl's stdin configuration.
http_call_token() {
  local token="$1" raw
  shift
  raw="$(curl_with_token "$token" -sS --max-time 30 -w '\n%{http_code} %{time_total}' "$@" 2>/dev/null || true)"
  _http_parse "$raw"
}

# admin_call <METHOD> <URL> [extra curl args]: http_call_token with the token read from .run/admin-token.
admin_call() {
  local method="$1" url="$2" token
  shift 2
  token="$(admin_token)"
  http_call_token "$token" -X "$method" "$url" "$@"
}

# admin_get <URL>: prints the body of an authenticated GET (empty when it fails).
admin_get() {
  local token
  token="$(admin_token)"
  curl_with_token "$token" -sS --max-time 20 "$1" 2>/dev/null || true
}

# ------------------------------------------------------------------------------------------ extraction

# json_num <json> <field>: the first integer value of "field":<number>, empty when absent.
json_num() {
  awk -v k="\"$2\":" '{
    i = index($0, k)
    if (i > 0) {
      s = substr($0, i + length(k))
      if (match(s, /^-?[0-9]+/)) { print substr(s, 1, RLENGTH); exit }
    }
  }' <<<"$1"
}

# json_val <json> <field>: the first value of "field": - a quoted string without its quotes, or a bare token such as
# true, false, null or a number. Empty when the field is absent. Does not understand escapes or nested objects.
json_val() {
  awk -v k="\"$2\":" '{
    i = index($0, k)
    if (i > 0) {
      s = substr($0, i + length(k))
      sub(/^[ \t]+/, "", s)
      if (substr(s, 1, 1) == "\"") {
        s = substr(s, 2)
        j = index(s, "\"")
        print substr(s, 1, j - 1)
        exit
      }
      j = match(s, /[,}\]]/)
      if (j > 0) s = substr(s, 1, j - 1)
      print s
      exit
    }
  }' <<<"$1"
}

# json_val_any <json> <field...>: the first non-empty json_val among the given field names.
json_val_any() {
  local json="$1" f v
  shift
  for f in "$@"; do
    v="$(json_val "$json" "$f")"
    if [ -n "$v" ]; then printf '%s' "$v"; return 0; fi
  done
  return 0
}

# kv <text> <key>: the value of the first "key=value" token (space or newline separated), empty when absent.
kv() {
  awk -v k="$2" '{
    n = length(k) + 1
    for (i = 1; i <= NF; i++) {
      if (substr($i, 1, n) == k "=") { print substr($i, n + 1); exit }
    }
  }' <<<"$1"
}

# kv_or_zero <text> <key>: like kv, but prints 0 when the key is absent (status_<code> keys are only printed when seen).
kv_or_zero() {
  local v
  v="$(kv "$1" "$2")"
  if [ -z "$v" ]; then v="0"; fi
  printf '%s' "$v"
}

# uuids <text>: every UUID found in the text, one per line.
uuids() {
  grep -Eo '[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}' <<<"$1" || true
}

# rate_of <count> <seconds>: count / seconds with one decimal; empty when the inputs are not numbers or seconds is 0.
rate_of() {
  if ! is_num "${1:-}" || ! is_num "${2:-}"; then return 0; fi
  awk -v a="$1" -v s="$2" 'BEGIN { if (s + 0 > 0) printf "%.1f", a / s }'
}

# load_unexpected_statuses <load output> <allowed codes separated by spaces>: prints the status_* keys that occurred
# but are NOT in the allowed list, or the word none.
load_unexpected_statuses() {
  local res
  res="$(awk -v allowed=" $2 " '
    /^status_/ {
      split($0, p, "=")
      cnt = p[2] + 0
      code = p[1]
      sub(/^status_/, "", code)
      if (cnt > 0 && index(allowed, " " code " ") == 0) printf "%s ", p[1]
    }' <<<"$1")"
  if [ -z "$res" ]; then printf 'none'; else printf '%s' "$res"; fi
}

# ------------------------------------------------------------------------------------------- assertions
# Every helper returns 0 so 'set -e' never aborts a scenario half way; failures are counted and reported at the end.
# An empty ACTUAL value is always a failure: it means the extraction (a key name, a JSON field) did not work, and an
# assertion must never pass just because both sides are empty.

pass() { PASS_COUNT=$((PASS_COUNT + 1)); printf 'PASS  %s\n' "$1"; }
fail() { FAIL_COUNT=$((FAIL_COUNT + 1)); printf 'FAIL  %s\n' "$1"; }

assert_eq() { # description expected actual
  if [ -z "$3" ]; then
    fail "$1 (no value extracted; expected '$2')"
  elif [ "$2" = "$3" ]; then
    pass "$1 (= $3)"
  else
    fail "$1 (expected '$2', got '$3')"
  fi
}

assert_ne() { # description unwanted actual
  if [ -z "$3" ]; then
    fail "$1 (no value extracted)"
  elif [ "$2" != "$3" ]; then
    pass "$1 ($3 != $2)"
  else
    fail "$1 (value must differ from '$2')"
  fi
}

assert_ge() { # description minimum actual (integers)
  if is_int "$3" && [ "$3" -ge "$2" ]; then pass "$1 ($3 >= $2)"; else fail "$1 (expected >= $2, got '$3')"; fi
}

assert_le() { # description maximum actual (integers)
  if is_int "$3" && [ "$3" -le "$2" ]; then pass "$1 ($3 <= $2)"; else fail "$1 (expected <= $2, got '$3')"; fi
}

assert_lt() { # description limit actual (integers): actual < limit
  if is_int "$3" && [ "$3" -lt "$2" ]; then pass "$1 ($3 < $2)"; else fail "$1 (expected < $2, got '$3')"; fi
}

assert_float_ge() { # description actual threshold (decimal numbers)
  if is_num "$2" && is_num "$3" && awk -v a="$2" -v b="$3" 'BEGIN { exit !(a + 0 >= b + 0) }'; then
    pass "$1 ($2 >= $3)"
  else
    fail "$1 (expected >= $3, got '$2')"
  fi
}

assert_float_le() { # description actual limit (decimal numbers)
  if is_num "$2" && is_num "$3" && awk -v a="$2" -v b="$3" 'BEGIN { exit !(a + 0 <= b + 0) }'; then
    pass "$1 ($2 <= $3)"
  else
    fail "$1 (expected <= $3, got '$2')"
  fi
}

assert_one_of() { # description "allowed values separated by spaces" actual
  if [ -n "$3" ] && case " $2 " in *" $3 "*) true ;; *) false ;; esac; then
    pass "$1 ($3 in: $2)"
  else
    fail "$1 (expected one of: $2; got '$3')"
  fi
}

assert_contains() { # description text extended-regex
  if [ -n "$2" ] && grep -Eq -- "$3" <<<"$2"; then pass "$1"; else fail "$1 (pattern not found: $3)"; fi
}

assert_not_contains() { # description text extended-regex (the text must be non-empty)
  if [ -n "$2" ] && ! grep -Eq -- "$3" <<<"$2"; then pass "$1"; else fail "$1 (pattern present or no text: $3)"; fi
}

assert_file_contains() { # description file extended-regex
  if [ -f "$2" ] && grep -Eq -- "$3" "$2"; then pass "$1"; else fail "$1 (pattern not found in $2: $3)"; fi
}

assert_status() { # description expected-status url (GET)
  local actual
  actual="$(http_status "$3" 15)"
  assert_eq "$1" "$2" "$actual"
}

# finish_assertions: prints  scenario_result=PASS|FAIL assertions=N failed=M  and returns 0 only for PASS.
finish_assertions() {
  local total=$((PASS_COUNT + FAIL_COUNT)) verdict="FAIL"
  if [ "$FAIL_COUNT" -eq 0 ] && [ "$total" -gt 0 ]; then verdict="PASS"; fi
  printf '\nscenario_result=%s assertions=%s failed=%s\n' "$verdict" "$total" "$FAIL_COUNT"
  [ "$verdict" = "PASS" ]
}

# --------------------------------------------------------------------------------------------- results

# result_file <name>: prints the path of a new timestamped result file under .run/results.
result_file() {
  case "$1" in
    ''|*[!A-Za-z0-9_-]*) die "invalid result name: $1" ;;
  esac
  mkdir -p "$RUN_DIR/results"
  chmod 700 "$RUN_DIR" "$RUN_DIR/results" 2>/dev/null || true
  printf '%s/results/%s-%s.txt' "$RUN_DIR" "$1" "$(date +%Y%m%d-%H%M%S)"
}

# ------------------------------------------------------------------------------------------- building

# is_stale <artefact> [pom]: true when a RUNTIME source file (src/main/java, src/main/resources) is newer than the artefact;
# with a second argument "pom" also when pom.xml is newer. Tests (src/test) are deliberately NOT compared: they do not end up
# in the jar or in the lab tools, and counting them made Maven run again on every call (delaying background load starts).
is_stale() {
  local newer="" d
  for d in "$PROJECT_DIR/src/main/java" "$PROJECT_DIR/src/main/resources"; do
    [ -d "$d" ] || continue
    newer="$(find "$d" -type f -newer "$1" 2>/dev/null | head -n 1 || true)"
    [ -z "$newer" ] || return 0
  done
  if [ "${2:-}" = "pom" ] && [ -f "$PROJECT_DIR/pom.xml" ]; then
    newer="$(find "$PROJECT_DIR/pom.xml" -type f -newer "$1" 2>/dev/null | head -n 1 || true)"
    [ -z "$newer" ] || return 0
  fi
  return 1
}

# warn_if_stale <artefact> [pom]: logs a warning when is_stale holds.
warn_if_stale() {
  if is_stale "$@"; then
    log "WARNING: a source file is newer than $1 - you may be measuring OLD code. Rebuild: bash scripts/_mvn.sh -q -Dmaven.test.skip=true package"
  fi
}

# ensure_jar: builds target/pocketbank.jar when it is missing or older than src/main or pom.xml, then touches it so an unchanged
# tree is not rebuilt on the next call. -Dmaven.test.skip=true skips test COMPILATION as well, so a broken test source cannot
# block start.sh or a scenario. Call it once BEFORE a timed window: Maven must never run inside a measurement.
ensure_jar() {
  local jar="$PROJECT_DIR/target/$JAR_NAME"
  if [ ! -f "$jar" ] || is_stale "$jar" pom; then
    log "target/$JAR_NAME is missing or stale: building it (needs Maven and, on the first run, internet access)"
    ( cd "$PROJECT_DIR" && bash scripts/_mvn.sh -q -Dmaven.test.skip=true package ) || die "build failed; see the Maven output above"
    [ -f "$jar" ] && touch "$jar"
  fi
  [ -f "$jar" ] || die "build did not produce $jar"
  warn_if_stale "$jar" pom
}

# ensure_classes: compiles target/classes when a lab tool (LoadGenerator, TransferClient) is missing or stale (the tools run from
# target/classes), then touches the marker classes. A scenario that starts a background load calls it once, quietly, before its
# timed window.
ensure_classes() {
  local base="$PROJECT_DIR/target/classes/com/senior/pocketbank/lab" m need="false"
  for m in LoadGenerator TransferClient; do
    if [ ! -f "$base/$m.class" ] || is_stale "$base/$m.class" pom; then need="true"; fi
  done
  if [ "$need" = "true" ]; then
    log "compiled classes are missing or stale: compiling (needs Maven and, on the first run, internet access)"
    ( cd "$PROJECT_DIR" && bash scripts/_mvn.sh -q -Dmaven.test.skip=true compile ) || die "compile failed; see the Maven output above"
    for m in LoadGenerator TransferClient; do
      [ -f "$base/$m.class" ] && touch "$base/$m.class"
    done
  fi
  for m in LoadGenerator TransferClient; do
    [ -f "$base/$m.class" ] || die "compile did not produce $base/$m.class"
  done
}

# run_tool <ClassName in com.senior.pocketbank.lab> <args...>: runs one of the command-line lab tools.
run_tool() {
  local cls="$1"
  shift
  ensure_classes
  ( cd "$PROJECT_DIR" && java -cp target/classes "$LAB_PACKAGE.$cls" "$@" )
}

# run_load <LoadGenerator args...> and run_client <TransferClient args...>
run_load() { run_tool LoadGenerator "$@"; }
run_client() { run_tool TransferClient "$@"; }

# --------------------------------------------------------------------------------------------- database

# _ensure_mongo_variables: compose interpolates the WHOLE compose.yaml (also services of an inactive profile), and the mongo
# service requires PB_MONGO_ROOT_PASSWORD and PB_MONGO_KEYFILE_CONTENT (the ':?' form). So every dc call needs both variables to
# be set: the real values from .run/ when db-up.sh --mongo generated them, else a non-secret marker that only satisfies the
# parsing (the mongo service is never started without the profile, and db-up.sh --mongo generates real values first).
# UNVERIFIED: Compose's interpolation of inactive-profile services (check C-13).
_ensure_mongo_variables() {
  # The generated file always wins (an inherited placeholder from an earlier call must never reach 'up'); without a file an
  # already exported value is kept, and only when nothing is set the placeholder is used.
  if [ -s "$RUN_DIR/mongo-root-password" ]; then
    PB_MONGO_ROOT_PASSWORD="$(cat "$RUN_DIR/mongo-root-password")"
  elif [ -z "${PB_MONGO_ROOT_PASSWORD:-}" ]; then
    PB_MONGO_ROOT_PASSWORD="placeholder-compose-parse-only"
  fi
  if [ -s "$RUN_DIR/mongo-keyfile-content" ]; then
    PB_MONGO_KEYFILE_CONTENT="$(cat "$RUN_DIR/mongo-keyfile-content")"
  elif [ -z "${PB_MONGO_KEYFILE_CONTENT:-}" ]; then
    PB_MONGO_KEYFILE_CONTENT="placeholder-compose-parse-only"
  fi
  export PB_MONGO_ROOT_PASSWORD PB_MONGO_KEYFILE_CONTENT
}

# dc <docker compose args...>: ALWAYS scoped to this project (-p pocketbank-w03) and this compose file. Exports the mongo variables
# (see above) in the calling shell. Put global options such as --profile mongo first: dc --profile mongo up -d
dc() {
  _ensure_mongo_variables
  docker compose -p "$COMPOSE_PROJECT" -f "$PROJECT_DIR/compose.yaml" "$@"
}

# need_docker: dies unless docker and the compose v2 plugin exist.
need_docker() {
  need_cmd docker
  docker compose version >/dev/null 2>&1 || die "'docker compose' (the Compose v2 plugin) is required but not available"
}

# load_db_passwords: exports the generated passwords from .run/ so compose can interpolate compose.yaml (it requires both
# variables, also for 'exec'). Nothing is printed. PGPASSWORD is deliberately NOT exported on the host: psql gets it only
# inside the container (see dc_exec_psql). Sets PB_DB_ADMIN_PASSWORD and PB_DB_PASSWORD.
load_db_passwords() {
  local a="$RUN_DIR/db-admin-password" p="$RUN_DIR/db-app-password"
  [ -f "$a" ] && [ -f "$p" ] || die "no database password files in .run/: start the database with 'bash scripts/db-up.sh'"
  PB_DB_ADMIN_PASSWORD="$(cat "$a")"
  PB_DB_PASSWORD="$(cat "$p")"
  [ -n "$PB_DB_ADMIN_PASSWORD" ] && [ -n "$PB_DB_PASSWORD" ] || die "empty database password file in .run/"
  export PB_DB_ADMIN_PASSWORD PB_DB_PASSWORD
}

# load_db_passwords_for_teardown: stop/down only need compose to be able to PARSE compose.yaml (it requires both variables).
# When the password files are gone, a non-secret marker string is exported purely to satisfy the interpolation.
load_db_passwords_for_teardown() {
  if [ -f "$RUN_DIR/db-admin-password" ] && [ -f "$RUN_DIR/db-app-password" ]; then
    load_db_passwords
  else
    PB_DB_ADMIN_PASSWORD="placeholder-compose-parse-only"
    PB_DB_PASSWORD="placeholder-compose-parse-only"
    export PB_DB_ADMIN_PASSWORD PB_DB_PASSWORD
  fi
}

# db_container_running: prints true or false (empty when the container does not exist).
db_container_running() {
  docker inspect --format '{{.State.Running}}' "$DB_CONTAINER" 2>/dev/null || true
}

# mongo_container_running: prints true or false (empty when the container does not exist).
mongo_container_running() {
  docker inspect --format '{{.State.Running}}' "$MONGO_CONTAINER" 2>/dev/null || true
}

# dc_exec_psql <psql args...>: runs psql inside the database container as the application role over TCP to the compose SERVICE NAME
# 'db' (-h db), so the password is really checked: inside the container 'db' resolves to the container's own address on the compose
# network, NOT to loopback, and the postgres image's default pg_hba.conf trusts only the unix socket and 127.0.0.1 / ::1 (a
# 'psql -h 127.0.0.1' login would succeed with ANY password and could not detect a stale volume initialised with older passwords).
# The server listens on all addresses after initialisation (the image's own default). The container health check keeps using
# 'pg_isready -h 127.0.0.1' because it needs no password. UNVERIFIED (check C-02): if the service name did not resolve on some Docker
# setup, the symptom is 'could not translate host name "db"', and the remedy is to replace 'db' by the container's hostname.
# It does NOT rely on how Compose resolves 'exec -e NAME' from the host environment: a small 'sh -c' wrapper
# runs INSIDE the container, where compose.yaml has already put PB_DB_PASSWORD, and sets PGPASSWORD from it just for the
# psql process. No password is on any host or container command line, and the host never exports PGPASSWORD.
# The search_path comes from DB_SCHEMA (default pocketbank; only pocketbank or pocketbank_test are accepted) and is handed to the
# wrapper as its first positional parameter, which becomes PGOPTIONS=-csearch_path=<schema>; it is never built from unvalidated
# input. Reads SQL from standard input when given. DB_INTERACTIVE=1 keeps a TTY (only db.sh psql sets it).
dc_exec_psql() {
  local schema="${DB_SCHEMA:-pocketbank}"
  case "$schema" in
    pocketbank|pocketbank_test) ;;
    *) die "DB_SCHEMA must be one of: pocketbank, pocketbank_test" ;;
  esac
  if [ "${DB_INTERACTIVE:-0}" = "1" ]; then
    dc exec db sh -c 'schema="$1"; shift; PGPASSWORD="$PB_DB_PASSWORD" PGOPTIONS="-csearch_path=$schema" exec psql -h db -U pocketbank_app -d pocketbank -X -v ON_ERROR_STOP=1 "$@"' sh "$schema" "$@"
  else
    dc exec -T db sh -c 'schema="$1"; shift; PGPASSWORD="$PB_DB_PASSWORD" PGOPTIONS="-csearch_path=$schema" exec psql -h db -U pocketbank_app -d pocketbank -X -v ON_ERROR_STOP=1 "$@"' sh "$schema" "$@"
  fi
}

# db_invariants [SCHEMA]: runs scripts/db.sh invariants (default schema pocketbank); prints PASS/FAIL lines for INV-TOTAL,
# INV-LEDGER, INV-PAIRED and INV-NONNEG and returns non-zero when one fails. Needs the database container.
db_invariants() { bash "$PROJECT_DIR/scripts/db.sh" invariants "${1:-pocketbank}"; }

# ------------------------------------------------------------------------------------ scenario conveniences

# prop_default <key>: the default of a key in src/main/resources/application.properties, or "unknown".
prop_default() {
  local v=""
  if [ -f "$PROJECT_DIR/src/main/resources/application.properties" ]; then
    v="$(grep -E "^$1=" "$PROJECT_DIR/src/main/resources/application.properties" 2>/dev/null | head -n 1 | cut -d= -f2- || true)"
  fi
  if [ -n "$v" ]; then printf '%s' "$v"; else printf 'unknown'; fi
}

# descendants_of <pid>: prints the pids of every descendant of <pid> (children, grandchildren, ...), one per line, found with
# 'ps -A -o pid= -o ppid=' only (no pkill, no killall). At most 8 generations.
descendants_of() {
  local table frontier next p kids depth=0
  table="$(ps -A -o pid= -o ppid= 2>/dev/null || true)"
  frontier="$1"
  while [ -n "$frontier" ] && [ "$depth" -lt 8 ]; do
    next=""
    for p in $frontier; do
      kids="$(awk -v p="$p" '$2 == p { print $1 }' <<<"$table")"
      if [ -n "$kids" ]; then
        printf '%s\n' "$kids"
        next="$next $(printf '%s' "$kids" | tr '\n' ' ')"
      fi
    done
    frontier="$next"
    depth=$((depth + 1))
  done
}

# kill_tree <pid>: SIGTERM to <pid> and to all of its descendants (a background 'bash scripts/load.sh' has java and tee below it).
kill_tree() {
  local root="${1:-}" p
  is_uint "$root" || return 0
  for p in $root $(descendants_of "$root"); do
    kill "$p" 2>/dev/null || true
  done
  return 0
}

# kill_background_jobs [extra pids...]: kill_tree for every background job of THIS shell ('kill $(jobs -p)' style) and for each
# extra pid given. Tolerates empty or already finished pids. Scenarios call it from the cleanup trap inside their { ... } group.
kill_background_jobs() {
  local p list
  list="$(jobs -p 2>/dev/null || true)"
  for p in $list "$@"; do
    case "$p" in
      ''|*[!0-9]*) continue ;;
    esac
    kill_tree "$p"
  done
  return 0
}

# wait_load_running [max seconds] [poll seconds]: polls GET /admin/stats (default once a second; a fractional second such as 0.1 is
# accepted) until the Hikari pool reports active >= 1, i.e. a background load really holds a connection (instead of trusting a fixed
# sleep). Returns 0 when seen, 1 after the bound.
wait_load_running() {
  local limit="${1:-10}" pause="${2:-1}" deadline stats act
  deadline=$(( $(date +%s) + limit ))   # an overall deadline: one slow answer cannot stretch the wait
  while [ "$(date +%s)" -lt "$deadline" ]; do
    stats="$(admin_get "$(url_of)/admin/stats")"
    act="$(json_num "$stats" active)"
    if is_uint "$act" && [ "$act" -ge 1 ]; then return 0; fi
    sleep "$pause"
  done
  return 1
}

# ------------------------------------------------------------------------------- PocketBank scenario helpers
# All of these talk to the application at url_of (the port recorded by start.sh). None prints a secret: the admin token is read
# from .run/admin-token and sent through curl's stdin configuration only.

# idem_key <prefix> <n>: prints a unique idempotency key '<prefix>-<run id>-<n>' of 8..64 characters from [A-Za-z0-9_-].
# The prefix is sanitised (other characters become '-') and cut to 24 characters; n must be an unsigned integer.
# The run id (IDEM_RUN_ID, seconds since the epoch followed by the shell pid) is fixed at load time, so the same arguments print the
# same key within one shell. No side effect.
idem_key() {
  local p="${1:-k}" n="${2:-0}"
  is_uint "$n" || die "idem_key: n must be an unsigned integer, got '$n'"
  p="$(printf '%s' "$p" | tr -c 'A-Za-z0-9_-' '-')"
  p="${p:0:24}"
  [ -n "$p" ] || p="k"
  printf '%s-%s-%s' "$p" "$IDEM_RUN_ID" "$n"
}

# fixture_reset [balanceMinor] [accounts]: POST /admin/fixture/reset?balanceMinor=..&accounts=..&confirm=RESET-POCKETBANK with the
# admin token (defaults 1000000 and 2). Truncates ledger and transfers and re-creates the accounts. Dies on any answer but 200.
# Sets HTTP_CODE, HTTP_BODY. Prints nothing.
fixture_reset() {
  local bal="${1:-1000000}" accts="${2:-2}"
  is_uint "$bal" || die "fixture_reset: balanceMinor must be an unsigned integer, got '$bal'"
  is_uint "$accts" || die "fixture_reset: accounts must be an unsigned integer, got '$accts'"
  admin_call POST "$(url_of)/admin/fixture/reset?balanceMinor=$bal&accounts=$accts&confirm=RESET-POCKETBANK"
  if [ "$HTTP_CODE" != "200" ]; then
    die "fixture reset failed: HTTP $HTTP_CODE ${HTTP_BODY:-<no body>}"
  fi
}

# transfer_as <key> <from> <to> <amountMinor>: POST /transfers with header Idempotency-Key: <key> (header omitted when the key is
# empty, to test the missing-header case). The four values are put into the JSON body as given (an invalid amount such as 0 or
# -5 is deliberately NOT rejected here). Sets HTTP_CODE, HTTP_BODY, HTTP_TIME. Always returns 0.
transfer_as() {
  local key="$1" from="$2" to="$3" amount="$4"
  if [ -n "$key" ]; then
    http_call -X POST "$(url_of)/transfers" -H "Idempotency-Key: $key" -H 'Content-Type: application/json' \
      --data "{\"from\":\"$from\",\"to\":\"$to\",\"amountMinor\":$amount}"
  else
    http_call -X POST "$(url_of)/transfers" -H 'Content-Type: application/json' \
      --data "{\"from\":\"$from\",\"to\":\"$to\",\"amountMinor\":$amount}"
  fi
}

# lab_transfer <key> <from> <to> <amountMinor> <extra json fields>: POST /lab/transfers (needs start.sh --lab). The fifth argument is
# the INSIDE of a JSON object appended to the body, for example '"strategy":"OPTIMISTIC","gapMs":200' (may be empty).
# Sets HTTP_CODE, HTTP_BODY, HTTP_TIME. Always returns 0.
lab_transfer() {
  local key="$1" from="$2" to="$3" amount="$4" extra="${5:-}" body
  body="{\"from\":\"$from\",\"to\":\"$to\",\"amountMinor\":$amount"
  if [ -n "$extra" ]; then body="$body,$extra"; fi
  body="$body}"
  if [ -n "$key" ]; then
    http_call -X POST "$(url_of)/lab/transfers" -H "Idempotency-Key: $key" -H 'Content-Type: application/json' --data "$body"
  else
    http_call -X POST "$(url_of)/lab/transfers" -H 'Content-Type: application/json' --data "$body"
  fi
}

# acct_balance <account id>: prints balanceMinor of GET /accounts/<id> (empty when the request failed).
acct_balance() {
  local body
  case "${1:-}" in
    ''|*[!A-Za-z0-9-]*) die "acct_balance: invalid account id '${1:-}'" ;;
  esac
  body="$(api_get "$(url_of)/accounts/$1" 2>/dev/null || true)"
  json_num "$body" balanceMinor
}

# total_balance: prints the sum of balanceMinor over GET /accounts (empty when the request failed).
total_balance() {
  local body
  body="$(api_get "$(url_of)/accounts" 2>/dev/null || true)"
  [ -n "$body" ] || return 0
  # grep exits 1 when nothing matches; '|| true' keeps 'set -e' and 'pipefail' of the caller from aborting on that.
  { printf '%s\n' "$body" | grep -Eo '"balanceMinor":-?[0-9]+' | awk -F: 'BEGIN { s = 0 } { s += $2 } END { printf "%d", s }'; } || true
}

# reconcile_state: prints true, false or unavailable. true / false is the top-level "ok" of GET /audit/reconciliation; unavailable means
# the request failed (HTTP error, connection failure) or the body is not a reconciliation report (it must contain '"accounts":'),
# so a 500 or an empty answer can never be mistaken for "the books are broken". The per-account "ok" fields that follow "accounts" are
# cut off first. Scenarios that ASSERT a broken reconciliation (S03-03 part A, S03-12 non-transactional run) must use this function and
# require the state false.
reconcile_state() {
  local body head v
  body="$(api_get "$(url_of)/audit/reconciliation" 2>/dev/null || true)"
  case "$body" in
    *'"accounts":'*) ;;
    *) printf 'unavailable'; return 0 ;;
  esac
  head="${body%%\"accounts\":*}"
  v="$(json_val "$head" ok)"
  case "$v" in
    true) printf 'true' ;;
    false) printf 'false' ;;
    *) printf 'unavailable' ;;
  esac
}

# reconcile_ok: backward-compatible wrapper of reconcile_state: prints true only for state true, and false for BOTH false and
# unavailable. Fine for assertions that expect true (an unavailable answer then fails them, as it must); never use it to prove
# "the books are broken": use reconcile_state for that.
reconcile_ok() {
  if [ "$(reconcile_state)" = "true" ]; then printf 'true'; else printf 'false'; fi
}

# stat <name>: prints one counter of GET /admin/stats under "transfers" (deadlocks, retries, committed, ...) as an integer, 0 when
# absent. NOTE: this function shadows the stat(1) command inside scripts that source lib.sh; nothing here calls that command.
stat() {
  local name="${1:-}" body marker='"transfers":' tail v
  case "$name" in
    ''|*[!A-Za-z]*) die "stat: invalid counter name '$name'" ;;
  esac
  body="$(admin_get "$(url_of)/admin/stats")"
  tail="${body#*"$marker"}"
  if [ "$tail" = "$body" ]; then printf '0'; return 0; fi
  v="$(json_num "$tail" "$name")"
  if [ -z "$v" ]; then v="0"; fi
  printf '%s' "$v"
}

# stats_reset: POST /admin/stats/reset with the admin token (zeroes the transfer counters). Dies unless the answer is 200.
# Sets HTTP_CODE, HTTP_BODY.
stats_reset() {
  admin_call POST "$(url_of)/admin/stats/reset"
  if [ "$HTTP_CODE" != "200" ]; then
    die "stats reset failed: HTTP $HTTP_CODE ${HTTP_BODY:-<no body>}"
  fi
}

# start_app [start.sh flags...]: bash scripts/start.sh <flags> (dies on failure), then wait_ready and refresh_urls. Sets BASE_URL.
# Side effects: builds the jar when stale, starts the database container, starts the JVM in the background, writes .run/.
start_app() {
  bash "$PROJECT_DIR/scripts/start.sh" "$@" || die "start.sh failed (flags: $*)"
  wait_ready 60 || die "the application did not answer /actuator/health after start (flags: $*)"
  refresh_urls
}

# restart_app [start.sh flags...]: stop.sh (ignored when nothing runs), then start_app with the flags.
# NOTE: start_app and restart_app call die, which EXITS the calling shell. To test the outcome ('did the restore work?') call them in a
# subshell:  if ( restart_app ); then ... else ... fi   (the scenarios do; a plain 'if restart_app' could never reach its else branch).
# A subshell cannot refresh BASE_URL: call refresh_urls afterwards when the port may have changed.
restart_app() {
  bash "$PROJECT_DIR/scripts/stop.sh" || true
  start_app "$@"
}
