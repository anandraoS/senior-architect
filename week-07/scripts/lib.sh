#!/usr/bin/env bash
# lib.sh - shared helpers for the Week 07 (OrderTown modular shop) scripts and scenarios. SOURCED, never executed directly:
#   . "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"
#
# Written for macOS bash 3.2 (no associative arrays, no mapfile, no ${var,,}; no empty-array expansion under set -u).
# GENERATED / NOT EXECUTED: verify on the Mac (docs/17-VERIFICATION.md). Nothing here needs sudo or touches anything outside the
# project folder. There is NO database, NO container, NO password and NO token in this week: nothing secret is read, stored, passed
# on a command line or printed by any script.
#
# Three independent applications, all on 127.0.0.1 (cleartext HTTP, no authentication, lab only):
#   modular     apps/modular              jar ordertown-modular.jar          port 20701
#   baseline    apps/baseline             jar ordertown-baseline.jar         port 20702
#   fulfilment  apps/fulfilment-service   jar fulfilment-service.jar         port 20703
# Files under .run/ (folder mode 700, files mode 600):
#   <app>.pid  <app>.log  <app>.lab  <app>.mode  results/
#
# Function index (every function is documented where it is defined):
#   basics        log die note need_cmd require_cmd is_int is_uint is_port is_num read_first_line usage_of need_val
#   .env          load_env_file require_java21
#   apps          is_app port_of url_of app_dir_of jar_name_of jar_rel apps_of app_pid running_apps
#   processes     port_in_use port_owner_hint _scrub_environment descendants_of kill_tree kill_background_jobs stop_process live_pid
#   HTTP          http_status http_call http_header api place_order std_order
#   extraction    json_num json_val kv kv_or_zero
#   assertions    pass fail assert_eq assert_ne assert_ge assert_le assert_contains assert_not_contains assert_status
#                 finish_assertions skip_scenario
#   results       result_file
#   build         sources_newer_than ensure_built run_tool
#   scenario      lab_reset lab_fail lab_mode app_up require_app start_app stop_app restore_default_runtime wait_ready

if [ -n "${ORDERTOWN_LIB_LOADED:-}" ]; then
  return 0
fi
ORDERTOWN_LIB_LOADED=1

LIB_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
PROJECT_DIR="$(cd "$LIB_DIR/.." && pwd)"
RUN_DIR="$PROJECT_DIR/.run"
# Everything created from here on (.run/, logs, result files) is readable by this user only. The umask also applies to the sourcing
# script and to the programs it starts (Maven output, the JVMs' logs).
umask 077
if [ -d "$RUN_DIR" ] && [ ! -L "$RUN_DIR" ]; then chmod 700 "$RUN_DIR" 2>/dev/null || true; fi

# The application names. Scenarios and scripts use exactly these three.
APPS="modular baseline fulfilment"

PASS_COUNT=0
FAIL_COUNT=0
HTTP_CODE=""
HTTP_BODY=""
HTTP_TIME=""
HTTP_TIME_MS=""
HTTP_HEADERS=""
HTTP_CURL_EXIT=""

# ------------------------------------------------------------------------------------------------ basics

# log <text...>: one line "[ordertown] text" on standard error (progress and hints; standard output stays clean for results).
log() { printf '[ordertown] %s\n' "$*" >&2; }

# die <text...>: prints "[ordertown] ERROR: text" on standard error and exits the running script (or subshell) with status 1.
die() { printf '[ordertown] ERROR: %s\n' "$*" >&2; exit 1; }

# note <text...>: one "NOTE  text" line on standard output (scenario narration, not an assertion).
note() { printf 'NOTE  %s\n' "$*"; }

# need_cmd <command>: dies (status 1) unless the command exists on PATH. For scripts; scenarios use require_cmd (status 2).
need_cmd() { command -v "$1" >/dev/null 2>&1 || die "required command not found: $1"; }

# require_cmd <command>: exit 2 (precondition missing) with one explanatory line unless the command exists on PATH. In a scenario
# call it directly (never inside $(...), where exit would only end the subshell).
require_cmd() {
  if ! command -v "$1" >/dev/null 2>&1; then
    echo "precondition failed: required command not found on PATH: $1" >&2
    exit 2
  fi
  return 0
}

# is_int <text>: strict signed integer, only -?[0-9]+ and at most 18 characters (so test(1) can never overflow).
is_int() {
  case "${1:-}" in
    ''|-|*[!0-9-]*|?*-*) return 1 ;;
  esac
  [ "${#1}" -le 18 ]
}

# is_uint <text>: strict unsigned integer, at most 18 characters.
is_uint() {
  case "${1:-}" in
    ''|*[!0-9]*) return 1 ;;
  esac
  [ "${#1}" -le 18 ]
}

# is_port <text>: TCP port 1024..65535.
is_port() {
  is_uint "${1:-}" || return 1
  [ "$1" -ge 1024 ] && [ "$1" -le 65535 ]
}

# is_num <text>: plain decimal number (optional sign and fraction).
is_num() {
  printf '%s' "${1:-}" | grep -Eq '^-?[0-9]+(\.[0-9]+)?$'
}

# read_first_line <file>: prints the first line of the file; prints nothing when the file is missing.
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

# ------------------------------------------------------------------------------------------------- .env

# Only these keys (the ones documented in env.example) are read from ".env". The file is parsed line by line and NEVER sourced, so it
# cannot execute code. A value must consist of letters, digits, dot, underscore or dash. A variable that is already exported in the
# environment always wins over the file. There is no secret in this week and none is ever read from it.
ENV_KEYS="OT_HEAP"
# Keys whose value was taken from ".env" (not from the real environment); start.sh prints the source of every setting.
ENV_FROM_FILE=""

# load_env_file: reads the documented keys from .env into the environment (never overriding an exported variable). Runs at load time.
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

# require_java21: dies unless the 'java' on PATH is Java 21. Never reads or changes JAVA_HOME.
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

# ---------------------------------------------------------------------------------------------------- apps

# is_app <name>: true for modular, baseline or fulfilment.
is_app() {
  case "${1:-}" in
    modular|baseline|fulfilment) return 0 ;;
  esac
  return 1
}

# port_of <app>: prints 20701 (modular), 20702 (baseline) or 20703 (fulfilment); dies for an unknown name.
port_of() {
  case "${1:-}" in
    modular) printf '20701' ;;
    baseline) printf '20702' ;;
    fulfilment) printf '20703' ;;
    *) die "unknown app '${1:-}' (expected one of: $APPS)" ;;
  esac
}

# url_of <app>: prints http://127.0.0.1:<port>
url_of() { printf 'http://127.0.0.1:%s' "$(port_of "${1:-}")"; }

# app_dir_of <app>: the Maven project directory relative to the project root (the fulfilment app lives in apps/fulfilment-service).
app_dir_of() {
  case "${1:-}" in
    modular) printf 'apps/modular' ;;
    baseline) printf 'apps/baseline' ;;
    fulfilment) printf 'apps/fulfilment-service' ;;
    *) die "unknown app '${1:-}' (expected one of: $APPS)" ;;
  esac
}

# jar_name_of <app>: the file name of the repackaged jar (ordertown-modular.jar, ordertown-baseline.jar, fulfilment-service.jar).
# It is also the pattern that identifies our own process in a command line.
jar_name_of() {
  case "${1:-}" in
    modular) printf 'ordertown-modular.jar' ;;
    baseline) printf 'ordertown-baseline.jar' ;;
    fulfilment) printf 'fulfilment-service.jar' ;;
    *) die "unknown app '${1:-}' (expected one of: $APPS)" ;;
  esac
}

# jar_rel <app>: the repackaged jar, relative to the project root (apps/<dir>/target/<jar>).
jar_rel() { printf '%s/target/%s' "$(app_dir_of "$1")" "$(jar_name_of "$1")"; }

# apps_of <selector>: prints the apps a script argument selects: 'all' (or empty) means every app, a name means that one; dies otherwise.
apps_of() {
  case "${1:-all}" in
    all|'') printf '%s' "$APPS" ;;
    modular|baseline|fulfilment) printf '%s' "$1" ;;
    *) die "unknown app '$1' (expected one of: $APPS all)" ;;
  esac
}

# --------------------------------------------------------------------------------------------- processes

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

# app_pid <app>: pid of the running application (java -jar <jar>), or return 1.
app_pid() { live_pid "$RUN_DIR/$1.pid" "$(jar_name_of "$1")"; }

# running_apps: prints the apps that have a pid file (started by start.sh), space separated.
running_apps() {
  local a out=""
  for a in $APPS; do
    if [ -f "$RUN_DIR/$a.pid" ]; then out="$out $a"; fi
  done
  printf '%s' "${out# }"
}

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
# TMPDIR, so the JVM inherits no SPRING_*, SERVER_*, ORDERTOWN_*, FULFILMENT_*, OT_*, JAVA_TOOL_OPTIONS, JDK_JAVA_OPTIONS or other
# ambient setting. This is 'env -i' without putting anything on a command line.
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
  curl -sS -g -o /dev/null -w '%{http_code}' --max-time "${2:-10}" "$1" 2>/dev/null || true
}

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
# HTTP_HEADERS (the response header block, CR removed) and HTTP_CURL_EXIT (curl's exit status, 28 = timeout). Always returns 0.
# The default total timeout is 30 s; an extra '--max-time N' wins because curl keeps the last one. URL globbing is off (-g).
http_call() {
  local method="$1" url="$2" raw hdr rc=0
  shift 2
  hdr="$(mktemp "${TMPDIR:-/tmp}/ordertown-hdr.XXXXXX")" || die "could not create a temporary file"
  if [ "$method" = "HEAD" ]; then
    # -I would print the headers on standard output: discard them there (-D keeps them in the header file).
    raw="$(curl -sS -g --max-time 30 -I -o /dev/null -D "$hdr" -w '\n%{http_code} %{time_total}' "$url" "$@" 2>/dev/null)" || rc=$?
  else
    raw="$(curl -sS -g --max-time 30 -X "$method" -D "$hdr" -w '\n%{http_code} %{time_total}' "$url" "$@" 2>/dev/null)" || rc=$?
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

# _has_header <header name> <args...>: true when one of the curl arguments is a header line with that name (then api does not add its
# own, so a scenario can send another media type or another lab header value: curl would otherwise send both headers).
_has_header() {
  local name a lname
  name="$(printf '%s' "$1" | tr 'A-Z' 'a-z')"
  shift
  for a in "$@"; do
    lname="$(printf '%s' "$a" | tr 'A-Z' 'a-z')"
    case "$lname" in
      "$name":*) return 0 ;;
    esac
  done
  return 1
}

# _json_escape <text>: backslash and double quote escaped, for a value that goes into a JSON string built by a helper.
_json_escape() {
  printf '%s' "$1" | sed -e 's/\\/\\\\/g' -e 's/"/\\"/g'
}

# api <APP> <METHOD> <PATH> [BODY] [extra curl args...]: one request to url_of APP + PATH. PATH starts with '/' and is relative to
# the host root (callers pass /api/v1/products, /lab/info, /actuator/health). BODY empty or absent = no body; otherwise it is sent
# with --data-raw and 'Content-Type: application/json' (unless an extra '-H Content-Type: ...' is given, which wins). A POST to a
# /lab/ path also carries 'X-OrderTown-Lab: 1' (unless an extra '-H X-OrderTown-Lab: ...' is given, or API_OMIT_LAB_HEADER=true is set
# for that call, so a scenario can prove lab_header_required: API_OMIT_LAB_HEADER=true api modular POST /lab/reset). A scenario that
# needs a hostile Host header passes  -H 'Host: evil.example:20701'. To pass extra curl args without a body give BODY as ''.
# Sets HTTP_CODE (000 when no connection), HTTP_BODY, HTTP_HEADERS (see http_call). Returns 0.
api() {
  local a="${1:-}" method="${2:-}" path="${3:-}" body="${4:-}" url
  local -a args
  [ "$#" -ge 3 ] || die "api: usage: api APP METHOD PATH [BODY] [curl args...]"
  # validated here, not only inside port_of: a die inside $(url_of ...) would end the subshell and leave a wrong URL behind
  is_app "$a" || die "api: unknown app '$a' (expected one of: $APPS)"
  case "$path" in
    /*) ;;
    *) die "api: PATH must start with '/', got '$path'" ;;
  esac
  url="$(url_of "$a")$path"
  if [ "$#" -ge 4 ]; then shift 4; else shift "$#"; fi
  args=()
  if [ -n "$body" ]; then
    if ! _has_header "content-type" "$@"; then args+=(-H 'Content-Type: application/json'); fi
    args+=(--data-raw "$body")
  fi
  if [ "$method" = "POST" ] && [ "${path#/lab/}" != "$path" ] && [ "${API_OMIT_LAB_HEADER:-}" != "true" ]; then
    if ! _has_header "x-ordertown-lab" "$@"; then args+=(-H 'X-OrderTown-Lab: 1'); fi
  fi
  http_call "$method" "$url" ${args[@]+"${args[@]}"} "$@"
  return 0
}

# place_order <APP> <CUSTOMER> <LINES_JSON>: POST /api/v1/orders with the body {"customerId":"CUSTOMER","lines":LINES_JSON}. CUSTOMER
# is plain text (quoted and escaped here); LINES_JSON is a raw JSON array text, for example '[{"productId":"P1","quantity":2}]'.
# Sets HTTP_CODE, HTTP_BODY, HTTP_HEADERS.
place_order() {
  local a="${1:-}" customer="${2:-}" lines="${3:-}"
  [ "$#" -eq 3 ] || die "place_order: usage: place_order APP CUSTOMER LINES_JSON"
  api "$a" POST /api/v1/orders "$(printf '{"customerId":"%s","lines":%s}' "$(_json_escape "$customer")" "$lines")"
  return 0
}

# std_order <APP>: the standard order of the story: place_order APP C-100 '[{"productId":"P1","quantity":2}]'
std_order() {
  place_order "${1:-}" "C-100" '[{"productId":"P1","quantity":2}]'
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

# pass <description>: counts and prints a PASS line.
pass() { PASS_COUNT=$((PASS_COUNT + 1)); printf 'PASS  %s\n' "$1"; }

# fail <description>: counts and prints a FAIL line.
fail() { FAIL_COUNT=$((FAIL_COUNT + 1)); printf 'FAIL  %s\n' "$1"; }

# assert_eq <description> <expected> <actual>: strings equal; an empty actual value fails.
assert_eq() {
  if [ -z "$3" ]; then
    fail "$1 (no value extracted; expected '$2')"
  elif [ "$2" = "$3" ]; then
    pass "$1 (= $3)"
  else
    fail "$1 (expected '$2', got '$3')"
  fi
}

# assert_ne <description> <unwanted> <actual>: strings differ; an empty actual value fails.
assert_ne() {
  if [ -z "$3" ]; then
    fail "$1 (no value extracted)"
  elif [ "$2" != "$3" ]; then
    pass "$1 ($3 != $2)"
  else
    fail "$1 (value must differ from '$2')"
  fi
}

# assert_ge <description> <minimum> <actual>: integers, actual >= minimum.
assert_ge() {
  if is_int "$3" && [ "$3" -ge "$2" ]; then pass "$1 ($3 >= $2)"; else fail "$1 (expected >= $2, got '$3')"; fi
}

# assert_le <description> <maximum> <actual>: integers, actual <= maximum.
assert_le() {
  if is_int "$3" && [ "$3" -le "$2" ]; then pass "$1 ($3 <= $2)"; else fail "$1 (expected <= $2, got '$3')"; fi
}

# assert_contains <description> <text> <extended-regex>: the (non-empty) text matches the pattern.
assert_contains() {
  if [ -n "$2" ] && grep -Eq -- "$3" <<<"$2"; then pass "$1"; else fail "$1 (pattern not found: $3)"; fi
}

# assert_not_contains <description> <text> <extended-regex>: the text is non-empty and does NOT match the pattern.
assert_not_contains() {
  if [ -n "$2" ] && ! grep -Eq -- "$3" <<<"$2"; then pass "$1"; else fail "$1 (pattern present or no text: $3)"; fi
}

# assert_status <description> <expected-status> <url>: a GET of the URL answers the status.
assert_status() {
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

# result_file <name>: prints the path of a new timestamped result file under .run/results (for example S07-01 gives
# .run/results/S07-01-20260101-120000.txt). The name may contain letters, digits, underscore and dash only.
result_file() {
  case "$1" in
    ''|*[!A-Za-z0-9_-]*) die "invalid result name: $1" ;;
  esac
  mkdir -p "$RUN_DIR/results"
  chmod 700 "$RUN_DIR" "$RUN_DIR/results" 2>/dev/null || true
  printf '%s/results/%s-%s.txt' "$RUN_DIR" "$1" "$(date +%Y%m%d-%H%M%S)"
}

# ------------------------------------------------------------------------------------------- building

# sources_newer_than <artefact> <app>: true when the artefact is missing, or any runtime source (src/main) or the pom.xml of the app is
# newer. Tests (src/test) and the shared contract sources are deliberately NOT compared: they do not end up in the jar (counting
# them made Maven run again on every call in an earlier week).
sources_newer_than() {
  local art="$1" a="$2" dir n
  dir="$PROJECT_DIR/$(app_dir_of "$a")"
  [ -e "$art" ] || return 0
  if [ -d "$dir/src/main" ]; then
    n="$(find "$dir/src/main" -type f -newer "$art" 2>/dev/null | head -n 1 || true)"
    if [ -n "$n" ]; then return 0; fi
  fi
  if [ -f "$dir/pom.xml" ] && [ "$dir/pom.xml" -nt "$art" ]; then return 0; fi
  return 1
}

# ensure_built [app|all]: runs scripts/build.sh for each selected app (default all) whose jar is missing, or whose pom.xml or a main
# source file is newer than it. Call it once BEFORE a timed window: Maven must never run inside a measurement. The build output goes
# to standard error so that callers can capture the standard output of a tool.
ensure_built() {
  local as a art rebuild
  as="$(apps_of "${1:-all}")"
  for a in $as; do
    art="$PROJECT_DIR/$(jar_rel "$a")"
    rebuild="false"
    if [ ! -e "$art" ] || sources_newer_than "$art" "$a"; then rebuild="true"; fi
    if [ "$rebuild" = "true" ]; then
      log "$a: the jar is missing or stale: building (needs JDK 21, Maven and, on the first run, internet access)"
      bash "$PROJECT_DIR/scripts/build.sh" "$a" 1>&2 || die "build of $a failed; see the Maven output above"
    fi
    [ -e "$art" ] || die "build did not produce $(jar_rel "$a")"
  done
  return 0
}

# run_tool <ARGS...>: runs the Coupling tool from the project root:  java tools/Coupling.java ARGS  (JDK only, single-file source
# program, no build step; the same as: bash scripts/tool.sh ARGS). Standard output is the tool's output; the exit status is the
# tool's (0 ran, 1 unreadable source, 2 usage error).
run_tool() {
  require_java21
  [ -f "$PROJECT_DIR/tools/Coupling.java" ] || die "tools/Coupling.java not found"
  ( cd "$PROJECT_DIR" && exec java tools/Coupling.java "$@" )
}

# ------------------------------------------------------------------------------ OrderTown scenario helpers

# lab_reset <APP>: POST /lab/reset (with the lab header). Dies unless the answer is 200 (is the app running with --lab?).
lab_reset() {
  api "$1" POST /lab/reset
  if [ "$HTTP_CODE" != "200" ]; then die "lab reset of $1 failed: HTTP $HTTP_CODE ${HTTP_BODY:-<no body>} (is it running with --lab?)"; fi
  return 0
}

# lab_fail <APP> <LISTENER>: POST /lab/fail?listener=LISTENER with LISTENER one of billing, fulfilment, inventory, ordering, none.
# Dies unless the answer is 200 (the baseline answers 400 for inventory and ordering: use api directly to see that answer).
lab_fail() {
  case "${2:-}" in
    billing|fulfilment|inventory|ordering|none) ;;
    *) die "lab_fail: LISTENER must be billing, fulfilment, inventory, ordering or none, got '${2:-}'" ;;
  esac
  api "$1" POST "/lab/fail?listener=$2"
  if [ "$HTTP_CODE" != "200" ]; then die "lab fail of $1 failed: HTTP $HTTP_CODE ${HTTP_BODY:-<no body>}"; fi
  return 0
}

# lab_mode <MODE>: POST /lab/mode?name=MODE against the fulfilment service (NORMAL, FAIL, SLOW or EVOLVED). Dies unless 200.
lab_mode() {
  case "${1:-}" in
    NORMAL|FAIL|SLOW|EVOLVED) ;;
    *) die "lab_mode: MODE must be NORMAL, FAIL, SLOW or EVOLVED, got '${1:-}'" ;;
  esac
  api fulfilment POST "/lab/mode?name=$1"
  if [ "$HTTP_CODE" != "200" ]; then die "lab mode of fulfilment failed: HTTP $HTTP_CODE ${HTTP_BODY:-<no body>} (is it running with --lab?)"; fi
  return 0
}

# app_up <APP>: returns 0 when GET /actuator/health answers 200.
app_up() {
  is_app "${1:-}" || die "app_up: unknown app '${1:-}' (expected one of: $APPS)"
  [ "$(http_status "$(url_of "$1")/actuator/health" 3)" = "200" ]
}

# require_app <APP>: exit 2 (precondition missing) with a hint unless the app answers health and was started with --lab. Call it
# directly in a scenario, not inside $(...).
require_app() {
  local a="${1:-}" lab
  is_app "$a" || die "require_app: unknown app '$a'"
  lab="$(read_first_line "$RUN_DIR/$a.lab")"
  if ! app_up "$a" || { [ -n "$lab" ] && [ "$lab" != "true" ]; }; then
    echo "precondition failed: app $a is not running with the lab endpoints. Start it with: bash scripts/start.sh --app $a --lab" >&2
    exit 2
  fi
  return 0
}

# start_app <APP> [extra start.sh options]: stops a running instance of APP (a scenario needs the configuration it asks for), then
# runs  bash scripts/start.sh --app APP --lab [options]  (for example --fulfilment-mode remote, --fulfilment-url URL, --heap 256m).
# start.sh prints its 'started app=...' line on standard output. Returns start.sh's status (non-zero when the start failed or was
# refused), so 'if start_app ...' works.
start_app() {
  local a="${1:-}" rc=0
  is_app "$a" || die "start_app: unknown app '$a'"
  shift
  stop_app "$a"
  bash "$PROJECT_DIR/scripts/start.sh" --app "$a" --lab "$@" || rc=$?
  if [ "$rc" -ne 0 ]; then log "start.sh failed (app=$a, exit $rc)"; fi
  return "$rc"
}

# stop_app <APP>: bash scripts/stop.sh APP (idempotent; nothing running is not an error).
stop_app() {
  is_app "${1:-}" || die "stop_app: unknown app '${1:-}'"
  bash "$PROJECT_DIR/scripts/stop.sh" "$1" >/dev/null 2>&1 || true
  return 0
}

# restore_default_runtime: the documented final state of a scenario that started apps: nothing is left running
# (bash scripts/stop.sh all). Scenarios call it from their EXIT trap.
restore_default_runtime() {
  bash "$PROJECT_DIR/scripts/stop.sh" all >/dev/null 2>&1 || true
  return 0
}

# wait_ready [APP] [SECONDS]: bounded wait (default 60) until GET /actuator/health answers UP, for the named app or, without one, for
# every app that has a pid file. The arguments may come in any order (a known app name, an unsigned integer). Returns 1 at once for an
# app whose JVM died; start.sh records the pid of a subshell that only BECOMES java a moment later (exec), so a live recorded pid is
# accepted for the first 5 seconds even when its command line does not match yet.
wait_ready() {
  local limit=60 sel="" arg as a start deadline body rec
  for arg in "$@"; do
    if is_app "$arg"; then sel="$arg"
    elif is_uint "$arg"; then limit="$arg"
    else die "wait_ready: unexpected argument '$arg'"
    fi
  done
  if [ -n "$sel" ]; then as="$sel"; else as="$(running_apps)"; fi
  [ -n "$as" ] || return 1
  for a in $as; do
    start="$(date +%s)"
    deadline=$((start + limit))
    while :; do
      [ "$(date +%s)" -lt "$deadline" ] || return 1
      if ! app_pid "$a" >/dev/null 2>&1; then
        rec="$(read_first_line "$RUN_DIR/$a.pid")"
        if ! is_uint "$rec" || ! kill -0 "$rec" 2>/dev/null || [ $(( $(date +%s) - start )) -ge 5 ]; then return 1; fi
      fi
      body="$(curl -sS --max-time 2 "$(url_of "$a")/actuator/health" 2>/dev/null || true)"
      if printf '%s' "$body" | grep -Eq '"status" *: *"UP"'; then break; fi
      sleep 0.5
    done
  done
  return 0
}
