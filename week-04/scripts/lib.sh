#!/usr/bin/env bash
# lib.sh - shared helpers for the Week 04 (ParcelPath) scripts and scenarios. SOURCED, never executed directly:
#   . "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"
#
# Written for macOS bash 3.2 (no associative arrays, no mapfile, no ${var,,}; no empty-array expansion under set -u).
# GENERATED / NOT EXECUTED: verify on the Mac (docs/17-VERIFICATION.md, checks C-16, C-17). Nothing here needs sudo or touches
# anything outside the project folder, and no secret is ever stored in a script or placed on a command line: the courier token and
# the TLS keystore password travel through files with mode 600 under .run/, environment variables of the JVM (set inside a subshell,
# never through the argument list of 'env'), keytool's -storepass:file and curl's stdin configuration (-K -) only.
#
# Processes (at most one tracking runtime plus the courier simulator):
#   .run/tracking.pid  .run/courier.pid  .run/mode  .run/port  .run/lab  .run/tls-enabled  .run/grpc  .run/courier-token
# (the flag file is .run/tls-enabled, NOT .run/tls: .run/tls/ is the directory of the keystore, password and certificate)
#   .run/logs/tracking.log  .run/logs/courier.log  .run/results/  .run/tls/{keystore.p12,keystore.pass,parcelpath-localhost.pem}
# (.run/grpc is an addition of this library: true|false, so that health.sh knows whether port 20402 is expected.)
# Ports are fixed: 20401 REST, 20402 gRPC, 20403 TLS, 20404 WebFlux REST, 20405 courier simulator (all 127.0.0.1).

if [ -n "${PARCELPATH_LIB_LOADED:-}" ]; then
  return 0
fi
PARCELPATH_LIB_LOADED=1

LIB_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
PROJECT_DIR="$(cd "$LIB_DIR/.." && pwd)"
RUN_DIR="$PROJECT_DIR/.run"
# Files created from here on (.run/, tokens, passwords, logs, result files) are readable by this user only. This umask also applies
# to the sourcing script and to the programs it starts (Maven output, the JVMs' logs).
umask 077
if [ -d "$RUN_DIR" ] && [ ! -L "$RUN_DIR" ]; then chmod 700 "$RUN_DIR" 2>/dev/null || true; fi

REST_PORT="20401"
GRPC_PORT="20402"
TLS_PORT="20403"
REACTIVE_PORT="20404"
COURIER_PORT="20405"

# Build artefacts (relative to the project root), see GENERATION_BRIEF section 2.
MVC_JAR_REL="backend/tracking-mvc/target/tracking-mvc-1.0.0.jar"
REACTIVE_JAR_REL="backend/tracking-reactive/target/tracking-reactive-1.0.0.jar"
COURIER_CLASSES_REL="backend/courier-sim/target/classes"
COURIER_CLASS_REL="backend/courier-sim/target/classes/com/senior/parcelpath/courier/CourierSimMain.class"
LAB_CLASSES_REL="backend/lab-tools/target/classes"
LAB_CLASS_REL="backend/lab-tools/target/classes/com/senior/parcelpath/lab/Cli.class"
LAB_LIB_REL="backend/lab-tools/target/lib"

TRACKING_PID_FILE="$RUN_DIR/tracking.pid"
COURIER_PID_FILE="$RUN_DIR/courier.pid"
TRACKING_LOG="$RUN_DIR/logs/tracking.log"
COURIER_LOG="$RUN_DIR/logs/courier.log"
COURIER_TOKEN_FILE="$RUN_DIR/courier-token"

PASS_COUNT=0
FAIL_COUNT=0
HTTP_CODE=""
HTTP_BODY=""
HTTP_TIME=""
HTTP_TIME_MS=""
HTTP_HEADERS=""
HTTP_CURL_EXIT=""
COURIER_REUSED="false"
# One tag per sourcing shell (seconds since the epoch followed by the shell's pid), fixed at load time so that two calls of event_id
# made through $(...) with the same arguments print the SAME id. Distinct scenario runs get distinct tags.
RUNTAG="$(date +%s)$$"

# ------------------------------------------------------------------------------------------------ basics

log() { printf '[parcelpath] %s\n' "$*" >&2; }
die() { printf '[parcelpath] ERROR: %s\n' "$*" >&2; exit 1; }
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
# environment always wins over the file. Secrets are never read from it (the courier token and the keystore password are generated).
ENV_KEYS="PARCELPATH_HEAP PARCELPATH_TOMCAT_THREADS"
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

# --------------------------------------------------------------------------------- URLs, mode and requirements

# refresh_urls: sets BASE_URL (REST of the running runtime, port from .run/port, default 20401), TLS_URL, GRPC_TARGET, COURIER_URL,
# RUNTIME_MODE (mvc-platform|mvc-virtual|reactive, or "none" when no .run/mode exists), LAB_ENABLED, TLS_ENABLED and GRPC_ENABLED
# (true|false) from the files start.sh wrote. The files exist only while a runtime is started, so they always win.
refresh_urls() {
  local p m v
  p="$(read_first_line "$RUN_DIR/port")"
  is_port "$p" || p="$REST_PORT"
  BASE_URL="http://127.0.0.1:$p"
  TLS_URL="https://localhost:$TLS_PORT"
  GRPC_TARGET="127.0.0.1:$GRPC_PORT"
  COURIER_URL="http://127.0.0.1:$COURIER_PORT"
  m="$(read_first_line "$RUN_DIR/mode")"
  case "$m" in
    mvc-platform|mvc-virtual|reactive) ;;
    *) m="none" ;;
  esac
  RUNTIME_MODE="$m"
  v="$(read_first_line "$RUN_DIR/lab")"
  if [ "$v" = "true" ]; then LAB_ENABLED="true"; else LAB_ENABLED="false"; fi
  v="$(read_first_line "$RUN_DIR/tls-enabled")"
  if [ "$v" = "true" ]; then TLS_ENABLED="true"; else TLS_ENABLED="false"; fi
  v="$(read_first_line "$RUN_DIR/grpc")"
  if [ "$v" = "true" ]; then GRPC_ENABLED="true"; else GRPC_ENABLED="false"; fi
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

# require_lab: exit 2 (precondition missing) unless a runtime is running with the lab endpoints on.
require_lab() {
  refresh_urls
  if ! tracking_pid >/dev/null 2>&1; then
    echo "precondition failed: no tracking runtime is running. Start one with: bash scripts/start.sh --lab" >&2
    exit 2
  fi
  if [ "$LAB_ENABLED" != "true" ]; then
    echo "precondition failed: the lab endpoints are off. Restart with: bash scripts/start.sh --lab" >&2
    exit 2
  fi
  return 0
}

# require_runtime <MODE...>: exit 2 unless a runtime is running and its mode is one of the arguments.
require_runtime() {
  local m
  refresh_urls
  if ! tracking_pid >/dev/null 2>&1; then
    echo "precondition failed: no tracking runtime is running. Start one with: bash scripts/start.sh --runtime $1 --lab" >&2
    exit 2
  fi
  for m in "$@"; do
    if [ "$RUNTIME_MODE" = "$m" ]; then return 0; fi
  done
  echo "precondition failed: the running mode is '$RUNTIME_MODE', this scenario needs one of: $*. Start it with: bash scripts/start.sh --runtime $1 --lab" >&2
  exit 2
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

# tracking_pid: pid of the running tracking runtime (either jar), or return 1. courier_pid: pid of the courier simulator.
tracking_pid() { live_pid "$TRACKING_PID_FILE" "tracking-mvc-1.0.0.jar" "tracking-reactive-1.0.0.jar"; }
courier_pid() { live_pid "$COURIER_PID_FILE" "CourierSimMain"; }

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

# wait_tcp <port> [seconds]: bounded wait until 127.0.0.1:<port> accepts connections. Returns 1 after the bound.
wait_tcp() {
  local port="$1" limit="${2:-30}" deadline
  deadline=$(( $(date +%s) + limit ))
  while [ "$(date +%s)" -lt "$deadline" ]; do
    if port_in_use "$port"; then return 0; fi
    sleep 0.5
  done
  return 1
}

# _scrub_environment: for use INSIDE a subshell right before 'exec java': unsets every exported variable except PATH, HOME, LANG and
# TMPDIR, so the JVM inherits no SPRING_*, SERVER_*, PARCELPATH_*, PB_*, JAVA_TOOL_OPTIONS, JDK_JAVA_OPTIONS or other ambient setting.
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

# _cp_sep: the Java class path separator of this platform (':' on macOS and Linux, ';' under Git Bash on Windows).
_cp_sep() {
  case "$(uname -s 2>/dev/null || true)" in
    MINGW*|MSYS*|CYGWIN*) printf ';' ;;
    *) printf ':' ;;
  esac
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

# http_call <METHOD> <URL> [extra curl args...]: sets HTTP_CODE (000 on connection failure or TLS refusal), HTTP_BODY, HTTP_TIME,
# HTTP_TIME_MS, HTTP_HEADERS (the response header block, CR removed; with redirects or interim responses the blocks follow each other)
# and HTTP_CURL_EXIT (curl's exit status, 60 = certificate not trusted, 28 = timeout). Always returns 0.
# The default total timeout is 30 s; an extra '--max-time N' wins because curl keeps the last one. Standard input is passed on to
# curl, so a caller can feed '-K -' (see courier_event): http_call POST URL -K - < <(courier_token_config)
http_call() {
  local method="$1" url="$2" raw hdr rc=0
  shift 2
  hdr="$(mktemp "${TMPDIR:-/tmp}/parcelpath-hdr.XXXXXX")" || die "could not create a temporary file"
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

# courier_token_config: prints the curl configuration line that carries the courier token (read from .run/courier-token). Use it ONLY as
# standard input of 'curl -K -' (process substitution), so the token never appears in a process argument list.
courier_token_config() {
  local token
  [ -s "$COURIER_TOKEN_FILE" ] || die "no courier token file ($COURIER_TOKEN_FILE): start the runtime with 'bash scripts/start.sh' first"
  token="$(cat "$COURIER_TOKEN_FILE")"
  printf 'header = "X-Courier-Token: %s"\n' "$token"
}

# wait_ready [seconds]: bounded wait (default 60) until GET /actuator/health of the running runtime answers UP. Returns 1 at once when
# no runtime is started or its JVM died; start.sh records the pid of a subshell that only BECOMES java a moment later (exec), so a live
# recorded pid is accepted for the first 5 seconds even when its command line does not match yet.
wait_ready() {
  local limit="${1:-60}" start deadline body rec
  refresh_urls
  start="$(date +%s)"
  deadline=$((start + limit))
  while [ "$(date +%s)" -lt "$deadline" ]; do
    if ! tracking_pid >/dev/null 2>&1; then
      rec="$(read_first_line "$TRACKING_PID_FILE")"
      if ! is_uint "$rec" || ! kill -0 "$rec" 2>/dev/null || [ $(( $(date +%s) - start )) -ge 5 ]; then return 1; fi
    fi
    body="$(curl -sS --max-time 2 "$BASE_URL/actuator/health" 2>/dev/null || true)"
    if printf '%s' "$body" | grep -Eq '"status" *: *"UP"'; then return 0; fi
    sleep 0.5
  done
  return 1
}

# courier_healthy: true when GET /courier/health of the simulator answers UP.
courier_healthy() {
  local body
  body="$(curl -sS --max-time 2 "http://127.0.0.1:$COURIER_PORT/courier/health" 2>/dev/null || true)"
  printf '%s' "$body" | grep -Eq '"status" *: *"UP"'
}

# wait_courier [seconds]: bounded wait for courier_healthy; returns 1 when the process died or the bound passed.
wait_courier() {
  local limit="${1:-30}" start deadline rec
  start="$(date +%s)"
  deadline=$((start + limit))
  while [ "$(date +%s)" -lt "$deadline" ]; do
    if ! courier_pid >/dev/null 2>&1; then
      rec="$(read_first_line "$COURIER_PID_FILE")"
      if ! is_uint "$rec" || ! kill -0 "$rec" 2>/dev/null || [ $(( $(date +%s) - start )) -ge 5 ]; then return 1; fi
    fi
    if courier_healthy; then return 0; fi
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

# sources_newer_than <artefact>: true when the artefact is missing, or any runtime source (backend/*/src/main) or any pom.xml is newer.
# Tests (src/test) are deliberately NOT compared: they do not end up in a jar or in the lab tools (Week 03 lesson: counting them made
# Maven run again on every call). One module's change can affect every artefact (core is shared), so all modules are compared.
sources_newer_than() {
  local art="$1" d p n
  [ -e "$art" ] || return 0
  for d in "$PROJECT_DIR"/backend/*/src/main; do
    [ -d "$d" ] || continue
    n="$(find "$d" -type f -newer "$art" 2>/dev/null | head -n 1 || true)"
    if [ -n "$n" ]; then return 0; fi
  done
  for p in "$PROJECT_DIR/pom.xml" "$PROJECT_DIR"/backend/*/pom.xml; do
    [ -f "$p" ] || continue
    if [ "$p" -nt "$art" ]; then return 0; fi
  done
  return 1
}

# build_artefacts: prints the artefact files that build.sh must produce and ensure_built checks, one absolute path per line.
build_artefacts() {
  printf '%s\n' "$PROJECT_DIR/$MVC_JAR_REL" "$PROJECT_DIR/$REACTIVE_JAR_REL" "$PROJECT_DIR/$COURIER_CLASS_REL" "$PROJECT_DIR/$LAB_CLASS_REL"
}

# ensure_built: runs scripts/build.sh when an artefact (the two jars, the courier-sim and lab-tools classes, the lab-tools lib folder) is
# missing, or a pom.xml or a source file is newer than it. Call it once BEFORE a timed window: Maven must never run inside a
# measurement. The build output goes to standard error so that callers can capture the standard output of a tool.
ensure_built() {
  local need="false" a jars
  while IFS= read -r a; do
    if [ ! -e "$a" ] || sources_newer_than "$a"; then need="true"; fi
  done < <(build_artefacts)
  jars="$(find "$PROJECT_DIR/$LAB_LIB_REL" -maxdepth 1 -name '*.jar' 2>/dev/null | head -n 1 || true)"
  if [ -z "$jars" ]; then need="true"; fi
  if [ "$need" = "true" ]; then
    log "an artefact is missing or stale: building (needs JDK 21, Maven and, on the first run, internet access)"
    bash "$PROJECT_DIR/scripts/build.sh" 1>&2 || die "build failed; see the Maven output above"
  fi
  while IFS= read -r a; do
    [ -e "$a" ] || die "build did not produce $a"
  done < <(build_artefacts)
  return 0
}

# lab_classpath: the class path of the lab tools (relative to the project root; run_lab changes into the project root first).
lab_classpath() {
  local s
  s="$(_cp_sep)"
  printf '%s' "$LAB_CLASSES_REL$s$LAB_LIB_REL/*"
}

# run_lab <ARGS...>: builds when needed, then runs java -cp "backend/lab-tools/target/classes:backend/lab-tools/target/lib/*"
# com.senior.parcelpath.lab.Cli ARGS from the project root. Standard output is the tool's output (key=value lines, last line result=done);
# the exit status is the tool's.
run_lab() {
  ensure_built
  ( cd "$PROJECT_DIR" && exec java -cp "$(lab_classpath)" com.senior.parcelpath.lab.Cli "$@" )
}

# grpc_call <ARGS...>: run_lab grpc-call --target <127.0.0.1:20402> ARGS (for example --method GetTracking --parcel PP-000001).
grpc_call() {
  refresh_urls
  run_lab grpc-call --target "$GRPC_TARGET" "$@"
}

# -------------------------------------------------------------------------------------- courier simulator

# start_courier [delay ms]: starts the courier simulator in the background (or, when a healthy one already runs, keeps it, sets its
# default delay and zeroes its counters; COURIER_REUSED=true then). Records .run/courier.pid, logs to .run/logs/courier.log.
# Returns 0 when it answers GET /courier/health, 1 otherwise (and stops what it started). Never uses sudo.
start_courier() {
  local delay="${1:-0}" cp
  if ! { is_uint "$delay" && [ "$delay" -le 10000 ]; }; then
    log "ERROR: courier delay must be 0..10000 ms"
    return 1
  fi
  ensure_built
  mkdir -p "$RUN_DIR/logs"
  chmod 700 "$RUN_DIR" "$RUN_DIR/logs" 2>/dev/null || true
  COURIER_REUSED="false"
  if courier_pid >/dev/null 2>&1 && courier_healthy; then
    COURIER_REUSED="true"
    http_call POST "http://127.0.0.1:$COURIER_PORT/courier/config?delayMs=$delay"
    http_call POST "http://127.0.0.1:$COURIER_PORT/courier/stats/reset"
    log "courier simulator already running (pid $(courier_pid)): default delay set to $delay ms, counters reset"
    return 0
  fi
  if courier_pid >/dev/null 2>&1; then
    stop_process "courier simulator (not answering)" "$COURIER_PID_FILE" 10 "CourierSimMain"
  fi
  rm -f "$COURIER_PID_FILE"
  if port_in_use "$COURIER_PORT"; then
    log "ERROR: port $COURIER_PORT is already in use by a process that is not ours (no matching .run/courier.pid):"
    port_owner_hint "$COURIER_PORT"
    return 1
  fi
  cp="$COURIER_CLASSES_REL"
  # Subshell: scrub the environment, then exec the JVM, so $! is the pid of the courier itself. No secret is involved.
  export -n PROJECT_DIR COURIER_LOG COURIER_PORT delay cp   # our own variables must survive the scrub (see start.sh)
  (
    cd "$PROJECT_DIR"
    _scrub_environment
    exec nohup java -cp "$cp" com.senior.parcelpath.courier.CourierSimMain --port "$COURIER_PORT" --delay-ms "$delay" \
      >> "$COURIER_LOG" 2>&1 < /dev/null
  ) &
  echo "$!" > "$COURIER_PID_FILE"
  if wait_courier 30; then
    log "courier simulator ready: http://127.0.0.1:$COURIER_PORT (pid $(read_first_line "$COURIER_PID_FILE"), default delay $delay ms)"
    return 0
  fi
  log "ERROR: the courier simulator did not become ready within 30 seconds (or exited); last log lines:"
  tail -n 30 "$COURIER_LOG" >&2 || true
  stop_process "courier simulator" "$COURIER_PID_FILE" 5 "CourierSimMain"
  return 1
}

# stop_courier: stops the courier simulator (idempotent).
stop_courier() { stop_process "courier simulator" "$COURIER_PID_FILE" 10 "CourierSimMain"; }

# ------------------------------------------------------------------------------- ParcelPath scenario helpers
# None of these prints a secret: the courier token is read from .run/courier-token and sent through curl's stdin configuration only.

# event_id <prefix> <n>: prints a unique event id '<prefix>-<RUNTAG>-<n>' of 8..64 characters from [A-Za-z0-9._-] (the courier event
# id rule). The prefix is sanitised (other characters become '-') and cut to 24 characters; n must be an unsigned integer. RUNTAG is
# fixed per sourcing shell, so the same arguments print the same id within one run and never collide with an earlier run.
event_id() {
  local p="${1:-evt}" n="${2:-0}"
  is_uint "$n" || die "event_id: n must be an unsigned integer, got '$n'"
  p="$(printf '%s' "$p" | tr -c 'A-Za-z0-9._-' '-')"
  p="${p:0:24}"
  [ -n "$p" ] || p="evt"
  printf '%s-%s-%s' "$p" "$RUNTAG" "$n"
}

# courier_event <PARCEL_ID> <JSON_BODY> [extra curl args...]: POST $BASE_URL/api/v1/parcels/<id>/events with the courier token (from
# .run/courier-token, delivered through 'curl -K -' on standard input) and Content-Type application/json (omitted when an extra
# '-H Content-Type: ...' is given, so a test can send another media type). Sets HTTP_* (see http_call). Always returns 0.
courier_event() {
  local parcel="$1" body="$2" a
  local ctype="yes"
  shift 2
  refresh_urls
  # checked here (not inside the process substitution) so that a missing token file stops the scenario with a clear message
  [ -s "$COURIER_TOKEN_FILE" ] || die "no courier token file ($COURIER_TOKEN_FILE): start the runtime with 'bash scripts/start.sh' first"
  for a in "$@"; do
    case "$a" in
      [Cc]ontent-[Tt]ype:*) ctype="no" ;;
    esac
  done
  if [ "$ctype" = "yes" ]; then
    http_call POST "$BASE_URL/api/v1/parcels/$parcel/events" -H 'Content-Type: application/json' --data "$body" -K - "$@" < <(courier_token_config)
  else
    http_call POST "$BASE_URL/api/v1/parcels/$parcel/events" --data "$body" -K - "$@" < <(courier_token_config)
  fi
}

# lab_stat <KEY>: prints the value of KEY (for example courier.cancelled, requests.total, runtime.mode) from
# GET $BASE_URL/lab/stats?format=flat; prints nothing when the request fails or the value is null/absent.
lab_stat() {
  refresh_urls
  http_call GET "$BASE_URL/lab/stats?format=flat"
  if [ "$HTTP_CODE" = "200" ]; then kv "$HTTP_BODY" "$1"; fi
  return 0
}

# lab_stats_reset: POST /lab/stats/reset (counters, ports, thread sets). Dies unless the answer is 200.
lab_stats_reset() {
  refresh_urls
  http_call POST "$BASE_URL/lab/stats/reset"
  if [ "$HTTP_CODE" != "200" ]; then die "lab stats reset failed: HTTP $HTTP_CODE ${HTTP_BODY:-<no body>} (is the runtime running with --lab?)"; fi
  return 0
}

# courier_stat <KEY>: prints the integer KEY of GET $COURIER_URL/courier/stats (requests, completed, aborted, inFlight, maxInFlight,
# defaultDelayMs, lastDeadlineHeaderMs); prints nothing when the simulator does not answer.
courier_stat() {
  refresh_urls
  http_call GET "$COURIER_URL/courier/stats"
  if [ "$HTTP_CODE" = "200" ]; then json_num "$HTTP_BODY" "$1"; fi
  return 0
}

# courier_stats_reset: POST /courier/stats/reset. Dies unless the answer is 200.
courier_stats_reset() {
  refresh_urls
  http_call POST "$COURIER_URL/courier/stats/reset"
  if [ "$HTTP_CODE" != "200" ]; then die "courier stats reset failed: HTTP $HTTP_CODE ${HTTP_BODY:-<no body>}"; fi
  return 0
}

# courier_set_delay <MS>: POST /courier/config?delayMs=MS (0..10000), the default delay of the simulator. Dies unless the answer is 200.
courier_set_delay() {
  local ms="${1:-}"
  is_uint "$ms" && [ "$ms" -le 10000 ] || die "courier_set_delay: MS must be 0..10000, got '$ms'"
  refresh_urls
  http_call POST "$COURIER_URL/courier/config?delayMs=$ms"
  if [ "$HTTP_CODE" != "200" ]; then die "courier delay change failed: HTTP $HTTP_CODE ${HTTP_BODY:-<no body>}"; fi
  return 0
}

# restart_runtime <start.sh flags...>: stop.sh (ignored when nothing runs), then bash scripts/start.sh <flags>, then refresh_urls.
# Returns start.sh's status (a failed start returns 1 instead of exiting, so 'if restart_runtime ...' works). stop.sh also stops the
# courier simulator, so the new start brings up a fresh one with the delay given by --courier-delay-ms (default 0).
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

# restore_default_runtime: the documented default state of every scenario: bash scripts/start.sh --lab (mvc-platform, lab endpoints on,
# courier delay 0). Scenarios that restart the runtime call it from their EXIT trap.
restore_default_runtime() {
  restart_runtime --lab
}
