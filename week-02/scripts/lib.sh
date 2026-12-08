#!/usr/bin/env bash
# lib.sh - shared helpers for the Week 02 (PhoneRush) scripts and scenarios. SOURCED, never executed directly:
#   . "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"
#
# Written for macOS bash 3.2 (no associative arrays, no ${var,,}, no mapfile). GENERATED / NOT EXECUTED: verify on the Mac
# (docs/17-VERIFICATION.md). Nothing here needs sudo or touches anything outside the project folder, and no secret is ever
# stored in a script or placed on a command line (tokens and passwords travel through environment variables, files with
# mode 600 under .run/, and curl's stdin configuration only).
#
# Two application instances can exist at the same time, identified by a "kind":
#   app       port 20201 (or --port / PHONERUSH_PORT), files .run/phonerush.pid  .run/port           .run/mode
#   baseline  port 20203 (flawed instance),            files .run/baseline.pid   .run/baseline.port  .run/baseline.mode

if [ -n "${PHONERUSH_LIB_LOADED:-}" ]; then
  return 0
fi
PHONERUSH_LIB_LOADED=1

LIB_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
PROJECT_DIR="$(cd "$LIB_DIR/.." && pwd)"
RUN_DIR="$PROJECT_DIR/.run"
# Files created from here on (.run/, passwords, tokens, logs, result files) are readable by this user only. This umask also
# applies to the sourcing script and to the programs it starts (Maven output, the JVM's logs).
umask 077
if [ -d "$RUN_DIR" ] && [ ! -L "$RUN_DIR" ]; then chmod 700 "$RUN_DIR" 2>/dev/null || true; fi
COMPOSE_PROJECT="phonerush-w02"
DB_CONTAINER="phonerush-w02-db"
DB_PORT="20202"
SKU="PHONE-001"

PASS_COUNT=0
FAIL_COUNT=0
HTTP_CODE=""
HTTP_BODY=""
HTTP_TIME=""

# ------------------------------------------------------------------------------------------------ basics

log() { printf '[phonerush] %s\n' "$*" >&2; }
die() { printf '[phonerush] ERROR: %s\n' "$*" >&2; exit 1; }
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

# shopper_id N -> S001 .. S010
shopper_id() { printf 'S%03d' "$1"; }

read_first_line() { if [ -f "$1" ]; then sed -n '1p' "$1"; fi; }

# ------------------------------------------------------------------------------------------------- .env

# Only these keys (the ones documented in env.example) are read from ".env". The file is parsed line by line and
# NEVER sourced, so it cannot execute code. A value must consist of letters, digits, dot, underscore or dash.
# A variable that is already exported in the environment always wins over the file. Secrets are never read from it.
ENV_KEYS="PHONERUSH_PORT PHONERUSH_HEAP PHONERUSH_POOL_SIZE PHONERUSH_TOMCAT_THREADS PHONERUSH_TTL_SECONDS"
# Keys whose value was taken from ".env" (not from the real environment); start.sh prints this so a leaking default is visible.
ENV_FROM_FILE=""
# KNOWN LIMITATION: values from ".env" (for example PHONERUSH_POOL_SIZE) also apply to scenarios that do not pass the flag
# themselves, which can change a scenario's result. start.sh prints the effective values and their source on every start.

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

# ----------------------------------------------------------------------------------------- instances and URLs

pid_file() { if [ "$1" = "baseline" ]; then printf '%s' "$RUN_DIR/baseline.pid"; else printf '%s' "$RUN_DIR/phonerush.pid"; fi; }
port_file() { if [ "$1" = "baseline" ]; then printf '%s' "$RUN_DIR/baseline.port"; else printf '%s' "$RUN_DIR/port"; fi; }
mode_file() { if [ "$1" = "baseline" ]; then printf '%s' "$RUN_DIR/baseline.mode"; else printf '%s' "$RUN_DIR/mode"; fi; }
log_file() { if [ "$1" = "baseline" ]; then printf '%s' "$RUN_DIR/logs/baseline.log"; else printf '%s' "$RUN_DIR/logs/phonerush.log"; fi; }

# kind_port <kind>: the app port is PHONERUSH_PORT, else the value start.sh persisted in .run/port, else 20201.
# The baseline port is the value start.sh persisted in .run/baseline.port, else 20203.
# (This fixes the Week 01 problem where 'start.sh --port N' was forgotten by every other script.)
kind_port() {
  local p=""
  if [ "$1" = "baseline" ]; then
    p="$(read_first_line "$RUN_DIR/baseline.port")"
    is_port "$p" || p="20203"
  else
    p="${PHONERUSH_PORT:-}"
    if ! is_port "$p"; then p="$(read_first_line "$RUN_DIR/port")"; fi
    is_port "$p" || p="20201"
  fi
  printf '%s' "$p"
}

url_of() { printf 'http://127.0.0.1:%s' "$(kind_port "$1")"; }

refresh_urls() {
  BASE_URL="$(url_of app)"
  BASELINE_URL="$(url_of baseline)"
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

# app_pid [kind]: prints the pid of the running instance and returns 0, or returns 1. The process command line must contain
# phonerush.jar (the same check stop.sh makes), so a pid reused by an unrelated process after a reboot is not taken for the app.
app_pid() {
  local f pid cmd
  f="$(pid_file "${1:-app}")"
  [ -f "$f" ] || return 1
  pid="$(sed -n '1p' "$f")"
  case "$pid" in
    ''|*[!0-9]*) return 1 ;;
  esac
  kill -0 "$pid" 2>/dev/null || return 1
  cmd="$(ps -p "$pid" -o command= 2>/dev/null || true)"
  case "$cmd" in
    *phonerush.jar*) ;;
    *) return 1 ;;
  esac
  printf '%s' "$pid"
}

# port_in_use <port>: true when something accepts TCP connections on 127.0.0.1:<port> (bash /dev/tcp, no extra tools).
port_in_use() {
  ( exec 3<>"/dev/tcp/127.0.0.1/$1" ) 2>/dev/null
}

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

# Prints the HTTP status code, or 000 when the connection fails.
http_status() {
  curl -sS -o /dev/null -w '%{http_code}' --max-time "${2:-10}" "$1" 2>/dev/null || true
}

# wait_ready [seconds] [kind]: bounded wait for /actuator/health UP. Returns 1 at once when the JVM died.
wait_ready() {
  local limit="${1:-60}" kind="${2:-app}" i=0 body url rec
  url="$(url_of "$kind")"
  while [ "$i" -lt "$limit" ]; do
    # the JVM died right after launch (bad option, port clash, database refused the login): stop waiting at once.
    # start.sh records the pid of a subshell that only BECOMES the java process a moment later (exec), and app_pid insists
    # on phonerush.jar in the command line, so for the first 5 seconds a live recorded pid is accepted as it is.
    if ! app_pid "$kind" >/dev/null 2>&1; then
      rec="$(read_first_line "$(pid_file "$kind")")"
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

# is_stale <artefact> [with-pom]: true when a RUNTIME source file (src/main/java, src/main/resources) is newer than the artefact;
# with a second argument "pom" also when pom.xml is newer. Tests (src/test) are deliberately NOT compared: they do not end up in
# the jar or in the lab tools, and counting them made Maven run again on every call (delaying background load starts).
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

warn_if_stale() { # artefact [pom]
  if is_stale "$@"; then
    log "WARNING: a source file is newer than $1 - you may be measuring OLD code. Rebuild: bash scripts/_mvn.sh -q -Dmaven.test.skip=true package"
  fi
}

# ensure_jar: builds target/phonerush.jar when it is missing or older than src/main or pom.xml, then touches it so an unchanged
# tree is not rebuilt on the next call. -Dmaven.test.skip=true skips test COMPILATION as well, so a broken test source cannot
# block start.sh or a scenario. Call it once BEFORE a timed window: Maven must never run inside a measurement.
ensure_jar() {
  local jar="$PROJECT_DIR/target/phonerush.jar"
  if [ ! -f "$jar" ] || is_stale "$jar" pom; then
    log "target/phonerush.jar is missing or stale: building it (needs Maven and, on the first run, internet access)"
    ( cd "$PROJECT_DIR" && bash scripts/_mvn.sh -q -Dmaven.test.skip=true package ) || die "build failed; see the Maven output above"
    [ -f "$jar" ] && touch "$jar"
  fi
  [ -f "$jar" ] || die "build did not produce $jar"
  warn_if_stale "$jar" pom
}

# ensure_classes: compiles target/classes when the lab tools are missing or stale (the tools run from target/classes), then
# touches the marker class. A scenario that starts a background load calls it once, quietly, before its timed window.
ensure_classes() {
  local marker="$PROJECT_DIR/target/classes/com/senior/phonerush/lab/LoadGenerator.class"
  if [ ! -f "$marker" ] || is_stale "$marker" pom; then
    log "compiled classes are missing or stale: compiling (needs Maven and, on the first run, internet access)"
    ( cd "$PROJECT_DIR" && bash scripts/_mvn.sh -q -Dmaven.test.skip=true compile ) || die "compile failed; see the Maven output above"
    [ -f "$marker" ] && touch "$marker"
  fi
  [ -f "$marker" ] || die "compile did not produce $marker"
  warn_if_stale "$marker" pom
}

# run_tool <ClassName in com.senior.phonerush.lab> <args...>: runs one of the command-line lab tools.
run_tool() {
  local cls="$1"
  shift
  ensure_classes
  ( cd "$PROJECT_DIR" && java -cp target/classes "com.senior.phonerush.lab.$cls" "$@" )
}

run_load() { run_tool LoadGenerator "$@"; }
run_client() { run_tool FlashSaleClient "$@"; }

# --------------------------------------------------------------------------------------------- database

# dc <docker compose args...>: ALWAYS scoped to this project (-p phonerush-w02) and this compose file.
dc() { docker compose -p "$COMPOSE_PROJECT" -f "$PROJECT_DIR/compose.yaml" "$@"; }

need_docker() {
  need_cmd docker
  docker compose version >/dev/null 2>&1 || die "'docker compose' (the Compose v2 plugin) is required but not available"
}

# load_db_passwords: exports the generated passwords from .run/ so compose can interpolate compose.yaml (it requires both
# variables, also for 'exec'). Nothing is printed. PGPASSWORD is deliberately NOT exported on the host: psql gets it only
# inside the container (see dc_exec_psql).
load_db_passwords() {
  local a="$RUN_DIR/db-admin-password" p="$RUN_DIR/db-app-password"
  [ -f "$a" ] && [ -f "$p" ] || die "no database password files in .run/: start the database with 'bash scripts/db-up.sh'"
  PHONERUSH_DB_ADMIN_PASSWORD="$(cat "$a")"
  PHONERUSH_DB_PASSWORD="$(cat "$p")"
  [ -n "$PHONERUSH_DB_ADMIN_PASSWORD" ] && [ -n "$PHONERUSH_DB_PASSWORD" ] || die "empty database password file in .run/"
  export PHONERUSH_DB_ADMIN_PASSWORD PHONERUSH_DB_PASSWORD
}

# load_db_passwords_for_teardown: stop/down only need compose to be able to PARSE compose.yaml (it requires both variables).
# When the password files are gone, a non-secret marker string is exported purely to satisfy the interpolation.
load_db_passwords_for_teardown() {
  if [ -f "$RUN_DIR/db-admin-password" ] && [ -f "$RUN_DIR/db-app-password" ]; then
    load_db_passwords
  else
    PHONERUSH_DB_ADMIN_PASSWORD="placeholder-compose-parse-only"
    PHONERUSH_DB_PASSWORD="placeholder-compose-parse-only"
    export PHONERUSH_DB_ADMIN_PASSWORD PHONERUSH_DB_PASSWORD
  fi
}

# db_container_running: prints true or false (empty when the container does not exist).
db_container_running() {
  docker inspect --format '{{.State.Running}}' "$DB_CONTAINER" 2>/dev/null || true
}

# dc_exec_psql <psql args...>: runs psql inside the database container as the application role over TCP (so the password is
# really checked). It does NOT rely on how Compose resolves 'exec -e NAME' from the host environment: a small 'sh -c' wrapper
# runs INSIDE the container, where compose.yaml has already put PHONERUSH_DB_PASSWORD, and sets PGPASSWORD from it just for the
# psql process. No password is on any host or container command line, and the host never exports PGPASSWORD.
# The search_path comes from DB_SCHEMA (default phonerush; only phonerush, baseline or phonerush_test are accepted) and is
# handed to the wrapper as its first positional parameter, which becomes PGOPTIONS=-csearch_path=<schema>; it is never built
# from unvalidated input. Reads SQL from standard input when given. DB_INTERACTIVE=1 keeps a TTY (only db.sh psql sets it).
dc_exec_psql() {
  local schema="${DB_SCHEMA:-phonerush}"
  case "$schema" in
    phonerush|baseline|phonerush_test) ;;
    *) die "DB_SCHEMA must be one of: phonerush, baseline, phonerush_test" ;;
  esac
  if [ "${DB_INTERACTIVE:-0}" = "1" ]; then
    dc exec db sh -c 'schema="$1"; shift; PGPASSWORD="$PHONERUSH_DB_PASSWORD" PGOPTIONS="-csearch_path=$schema" exec psql -h 127.0.0.1 -U phonerush_app -d phonerush -X -v ON_ERROR_STOP=1 "$@"' sh "$schema" "$@"
  else
    dc exec -T db sh -c 'schema="$1"; shift; PGPASSWORD="$PHONERUSH_DB_PASSWORD" PGOPTIONS="-csearch_path=$schema" exec psql -h 127.0.0.1 -U phonerush_app -d phonerush -X -v ON_ERROR_STOP=1 "$@"' sh "$schema" "$@"
  fi
}

# sample_db_max <samples 1..60> <interval seconds 1..10> <outfile>: polls 'db.sh activity' a bounded number of times and
# writes one line: ok_samples=N max_app_connections=N max_active_sessions=N max_pg_sleep_sessions=N
sample_db_max() {
  local n="$1" gap="$2" out="$3" i=0 ok=0 max_conn=0 max_act=0 max_sleep=0 res c a s
  while [ "$i" -lt "$n" ]; do
    res="$(bash "$PROJECT_DIR/scripts/db.sh" activity 2>/dev/null || true)"
    c="$(kv "$res" app_connections)"
    a="$(kv "$res" active_sessions)"
    s="$(kv "$res" pg_sleep_sessions)"
    if is_uint "$c" && is_uint "$a" && is_uint "$s"; then
      ok=$((ok + 1))
      if [ "$c" -gt "$max_conn" ]; then max_conn="$c"; fi
      if [ "$a" -gt "$max_act" ]; then max_act="$a"; fi
      if [ "$s" -gt "$max_sleep" ]; then max_sleep="$s"; fi
    fi
    i=$((i + 1))
    sleep "$gap"
  done
  printf 'ok_samples=%s max_app_connections=%s max_active_sessions=%s max_pg_sleep_sessions=%s\n' \
    "$ok" "$max_conn" "$max_act" "$max_sleep" > "$out"
}

# wait_no_pg_sleep <tries 1..30>: polls 'db.sh activity' once a second until it reports pg_sleep_sessions=0.
# Sets SLEEPERS to the last value read. Returns 0 when zero was seen, 1 otherwise.
SLEEPERS=""
wait_no_pg_sleep() {
  local tries="$1" i=0 out deadline
  deadline=$(( $(date +%s) + tries + 10 ))   # overall bound in seconds, so slow 'db.sh activity' calls cannot stretch the wait
  while [ "$i" -lt "$tries" ] && [ "$(date +%s)" -lt "$deadline" ]; do
    out="$(bash "$PROJECT_DIR/scripts/db.sh" activity 2>/dev/null || true)"
    SLEEPERS="$(kv "$out" pg_sleep_sessions)"
    if [ "$SLEEPERS" = "0" ]; then return 0; fi
    i=$((i + 1))
    sleep 1
  done
  return 1
}

# ------------------------------------------------------------------------------------ scenario conveniences

# fixture_reset <stock> [kind]: POST /admin/fixture/reset through scripts/seed.sh.
fixture_reset() {
  if [ "${2:-app}" = "baseline" ]; then
    bash "$PROJECT_DIR/scripts/seed.sh" --stock "$1" --baseline
  else
    bash "$PROJECT_DIR/scripts/seed.sh" --stock "$1"
  fi
}

# cart_put, reserve_as and confirm_as are defined below; warm_up (next) only calls them at run time.

# warm_up <base-url> <stock> [kind]: pays the one-off first-request costs (class loading, JIT, first connections, prepared
# statements) with a throwaway shopper S900 BEFORE a timed or concurrent burst: one cart PUT, one reserve, one confirm, then a
# fixture reset to <stock> so the stock and every table return to the intended state (the reset deletes S900's rows).
# Failures of the warm-up calls themselves are ignored; only a failed reset is reported (return 1).
warm_up() {
  local base="$1" stock="$2" kind="${3:-app}" rid
  cart_put "$base" S900
  reserve_as "$base" S900 "warmup-$(date +%s)"
  rid="$(json_val "$HTTP_BODY" reservationId)"
  if [ -n "$rid" ]; then confirm_as "$base" "$rid"; fi
  fixture_reset "$stock" "$kind" >/dev/null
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

# wait_load_running <base-url> [max seconds]: polls GET /admin/stats once a second until the Hikari pool reports active >= 1,
# i.e. a background load really holds a connection (instead of trusting a fixed sleep). Returns 0 when seen, 1 after the bound.
wait_load_running() {
  local base="$1" limit="${2:-10}" deadline stats act
  deadline=$(( $(date +%s) + limit ))   # an overall deadline: one slow answer cannot stretch the wait
  while [ "$(date +%s)" -lt "$deadline" ]; do
    stats="$(admin_get "$base/admin/stats")"
    act="$(json_num "$stats" active)"
    if is_uint "$act" && [ "$act" -ge 1 ]; then return 0; fi
    sleep 1
  done
  return 1
}

# prop_default <key>: the default of a key in src/main/resources/application.properties, or "unknown".
prop_default() {
  local v=""
  if [ -f "$PROJECT_DIR/src/main/resources/application.properties" ]; then
    v="$(grep -E "^$1=" "$PROJECT_DIR/src/main/resources/application.properties" 2>/dev/null | head -n 1 | cut -d= -f2- || true)"
  fi
  if [ -n "$v" ]; then printf '%s' "$v"; else printf 'unknown'; fi
}

# cart_put <base-url> <shopper>: PUT one PHONE-001 into the cart. Sets HTTP_CODE / HTTP_BODY.
cart_put() {
  http_call -X PUT "$1/carts/$2/items/$SKU" -H 'Content-Type: application/json' --data '{"qty":1}'
}

# reserve_as <base-url> <shopper> <idempotency-key>: POST the checkout. Sets HTTP_CODE / HTTP_BODY / HTTP_TIME.
reserve_as() {
  http_call -X POST "$1/checkout/$2/reserve" -H "Idempotency-Key: $3" --data-binary ''
}

# confirm_as <base-url> <reservation-id>: POST the confirm with the simulated successful payment.
confirm_as() {
  http_call -X POST "$1/reservations/$2/confirm" -H 'Content-Type: application/json' --data '{"paymentMethod":"SIMULATED_OK"}'
}

# db_invariants [schema]: prints the key=value lines of 'db.sh invariants'.
db_invariants() { bash "$PROJECT_DIR/scripts/db.sh" invariants "${1:-phonerush}"; }

# heap-independent helper for the scenarios: ok count of a LoadGenerator output = status_200 (absent key means 0).
load_ok() { kv_or_zero "$1" status_200; }
