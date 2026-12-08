#!/usr/bin/env bash
# lib.sh - shared helpers for the Week 05 (PayPlay) scripts and scenarios. SOURCED, never executed directly:
#   . "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"
#
# Written for macOS bash 3.2 (no associative arrays, no mapfile, no ${var,,}; no empty-array expansion under set -u).
# GENERATED / NOT EXECUTED: verify on the Mac (docs/17-VERIFICATION.md, checks C-09, C-10, C-11). Nothing here needs sudo or touches
# anything outside the project folder, and no secret is ever stored in a script or placed on a command line: the webhook secret and the
# admin token travel through files with mode 600 under .run/, environment variables of the JVM (set inside a subshell, never through
# the argument list of 'env'), the lab Cli option --secret-file and curl's stdin configuration (-K -) only.
#
# One application (no courier simulator, no gRPC, no TLS). Files under .run/ (created by start.sh, folder mode 700, files mode 600):
#   app.pid  port  lab (true|false)  engine (refactored|legacy)  routing  providers (comma list)  webhook-secret  admin-token
#   logs/app.log  results/
# The port is fixed: 20501 (127.0.0.1 only).

if [ -n "${PAYPLAY_LIB_LOADED:-}" ]; then
  return 0
fi
PAYPLAY_LIB_LOADED=1

LIB_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
PROJECT_DIR="$(cd "$LIB_DIR/.." && pwd)"
RUN_DIR="$PROJECT_DIR/.run"
# Files created from here on (.run/, secrets, logs, result files) are readable by this user only. This umask also applies to the
# sourcing script and to the programs it starts (Maven output, the JVM's log).
umask 077
if [ -d "$RUN_DIR" ] && [ ! -L "$RUN_DIR" ]; then chmod 700 "$RUN_DIR" 2>/dev/null || true; fi

APP_PORT="20501"

# Build artefacts (relative to the project root), see GENERATION_BRIEF section 5.
JAR_REL="target/payplay.jar"
CLASSES_REL="target/classes"
CLI_CLASS_REL="target/classes/com/senior/payplay/lab/Cli.class"

APP_PID_FILE="$RUN_DIR/app.pid"
APP_LOG="$RUN_DIR/logs/app.log"
WEBHOOK_SECRET_FILE="$RUN_DIR/webhook-secret"
ADMIN_TOKEN_FILE="$RUN_DIR/admin-token"

PASS_COUNT=0
FAIL_COUNT=0
HTTP_CODE=""
HTTP_BODY=""
HTTP_TIME=""
HTTP_TIME_MS=""
HTTP_HEADERS=""
HTTP_CURL_EXIT=""
WEBHOOK_OUT=""
WH_STATUS=""
WH_RESULT=""
WH_REASON=""
WH_BODY=""
# One tag per sourcing shell (seconds since the epoch followed by the shell's pid), fixed at load time so that two calls of idem_key
# made through $(...) with the same arguments print the SAME key. Distinct scenario runs get distinct tags.
RUNTAG="$(date +%s)$$"

# ------------------------------------------------------------------------------------------------ basics

log() { printf '[payplay] %s\n' "$*" >&2; }
die() { printf '[payplay] ERROR: %s\n' "$*" >&2; exit 1; }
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

# usage_of <script>: prints the header comment of a script (everything between the shebang and the first 'set -euo pipefail' line)
# without the leading '# '.
usage_of() {
  awk 'NR > 1 && /^set -euo pipefail/ { exit } NR > 1 { sub(/^# ?/, ""); print }' "$1"
}

# need_val <option> [value...]: the option needs a value that does not look like another option. Call it as: need_val "$@"
need_val() {
  [ "$#" -ge 2 ] && [ "${2#--}" = "$2" ] || die "$1 needs a value"
}

# range_check <name> <value> <min> <max>: dies unless value is an integer within the range.
range_check() {
  is_int "$2" || die "$1 must be an integer"
  { [ "$2" -ge "$3" ] && [ "$2" -le "$4" ]; } || die "$1 must be between $3 and $4"
}

# ------------------------------------------------------------------------------------------------- .env

# Only these keys (the ones documented in env.example) are read from ".env". The file is parsed line by line and NEVER sourced, so it
# cannot execute code. A value must consist of letters, digits, dot, underscore or dash. A variable that is already exported in the
# environment always wins over the file. Secrets are never read from it (the webhook secret and the admin token are generated).
ENV_KEYS="PAYPLAY_HEAP"
# Keys whose value was taken from ".env" (not from the real environment); start.sh prints the source of every setting.
ENV_FROM_FILE=""

# load_env_file: reads the documented keys from .env into the environment (never overriding an exported variable).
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
  return 0
}
load_env_file

# --------------------------------------------------------------------------------- URLs, engine and requirements

# refresh_urls: sets BASE_URL (port from .run/port, default 20501), ENGINE (refactored|legacy, "none" when no runtime is recorded),
# ROUTING (BY_METHOD|FAILOVER|LOWEST_FEE or "none"), PROVIDERS (comma list or "none") and LAB_ENABLED (true|false) from the files
# start.sh wrote. The files exist only while a runtime is started, so they always win. ROUTING is the value at start (set_routing and
# lab_reset keep the file in step with the runtime).
refresh_urls() {
  local p v
  p="$(read_first_line "$RUN_DIR/port")"
  is_port "$p" || p="$APP_PORT"
  BASE_URL="http://127.0.0.1:$p"
  v="$(read_first_line "$RUN_DIR/engine")"
  case "$v" in
    refactored|legacy) ENGINE="$v" ;;
    *) ENGINE="none" ;;
  esac
  v="$(read_first_line "$RUN_DIR/routing")"
  case "$v" in
    BY_METHOD|FAILOVER|LOWEST_FEE) ROUTING="$v" ;;
    *) ROUTING="none" ;;
  esac
  v="$(read_first_line "$RUN_DIR/providers")"
  if [ -n "$v" ]; then PROVIDERS="$v"; else PROVIDERS="none"; fi
  v="$(read_first_line "$RUN_DIR/lab")"
  if [ "$v" = "true" ]; then LAB_ENABLED="true"; else LAB_ENABLED="false"; fi
  return 0
}
refresh_urls

# Requires Java 21 on PATH. Never reads or changes JAVA_HOME (the user's rule: use whatever 'java' and 'mvn' are on PATH).
require_java21() {
  need_cmd java
  local out first major
  out="$(java -version 2>&1 || true)"
  # first line that carries the version (an ambient JAVA_TOOL_OPTIONS makes java print a "Picked up ..." line before it)
  first="$(printf '%s\n' "$out" | grep -m 1 ' version "' || true)"
  major="$(printf '%s\n' "$first" | sed -n 's/.*version "\([0-9][0-9]*\).*/\1/p')"
  if [ -z "$major" ]; then
    die "could not parse 'java -version' output: $first"
  fi
  if [ "$major" != "21" ]; then
    die "Java 21 is required but found major version $major ($first). Select a Java 21 JDK on PATH and retry."
  fi
}

# require_lab: exit 2 (precondition missing) unless the application is running with the lab endpoints on.
require_lab() {
  refresh_urls
  if ! app_pid >/dev/null 2>&1; then
    echo "precondition failed: the application is not running. Start it with: bash scripts/start.sh --lab" >&2
    exit 2
  fi
  if [ "$LAB_ENABLED" != "true" ]; then
    echo "precondition failed: the lab endpoints are off. Restart with: bash scripts/start.sh --lab" >&2
    exit 2
  fi
  return 0
}

# require_engine <refactored|legacy>: exit 2 unless the application is running with that engine.
require_engine() {
  local want="${1:-}"
  refresh_urls
  if ! app_pid >/dev/null 2>&1; then
    echo "precondition failed: the application is not running. Start it with: bash scripts/start.sh --engine $want --lab" >&2
    exit 2
  fi
  if [ "$ENGINE" != "$want" ]; then
    echo "precondition failed: the running engine is '$ENGINE', this scenario needs '$want'. Start it with: bash scripts/start.sh --engine $want --lab" >&2
    exit 2
  fi
  return 0
}

# ---------------------------------------------------------------------------------------------- processes

# _cmd_matches <command line> <pattern...>: true when the command line contains one of the patterns.
_cmd_matches() {
  local cmd="$1" pat
  shift
  for pat in "$@"; do
    case "$cmd" in
      *"$pat"*) return 0 ;;
    esac
  done
  return 1
}

# live_pid <pidfile> <pattern...>: prints the pid and returns 0 when the pid file names a live process whose command line contains one
# of the patterns (guards against a pid reused by an unrelated process after a reboot); returns 1 otherwise.
live_pid() {
  local f="$1" pid cmd
  shift
  [ -f "$f" ] || return 1
  pid="$(sed -n '1p' "$f")"
  is_uint "$pid" || return 1
  kill -0 "$pid" 2>/dev/null || return 1
  cmd="$(ps -p "$pid" -o command= 2>/dev/null || true)"
  _cmd_matches "$cmd" "$@" || return 1
  printf '%s' "$pid"
}

# app_pid: pid of the running application (java -jar target/payplay.jar), or return 1.
app_pid() { live_pid "$APP_PID_FILE" "payplay.jar"; }

# port_in_use <port>: true when something accepts TCP connections on 127.0.0.1:<port> (bash /dev/tcp, no extra tools).
port_in_use() {
  ( exec 3<>"/dev/tcp/127.0.0.1/$1" ) 2>/dev/null
}

# port_owner_hint <port>: prints (stderr) which process listens on the port when lsof exists. Never kills anything.
port_owner_hint() {
  if command -v lsof >/dev/null 2>&1; then
    lsof -nP -iTCP:"$1" -sTCP:LISTEN 2>/dev/null | sed -n '1,3p' >&2 || true
  fi
  return 0
}

# _scrub_environment: for use INSIDE a subshell right before 'exec java': unsets every exported variable except PATH, HOME, LANG and
# TMPDIR, so the JVM inherits no SPRING_*, SERVER_*, PAYPLAY_*, JAVA_TOOL_OPTIONS, JDK_JAVA_OPTIONS or other ambient setting.
# This is 'env -i' without putting anything on a command line (a secret exported afterwards stays out of every argument list).
_scrub_environment() {
  local v
  for v in $(compgen -A export || true); do
    case " PATH HOME LANG TMPDIR " in
      *" $v "*) continue ;;
    esac
    unset "$v" 2>/dev/null || true
  done
  return 0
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

# _signal_tree <SIGNAL> <pid>: sends the signal (TERM, KILL, ...) to <pid> and to all of its descendants, nothing else.
_signal_tree() {
  local sig="$1" root="${2:-}" p
  is_uint "$root" || return 0
  for p in $root $(descendants_of "$root"); do
    kill "-$sig" "$p" 2>/dev/null || true
  done
  return 0
}

# kill_tree <pid>: SIGTERM to <pid> and to all of its descendants (a background 'bash scripts/x.sh' has java and tee below it).
kill_tree() { _signal_tree TERM "${1:-}"; }

# kill_background_jobs [extra pids...]: kill_tree for every background job of THIS shell and for each extra pid given. Tolerates empty
# or already finished pids. Scenarios call it from the cleanup trap inside their { ... } group.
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

# stop_process <label> <pidfile> <wait seconds> <pattern...>: idempotent stop of the process named by the pid file. SIGTERM (graceful),
# a bounded wait, then SIGKILL of that pid tree only. Refuses to signal a pid whose command line does not contain one of the patterns.
# Removes the pid file. Always returns 0.
stop_process() {
  local label="$1" pf="$2" wait_s="$3" pid cmd i=0 limit
  shift 3
  if [ ! -f "$pf" ]; then
    log "$label: not running (no pid file)"
    return 0
  fi
  pid="$(sed -n '1p' "$pf")"
  if ! is_uint "$pid"; then
    rm -f "$pf"
    log "$label: removed an invalid pid file"
    return 0
  fi
  if ! kill -0 "$pid" 2>/dev/null; then
    rm -f "$pf"
    log "$label: not running (stale pid file removed)"
    return 0
  fi
  cmd="$(ps -p "$pid" -o command= 2>/dev/null || true)"
  if ! _cmd_matches "$cmd" "$@"; then
    rm -f "$pf"
    log "$label: pid $pid is not the expected process; refusing to signal it, pid file removed"
    return 0
  fi
  log "$label: stopping pid $pid (SIGTERM)"
  kill -TERM "$pid" 2>/dev/null || true
  limit=$((wait_s * 2))
  while [ "$i" -lt "$limit" ]; do
    kill -0 "$pid" 2>/dev/null || break
    i=$((i + 1))
    sleep 0.5
  done
  if kill -0 "$pid" 2>/dev/null; then
    log "$label: still running after $wait_s s: SIGKILL of its process tree"
    _signal_tree KILL "$pid"
    i=0
    while [ "$i" -lt 10 ] && kill -0 "$pid" 2>/dev/null; do
      i=$((i + 1))
      sleep 0.5
    done
  fi
  rm -f "$pf"
  log "$label: stopped"
  return 0
}

# ------------------------------------------------------------------------------------------------ HTTP

# http_status <url> [max seconds]: prints the HTTP status code, or 000 when the connection fails.
http_status() {
  curl -sS -o /dev/null -w '%{http_code}' --max-time "${2:-10}" "$1" 2>/dev/null || true
}

# api_get <url>: prints the body of a GET; fails (non-zero) on an HTTP error or a connection failure.
api_get() { curl -fsS --max-time 20 "$1"; }

# _http_parse <raw>: raw is "<body>\n<code> <time_total>" as produced by curl -w '\n%{http_code} %{time_total}'.
# Sets HTTP_CODE, HTTP_BODY, HTTP_TIME (seconds, as curl prints it) and HTTP_TIME_MS (integer milliseconds).
_http_parse() {
  local raw="$1" last
  if [ -z "$raw" ]; then
    HTTP_CODE="000"; HTTP_BODY=""; HTTP_TIME="0"; HTTP_TIME_MS="0"
    return 0
  fi
  last="${raw##*$'\n'}"
  HTTP_CODE="${last%% *}"
  HTTP_TIME="${last#* }"
  if [ "$last" = "$raw" ]; then HTTP_BODY=""; else HTTP_BODY="${raw%$'\n'*}"; fi
  if is_num "$HTTP_TIME"; then
    HTTP_TIME_MS="$(awk -v t="$HTTP_TIME" 'BEGIN { printf "%d", t * 1000 + 0.5 }')"
  else
    HTTP_TIME_MS="0"
  fi
  return 0
}

# http_call <METHOD> <URL> [extra curl args...]: sets HTTP_CODE (000 on connection failure), HTTP_BODY, HTTP_TIME, HTTP_TIME_MS,
# HTTP_HEADERS (the response header block, CR removed; with redirects or interim responses the blocks follow each other) and
# HTTP_CURL_EXIT (curl's exit status, 28 = timeout). Always returns 0.
# The default total timeout is 30 s; an extra '--max-time N' wins because curl keeps the last one. Standard input is passed on to
# curl, so a caller can feed '-K -' (see admin_reconcile): http_call POST URL -K - < <(admin_token_config)
http_call() {
  local method="$1" url="$2" raw hdr rc=0
  shift 2
  hdr="$(mktemp "${TMPDIR:-/tmp}/payplay-hdr.XXXXXX")" || die "could not create a temporary file"
  if [ "$method" = "HEAD" ]; then
    # -I would print the headers on standard output: discard them there (-D keeps them in the header file).
    raw="$(curl -sS --max-time 30 -I -o /dev/null -D "$hdr" -w '\n%{http_code} %{time_total}' "$url" "$@" 2>/dev/null)" || rc=$?
  else
    raw="$(curl -sS --max-time 30 -X "$method" -D "$hdr" -w '\n%{http_code} %{time_total}' "$url" "$@" 2>/dev/null)" || rc=$?
  fi
  HTTP_HEADERS="$(tr -d '\r' < "$hdr" 2>/dev/null || true)"
  rm -f "$hdr"
  HTTP_CURL_EXIT="$rc"
  _http_parse "$raw"
  return 0
}

# http_header <NAME>: prints the value of a header of the last http_call (case-insensitive, last occurrence), empty when absent.
http_header() {
  awk -v n="$(printf '%s' "$1" | tr 'A-Z' 'a-z')" '
    { k = $0; sub(/:.*/, "", k); if (tolower(k) == n) { v = $0; sub(/^[^:]*:[ \t]*/, "", v); last = v } }
    END { print last }' <<<"$HTTP_HEADERS"
}

# admin_token_config: prints the curl configuration line that carries the admin token (read from .run/admin-token). Use it ONLY as
# standard input of 'curl -K -' (process substitution), so the token never appears in a process argument list.
admin_token_config() {
  local token
  [ -s "$ADMIN_TOKEN_FILE" ] || die "no admin token file ($ADMIN_TOKEN_FILE): start the application with 'bash scripts/start.sh' first"
  token="$(cat "$ADMIN_TOKEN_FILE")"
  printf 'header = "X-Admin-Token: %s"\n' "$token"
}

# wait_ready [seconds]: bounded wait (default 60) until GET /actuator/health of the running application answers UP. Returns 1 at once
# when no application is started or its JVM died; start.sh records the pid of a subshell that only BECOMES java a moment later (exec),
# so a live recorded pid is accepted for the first 5 seconds even when its command line does not match yet.
wait_ready() {
  local limit="${1:-60}" start deadline body rec
  refresh_urls
  start="$(date +%s)"
  deadline=$((start + limit))
  while [ "$(date +%s)" -lt "$deadline" ]; do
    if ! app_pid >/dev/null 2>&1; then
      rec="$(read_first_line "$APP_PID_FILE")"
      if ! is_uint "$rec" || ! kill -0 "$rec" 2>/dev/null || [ $(( $(date +%s) - start )) -ge 5 ]; then return 1; fi
    fi
    body="$(curl -sS --max-time 2 "$BASE_URL/actuator/health" 2>/dev/null || true)"
    if printf '%s' "$body" | grep -Eq '"status" *: *"UP"'; then return 0; fi
    sleep 0.5
  done
  return 1
}

# ------------------------------------------------------------------------------------------ extraction

# json_num <json> <field>: the first integer value of "field":<number>, empty when absent.
json_num() {
  awk -v k="\"$2\":" '{
    i = index($0, k)
    if (i > 0) {
      s = substr($0, i + length(k))
      sub(/^[ \t]+/, "", s)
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

# kv <text> <key>: the value of the first "key=value" token (space or newline separated), empty when absent.
kv() {
  awk -v k="$2" '{
    n = length(k) + 1
    for (i = 1; i <= NF; i++) {
      if (substr($i, 1, n) == k "=") { print substr($i, n + 1); exit }
    }
  }' <<<"$1"
}

# kv_or_zero <text> <key>: like kv, but prints 0 when the key is absent.
kv_or_zero() {
  local v
  v="$(kv "$1" "$2")"
  if [ -z "$v" ]; then v="0"; fi
  printf '%s' "$v"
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

# skip_scenario <reason>: prints the reason and scenario_result=SKIPPED assertions=0 failed=0, then exits the scenario with status 0.
skip_scenario() {
  printf 'SKIPPED  %s\n' "$*"
  printf '\nscenario_result=SKIPPED assertions=0 failed=0\n'
  exit 0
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

# sources_newer_than <artefact>: true when the artefact is missing, or any runtime source (src/main) or pom.xml is newer.
# Tests (src/test) are deliberately NOT compared: they do not end up in the jar or in the lab tools (Week 03 lesson: counting them made
# Maven run again on every call).
sources_newer_than() {
  local art="$1" n
  [ -e "$art" ] || return 0
  if [ -d "$PROJECT_DIR/src/main" ]; then
    n="$(find "$PROJECT_DIR/src/main" -type f -newer "$art" 2>/dev/null | head -n 1 || true)"
    if [ -n "$n" ]; then return 0; fi
  fi
  if [ -f "$PROJECT_DIR/pom.xml" ] && [ "$PROJECT_DIR/pom.xml" -nt "$art" ]; then return 0; fi
  return 1
}

# build_artefacts: prints the files that build.sh must produce and ensure_built checks, one absolute path per line.
build_artefacts() {
  printf '%s\n' "$PROJECT_DIR/$JAR_REL" "$PROJECT_DIR/$CLI_CLASS_REL"
}

# ensure_built: runs scripts/build.sh when an artefact (the jar, the lab Cli class) is missing, or a pom.xml or a source file is newer
# than it. Call it once BEFORE a timed window: Maven must never run inside a measurement. The build output goes to standard error so
# that callers can capture the standard output of a tool.
ensure_built() {
  local need="false" a
  while IFS= read -r a; do
    if [ ! -e "$a" ] || sources_newer_than "$a"; then need="true"; fi
  done < <(build_artefacts)
  if [ "$need" = "true" ]; then
    log "an artefact is missing or stale: building (needs JDK 21, Maven and, on the first run, internet access)"
    bash "$PROJECT_DIR/scripts/build.sh" 1>&2 || die "build failed; see the Maven output above"
  fi
  while IFS= read -r a; do
    [ -e "$a" ] || die "build did not produce $a"
  done < <(build_artefacts)
  return 0
}

# run_tool <ARGS...>: builds when needed, then runs  java -cp target/classes com.senior.payplay.lab.Cli ARGS  from the project root
# (the same as: bash scripts/tool.sh ARGS). Standard output is the tool's output (key=value lines, last line result=done); the exit
# status is the tool's (0 ok, 2 usage error, 3 a request could not be made). The Cli uses JDK classes only: no class path beyond classes.
run_tool() {
  need_cmd java
  ensure_built
  ( cd "$PROJECT_DIR" && exec java -cp "$CLASSES_REL" com.senior.payplay.lab.Cli "$@" )
}

# ------------------------------------------------------------------------------------ PayPlay scenario helpers
# None of these prints a secret: the admin token is read from .run/admin-token and sent through curl's stdin configuration only; the
# webhook secret is read by the Cli from .run/webhook-secret (--secret-file) and never leaves that process.

# idem_key <prefix> <n>: prints a unique idempotency key '<prefix>-<RUNTAG>-<n>' of 8..64 characters from [A-Za-z0-9._-]. The prefix is
# sanitised (other characters become '-') and cut to 20 characters; n must be an unsigned integer. RUNTAG is fixed per sourcing
# shell, so the same arguments print the same key within one run and never collide with an earlier run (the application keeps keys
# until it restarts).
idem_key() {
  local p="${1:-key}" n="${2:-0}" k
  is_uint "$n" || die "idem_key: n must be an unsigned integer, got '$n'"
  p="$(printf '%s' "$p" | tr -c 'A-Za-z0-9._-' '-')"
  p="${p:0:20}"
  [ -n "$p" ] || p="key"
  k="$p-$RUNTAG-$n"
  { [ "${#k}" -ge 8 ] && [ "${#k}" -le 64 ]; } || die "idem_key: the key '$k' is not 8..64 characters"
  printf '%s' "$k"
}

# _json_safe <name> <value>: dies when the value cannot be placed inside a JSON string without escaping (quote, backslash, control
# character). The helpers build their bodies by hand; scenarios that need a hostile body write it themselves.
_json_safe() {
  case "$2" in
    *'"'*|*'\'*|*[[:cntrl:]]*) die "$1 contains a character that needs JSON escaping; build that body by hand" ;;
  esac
  return 0
}

# _id_safe <name> <value>: dies unless the value is made of [A-Za-z0-9._-] only (ids and keys that go into a URL or a header).
_id_safe() {
  case "$2" in
    ''|*[!A-Za-z0-9._-]*) die "$1 must consist of letters, digits, dot, underscore and dash only" ;;
  esac
  return 0
}

# pay_json <ORDER> <AMOUNT> <METHOD> <INSTRUMENT> [PROVIDER]: prints the JSON body of POST /api/v1/payments (currency INR; the
# "provider" property only when PROVIDER is given). AMOUNT must be an integer (minor units).
pay_json() {
  local order="${1:-}" amount="${2:-}" method="${3:-}" instrument="${4:-}" provider="${5:-}"
  is_int "$amount" || die "pay_json: AMOUNT must be an integer, got '$amount'"
  _json_safe order "$order"; _json_safe method "$method"; _json_safe instrument "$instrument"; _json_safe provider "$provider"
  if [ -n "$provider" ]; then
    printf '{"orderId":"%s","amount":%s,"currency":"INR","method":"%s","instrument":"%s","provider":"%s"}' \
      "$order" "$amount" "$method" "$instrument" "$provider"
  else
    printf '{"orderId":"%s","amount":%s,"currency":"INR","method":"%s","instrument":"%s"}' "$order" "$amount" "$method" "$instrument"
  fi
}

# _has_content_type <args...>: true when one of the curl arguments is a Content-Type header (then the helper does not add its own, so a
# scenario can send another media type: curl would otherwise send both headers).
_has_content_type() {
  local a
  for a in "$@"; do
    case "$a" in
      [Cc]ontent-[Tt]ype:*) return 0 ;;
    esac
  done
  return 1
}

# pay <KEY> <BODY> [extra curl args...]: POST $BASE_URL/api/v1/payments with Idempotency-Key KEY and Content-Type application/json
# (omitted when an extra '-H Content-Type: ...' is given). The body is sent with --data-raw, so a body that starts with '@' is not a
# file name. Extra args are curl options (for example '--max-time 60' or '-H X-Request-Id: abc'). For the waitMs query parameter use
# pay_wait. Sets HTTP_* (see http_call). Always returns 0.
pay() {
  local key="$1" body="$2"
  shift 2
  refresh_urls
  if _has_content_type "$@"; then
    http_call POST "$BASE_URL/api/v1/payments" -H "Idempotency-Key: $key" --data-raw "$body" "$@"
  else
    http_call POST "$BASE_URL/api/v1/payments" -H "Idempotency-Key: $key" -H 'Content-Type: application/json' --data-raw "$body" "$@"
  fi
  return 0
}

# pay_wait <KEY> <BODY> <WAIT_MS> [extra curl args...]: like pay, with the query parameter waitMs=WAIT_MS (the request waits for a
# final status; at most that long). The curl time limit is http_call's default of 30 s, which covers waitMs <= 5000.
pay_wait() {
  local key="$1" body="$2" wait_ms="$3"
  shift 3
  is_uint "$wait_ms" || die "pay_wait: WAIT_MS must be an unsigned integer, got '$wait_ms'"
  refresh_urls
  if _has_content_type "$@"; then
    http_call POST "$BASE_URL/api/v1/payments?waitMs=$wait_ms" -H "Idempotency-Key: $key" --data-raw "$body" "$@"
  else
    http_call POST "$BASE_URL/api/v1/payments?waitMs=$wait_ms" -H "Idempotency-Key: $key" -H 'Content-Type: application/json' --data-raw "$body" "$@"
  fi
  return 0
}

# refund_pay <PAYMENT_ID> <KEY> <AMOUNT> <REASON> [extra curl args...]: POST /api/v1/payments/<id>/refunds with Idempotency-Key KEY
# and the body {"amount":AMOUNT,"reason":"REASON"}. AMOUNT must be an integer; REASON must not contain a quote or a backslash.
refund_pay() {
  local pid="$1" key="$2" amount="$3" reason="$4"
  shift 4
  is_int "$amount" || die "refund_pay: AMOUNT must be an integer, got '$amount'"
  _id_safe payment_id "$pid"
  _json_safe reason "$reason"
  refresh_urls
  if _has_content_type "$@"; then
    http_call POST "$BASE_URL/api/v1/payments/$pid/refunds" -H "Idempotency-Key: $key" \
      --data-raw "$(printf '{"amount":%s,"reason":"%s"}' "$amount" "$reason")" "$@"
  else
    http_call POST "$BASE_URL/api/v1/payments/$pid/refunds" -H "Idempotency-Key: $key" -H 'Content-Type: application/json' \
      --data-raw "$(printf '{"amount":%s,"reason":"%s"}' "$amount" "$reason")" "$@"
  fi
  return 0
}

# admin_reconcile [extra curl args...]: POST /api/v1/admin/reconcile with the admin token from .run/admin-token, delivered through
# 'curl -K -' on standard input (never on a command line). The request carries 'Content-Type: application/json' and an empty body
# (Content-Length: 0), because the body-limit filter requires both on every POST. Sets HTTP_*; the body is the ReconcileReport.
admin_reconcile() {
  refresh_urls
  # checked here (not inside the process substitution) so that a missing token file stops the scenario with a clear message
  [ -s "$ADMIN_TOKEN_FILE" ] || die "no admin token file ($ADMIN_TOKEN_FILE): start the application with 'bash scripts/start.sh' first"
  http_call POST "$BASE_URL/api/v1/admin/reconcile" -H 'Content-Type: application/json' --data-raw '' -K - "$@" < <(admin_token_config)
  return 0
}

# admin_reconcile_anon: the same request WITHOUT the token (for the 401 check). Sets HTTP_*.
admin_reconcile_anon() {
  refresh_urls
  http_call POST "$BASE_URL/api/v1/admin/reconcile" -H 'Content-Type: application/json' --data-raw ''
  return 0
}

# webhook_post <PROVIDER> <MERCHANT_REF> <EVENT> <EVENT_ID> [bad]: sends a simulated provider callback through the lab Cli
#   run_tool webhook --base URL --provider P --merchant-ref R --event E --event-id ID --secret-file .run/webhook-secret
# so the HMAC is computed inside the Cli and the secret is on no command line (--secret-file names a file). With the fifth argument
# 'bad' (or '--bad-signature') the Cli sends a wrong signature instead (--bad-signature). Sets WEBHOOK_OUT (the Cli output) and
# WH_STATUS, WH_RESULT, WH_REASON, WH_BODY (its keys http_status, result, reason, body), and mirrors them into HTTP_CODE and HTTP_BODY
# (HTTP_CODE is 000 when the Cli could not make the request). Always returns 0.
webhook_post() {
  local provider="$1" ref="$2" event="$3" eid="$4" mode="${5:-}" rc=0 out
  _id_safe provider "$provider"
  _id_safe merchant_ref "$ref"
  _id_safe event "$event"
  _id_safe event_id "$eid"
  refresh_urls
  [ -s "$WEBHOOK_SECRET_FILE" ] || die "no webhook secret file ($WEBHOOK_SECRET_FILE): start the application with 'bash scripts/start.sh' first"
  case "$mode" in
    bad|--bad-signature)
      out="$(run_tool webhook --base "$BASE_URL" --provider "$provider" --merchant-ref "$ref" --event "$event" --event-id "$eid" --bad-signature)" || rc=$?
      ;;
    '')
      out="$(run_tool webhook --base "$BASE_URL" --provider "$provider" --merchant-ref "$ref" --event "$event" --event-id "$eid" \
        --secret-file ".run/webhook-secret")" || rc=$?
      ;;
    *) die "webhook_post: the fifth argument must be 'bad' or absent" ;;
  esac
  WEBHOOK_OUT="$out"
  WH_STATUS="$(kv "$out" http_status)"
  WH_RESULT="$(kv "$out" result)"
  WH_REASON="$(kv "$out" reason)"
  WH_BODY="$(kv "$out" body)"
  # the Cli reports http_status whenever a response arrived, whatever its exit status; without it no request was made (exit 3, usage 2)
  if is_uint "$WH_STATUS"; then HTTP_CODE="$WH_STATUS"; else HTTP_CODE="000"; fi
  HTTP_BODY="$WH_BODY"
  return 0
}

# lab_reset: POST /lab/reset (payments, idempotency entries, vendor ledgers and modes, metrics, listeners, routing BY_METHOD).
# Dies unless the answer is 200 (is the application running with --lab?). Keeps .run/routing in step.
lab_reset() {
  refresh_urls
  http_call POST "$BASE_URL/lab/reset"
  if [ "$HTTP_CODE" != "200" ]; then die "lab reset failed: HTTP $HTTP_CODE ${HTTP_BODY:-<no body>} (is the application running with --lab?)"; fi
  if [ -d "$RUN_DIR" ]; then printf 'BY_METHOD\n' > "$RUN_DIR/routing"; fi
  return 0
}

# lab_stat <KEY>: prints the value of KEY (for example bus.listenerFailures, payments.total, requests.total) from
# GET $BASE_URL/lab/stats?format=flat; prints nothing when the request fails or the value is absent.
lab_stat() {
  refresh_urls
  http_call GET "$BASE_URL/lab/stats?format=flat"
  if [ "$HTTP_CODE" = "200" ]; then kv "$HTTP_BODY" "$1"; fi
  return 0
}

# vendor_stat <NAME> <FIELD>: prints FIELD (charges, chargedTotal, uniqueMerchantRefs, refunds, refundedTotal, mode, delayMs) of the
# vendor NAME (cardco, upinet, walletly, zenpay) from GET /lab/vendors; prints nothing when the request fails or the vendor is
# not listed. The snapshots are flat objects, so the body is cut at every '}' and the piece that names the vendor is read.
vendor_stat() {
  local name="${1:-}" field="${2:-}" piece
  case "$name" in
    ''|*[!a-z]*) die "vendor_stat: NAME must be lower-case letters, got '$name'" ;;
  esac
  _id_safe field "$field"
  refresh_urls
  http_call GET "$BASE_URL/lab/vendors"
  if [ "$HTTP_CODE" = "200" ]; then
    piece="$(awk -v n="\"name\":\"$name\"" 'BEGIN { RS = "}" } index($0, n) > 0 { print; exit }' <<<"$HTTP_BODY")"
    if [ -n "$piece" ]; then json_val "$piece" "$field"; fi
  fi
  return 0
}

# vendor_mode <NAME> <UP|DOWN|SLOW> [DELAY_MS]: POST /lab/vendors/<name>/mode?mode=MODE[&delayMs=N]. Dies unless the answer is 200.
vendor_mode() {
  local name="${1:-}" mode="${2:-}" delay="${3:-}" q
  case "$name" in
    ''|*[!a-z]*) die "vendor_mode: NAME must be lower-case letters, got '$name'" ;;
  esac
  case "$mode" in
    UP|DOWN|SLOW) ;;
    *) die "vendor_mode: MODE must be UP, DOWN or SLOW, got '$mode'" ;;
  esac
  q="mode=$mode"
  if [ -n "$delay" ]; then
    is_uint "$delay" || die "vendor_mode: DELAY_MS must be an unsigned integer, got '$delay'"
    q="$q&delayMs=$delay"
  fi
  refresh_urls
  http_call POST "$BASE_URL/lab/vendors/$name/mode?$q"
  if [ "$HTTP_CODE" != "200" ]; then die "vendor mode change failed: HTTP $HTTP_CODE ${HTTP_BODY:-<no body>}"; fi
  return 0
}

# set_routing <BY_METHOD|FAILOVER|LOWEST_FEE>: POST /lab/config?routing=MODE. Dies unless the answer is 200. Keeps .run/routing in step.
set_routing() {
  local mode="${1:-}"
  case "$mode" in
    BY_METHOD|FAILOVER|LOWEST_FEE) ;;
    *) die "set_routing: MODE must be BY_METHOD, FAILOVER or LOWEST_FEE, got '$mode'" ;;
  esac
  refresh_urls
  http_call POST "$BASE_URL/lab/config?routing=$mode"
  if [ "$HTTP_CODE" != "200" ]; then die "routing change failed: HTTP $HTTP_CODE ${HTTP_BODY:-<no body>}"; fi
  if [ -d "$RUN_DIR" ]; then printf '%s\n' "$mode" > "$RUN_DIR/routing"; fi
  return 0
}

# restart_runtime <start.sh flags...>: stop.sh (ignored when nothing runs), then bash scripts/start.sh <flags>, then refresh_urls.
# Returns start.sh's status (a failed start returns 1 instead of exiting, so 'if restart_runtime ...' works).
restart_runtime() {
  bash "$PROJECT_DIR/scripts/stop.sh" >/dev/null 2>&1 || true
  if ! bash "$PROJECT_DIR/scripts/start.sh" "$@"; then
    log "start.sh failed (flags: $*)"
    refresh_urls
    return 1
  fi
  refresh_urls
  return 0
}

# restore_default_runtime: the documented default state of every scenario: bash scripts/start.sh --lab (refactored engine, BY_METHOD,
# cardco,upinet,walletly, lab endpoints on). Scenarios that restart the application call it from their EXIT trap.
restore_default_runtime() {
  restart_runtime --lab
}
