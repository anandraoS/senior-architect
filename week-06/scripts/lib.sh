#!/usr/bin/env bash
# lib.sh - shared helpers for the Week 06 (PocketBank Architecture Lab) scripts and scenarios. SOURCED, never executed directly:
#   . "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"
#
# Written for macOS bash 3.2 (no associative arrays, no mapfile, no ${var,,}; no empty-array expansion under set -u).
# GENERATED / NOT EXECUTED: verify on the Mac (docs/17-VERIFICATION.md). Nothing here needs sudo or touches anything outside the project
# folder (and the one Compose project pocketbank-w06). No secret is stored in a script or placed on a command line: the database
# passwords travel through files with mode 600 under .run/ and through ENVIRONMENT variables only (PB_DB_PASSWORD to the JVM and to
# Compose, PB_DB_ADMIN_PASSWORD to Compose), never through an argument list, a URL or a log.
#
# Four independent applications (layered 20601, clean 20602, hexagonal 20603, onion 20604, all 127.0.0.1) and one PostgreSQL 16
# container on 127.0.0.1:20605. Files under .run/ (folder mode 700, files mode 600):
#   db-password  db-admin-password  <variant>.pid  <variant>.log  <variant>.persistence  <variant>.lab  results/

if [ -n "${POCKETBANK_LIB_LOADED:-}" ]; then
  return 0
fi
POCKETBANK_LIB_LOADED=1

LIB_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
PROJECT_DIR="$(cd "$LIB_DIR/.." && pwd)"
RUN_DIR="$PROJECT_DIR/.run"
# Everything created from here on (.run/, secrets, logs, result files) is readable by this user only. The umask also applies to the
# sourcing script and to the programs it starts (Maven output, the JVMs' logs).
umask 077
if [ -d "$RUN_DIR" ] && [ ! -L "$RUN_DIR" ]; then chmod 700 "$RUN_DIR" 2>/dev/null || true; fi

VARIANTS="layered clean hexagonal onion"
DB_PORT="20605"
COMPOSE_PROJECT="pocketbank-w06"
DB_CONTAINER="pocketbank-w06-db"
DB_PASSWORD_FILE="$RUN_DIR/db-password"
DB_ADMIN_PASSWORD_FILE="$RUN_DIR/db-admin-password"

PASS_COUNT=0
FAIL_COUNT=0
HTTP_CODE=""
HTTP_BODY=""
HTTP_TIME=""
HTTP_TIME_MS=""
HTTP_HEADERS=""
HTTP_CURL_EXIT=""
# One tag per sourcing shell (seconds since the epoch followed by the shell's pid), fixed at load time so that two calls of idem_key
# made through $(...) with the same arguments print the SAME key. Distinct scenario runs get distinct tags.
RUNTAG="$(date +%s)$$"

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
# environment always wins over the file. Secrets are never read from it (the database passwords are generated into .run/).
ENV_KEYS="PB_HEAP"
# Keys whose value was taken from ".env" (not from the real environment); start.sh prints the source of every setting.
ENV_FROM_FILE=""

# load_env_file: reads the documented keys from .env into the environment (never overriding an exported variable).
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

# Requires Java 21 on PATH. Never reads or changes JAVA_HOME (use whatever 'java' and 'mvn' are on PATH).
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

# ----------------------------------------------------------------------------------------------- variants

# is_variant <name>: true for layered, clean, hexagonal or onion.
is_variant() {
  case "${1:-}" in
    layered|clean|hexagonal|onion) return 0 ;;
  esac
  return 1
}

# port_of <variant>: prints 20601..20604; dies for an unknown variant.
port_of() {
  case "${1:-}" in
    layered) printf '20601' ;;
    clean) printf '20602' ;;
    hexagonal) printf '20603' ;;
    onion) printf '20604' ;;
    *) die "unknown variant '${1:-}' (expected one of: $VARIANTS)" ;;
  esac
}

# url_of <variant>: prints http://127.0.0.1:<port>
url_of() { printf 'http://127.0.0.1:%s' "$(port_of "${1:-}")"; }

# default_persistence <variant>: layered supports jdbc only (ADR-003); the others default to memory.
default_persistence() {
  if [ "${1:-}" = "layered" ]; then printf 'jdbc'; else printf 'memory'; fi
}

# variants_of <selector>: prints the variants a script argument selects: 'all' (or empty) means every variant, a name means that one.
variants_of() {
  case "${1:-all}" in
    all|'') printf '%s' "$VARIANTS" ;;
    layered|clean|hexagonal|onion) printf '%s' "$1" ;;
    *) die "unknown variant '$1' (expected one of: $VARIANTS all)" ;;
  esac
}

# jar_rel <variant>: the repackaged jar, relative to the project root.
jar_rel() { printf 'variants/%s/target/pocketbank-%s.jar' "$1" "$1"; }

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

# variant_pid <variant>: pid of the running application (java -jar pocketbank-<variant>.jar), or return 1.
variant_pid() { live_pid "$RUN_DIR/$1.pid" "pocketbank-$1.jar"; }

# running_variants: prints the variants that have a pid file (started by start.sh), space separated.
running_variants() {
  local v out=""
  for v in $VARIANTS; do
    if [ -f "$RUN_DIR/$v.pid" ]; then out="$out $v"; fi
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
# TMPDIR, so the JVM inherits no SPRING_*, SERVER_*, PB_*, POCKETBANK_*, JAVA_TOOL_OPTIONS, JDK_JAVA_OPTIONS or other ambient setting.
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
# The default total timeout is 30 s; an extra '--max-time N' wins because curl keeps the last one.
http_call() {
  local method="$1" url="$2" raw hdr rc=0
  shift 2
  hdr="$(mktemp "${TMPDIR:-/tmp}/pocketbank-hdr.XXXXXX")" || die "could not create a temporary file"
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

# _has_content_type <args...>: true when one of the curl arguments is a Content-Type header (then api does not add its own, so a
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

# _id_safe <name> <value>: dies unless the value is made of [A-Za-z0-9._-] only (ids and keys that go into a URL or a JSON string).
_id_safe() {
  case "$2" in
    ''|*[!A-Za-z0-9._-]*) die "$1 must consist of letters, digits, dot, underscore and dash only" ;;
  esac
  return 0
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

assert_contains() { # description text extended-regex
  if [ -n "$2" ] && grep -Eq -- "$3" <<<"$2"; then pass "$1"; else fail "$1 (pattern not found: $3)"; fi
}

assert_not_contains() { # description text extended-regex (the text must be non-empty)
  if [ -n "$2" ] && ! grep -Eq -- "$3" <<<"$2"; then pass "$1"; else fail "$1 (pattern present or no text: $3)"; fi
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

# sources_newer_than <artefact> <variant>: true when the artefact is missing, or any runtime source (src/main) or the pom.xml of the
# variant is newer. Tests (src/test) and the shared contract sources are deliberately NOT compared: they do not end up in the jar
# (counting them made Maven run again on every call in an earlier week).
sources_newer_than() {
  local art="$1" v="$2" dir n
  dir="$PROJECT_DIR/variants/$v"
  [ -e "$art" ] || return 0
  if [ -d "$dir/src/main" ]; then
    n="$(find "$dir/src/main" -type f -newer "$art" 2>/dev/null | head -n 1 || true)"
    if [ -n "$n" ]; then return 0; fi
  fi
  if [ -f "$dir/pom.xml" ] && [ "$dir/pom.xml" -nt "$art" ]; then return 0; fi
  return 1
}

# ensure_built [variant|all]: runs scripts/build.sh for each selected variant (default all) whose jar is missing, or whose pom.xml or
# a main source file is newer than it. Call it once BEFORE a timed window: Maven must never run inside a measurement. The build
# output goes to standard error so that callers can capture the standard output of a tool.
ensure_built() {
  local vs v art rebuild
  vs="$(variants_of "${1:-all}")"
  for v in $vs; do
    art="$PROJECT_DIR/$(jar_rel "$v")"
    rebuild="false"
    if [ ! -e "$art" ] || sources_newer_than "$art" "$v"; then rebuild="true"; fi
    if [ "$rebuild" = "true" ]; then
      log "$v: the jar is missing or stale: building (needs JDK 21, Maven and, on the first run, internet access)"
      bash "$PROJECT_DIR/scripts/build.sh" "$v" 1>&2 || die "build of $v failed; see the Maven output above"
    fi
    [ -e "$art" ] || die "build did not produce $(jar_rel "$v")"
  done
  return 0
}

# run_tool <ARGS...>: runs the Compare tool from the project root:  java tools/Compare.java ARGS  (JDK only, single-file source
# program, no build step; the same as: bash scripts/tool.sh ARGS). Standard output is the tool's output; the exit status is the
# tool's (0 ran, 2 usage error).
run_tool() {
  require_java21
  [ -f "$PROJECT_DIR/tools/Compare.java" ] || die "tools/Compare.java not found"
  ( cd "$PROJECT_DIR" && exec java tools/Compare.java "$@" )
}

# ------------------------------------------------------------------------------ PocketBank scenario helpers
# None of these prints a secret; nothing here needs one (the HTTP API has no credentials, known defect 5).

# idem_key <prefix> <n>: prints a unique idempotency key '<prefix>-<RUNTAG>-<n>' of 8..64 characters from [A-Za-z0-9._-]. The prefix is
# sanitised (other characters become '-') and cut to 20 characters; n must be an unsigned integer. RUNTAG is fixed per sourcing
# shell, so the same arguments print the same key within one run and never collide with an earlier run (the applications keep keys
# until they restart or a lab reset).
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

# api <VARIANT> <METHOD> <PATH> [BODY] [KEY] [extra curl args...]: one request to url_of VARIANT + PATH. PATH starts with '/' and is
# relative to the host root (callers pass /api/v1/accounts, /lab/info, /actuator/health). BODY empty = no body; otherwise it is
# sent with --data-raw and 'Content-Type: application/json' (unless an extra '-H Content-Type: ...' is given, which wins). KEY
# empty = no Idempotency-Key header. Sets HTTP_CODE (000 when no connection), HTTP_BODY, HTTP_HEADERS (see http_call). Returns 0.
api() {
  local v="${1:-}" method="${2:-}" path="${3:-}" body="${4:-}" key="${5:-}" url
  local -a args
  [ "$#" -ge 3 ] || die "api: usage: api VARIANT METHOD PATH [BODY] [KEY] [curl args...]"
  # validated here, not only inside port_of: a die inside $(url_of ...) would end the subshell and leave a wrong URL behind
  is_variant "$v" || die "api: unknown variant '$v' (expected one of: $VARIANTS)"
  case "$path" in
    /*) ;;
    *) die "api: PATH must start with '/', got '$path'" ;;
  esac
  url="$(url_of "$v")$path"
  if [ "$#" -ge 5 ]; then shift 5; else shift "$#"; fi
  args=()
  if [ -n "$key" ]; then args+=(-H "Idempotency-Key: $key"); fi
  if [ -n "$body" ]; then
    if ! _has_content_type "$@"; then args+=(-H 'Content-Type: application/json'); fi
    args+=(--data-raw "$body")
  fi
  http_call "$method" "$url" ${args[@]+"${args[@]}"} "$@"
  return 0
}

# transfer <VARIANT> <KEY> <FROM> <TO> <AMOUNT>: POST /api/v1/transfers with Idempotency-Key KEY and the JSON body
# {"fromAccount","toAccount","amountMinor"}. Account ids and KEY must consist of [A-Za-z0-9._-]; AMOUNT must be an integer (minor
# units). Scenarios that need a hostile request build it with api. Sets HTTP_*.
transfer() {
  local v="${1:-}" key="${2:-}" from="${3:-}" to="${4:-}" amount="${5:-}"
  _id_safe key "$key"; _id_safe fromAccount "$from"; _id_safe toAccount "$to"
  is_int "$amount" || die "transfer: AMOUNT must be an integer, got '$amount'"
  api "$v" POST /api/v1/transfers "$(printf '{"fromAccount":"%s","toAccount":"%s","amountMinor":%s}' "$from" "$to" "$amount")" "$key"
  return 0
}

# balance <VARIANT> <ACCOUNT>: prints balanceMinor of GET /api/v1/accounts/ACCOUNT; prints nothing when the answer is not 200.
# (It runs in a subshell when used as $(balance ...), so HTTP_* of that call are not visible to the caller.)
balance() {
  _id_safe account "${2:-}"
  api "$1" GET "/api/v1/accounts/$2"
  if [ "$HTTP_CODE" = "200" ]; then json_val "$HTTP_BODY" balanceMinor; fi
  return 0
}

# lab_reset <VARIANT>: POST /lab/reset. Dies unless the answer is 200 (is the variant running with --lab?).
lab_reset() {
  api "$1" POST /lab/reset
  if [ "$HTTP_CODE" != "200" ]; then die "lab reset of $1 failed: HTTP $HTTP_CODE ${HTTP_BODY:-<no body>} (is it running with --lab?)"; fi
  return 0
}

# lab_failure <VARIANT> <NONE|AFTER_DEBIT|AFTER_CREDIT>: POST /lab/failure?at=AT. Dies unless the answer is 200.
lab_failure() {
  case "${2:-}" in
    NONE|AFTER_DEBIT|AFTER_CREDIT) ;;
    *) die "lab_failure: AT must be NONE, AFTER_DEBIT or AFTER_CREDIT, got '${2:-}'" ;;
  esac
  api "$1" POST "/lab/failure?at=$2"
  if [ "$HTTP_CODE" != "200" ]; then die "lab failure of $1 failed: HTTP $HTTP_CODE ${HTTP_BODY:-<no body>}"; fi
  return 0
}

# variant_up <VARIANT>: returns 0 when GET /actuator/health answers 200.
variant_up() {
  [ "$(http_status "$(url_of "$1")/actuator/health" 3)" = "200" ]
}

# require_variant <VARIANT>: exit 2 (precondition missing) with a hint unless the variant answers health and was started with --lab.
require_variant() {
  local v="${1:-}" lab
  is_variant "$v" || die "require_variant: unknown variant '$v'"
  lab="$(read_first_line "$RUN_DIR/$v.lab")"
  if ! variant_up "$v" || { [ -n "$lab" ] && [ "$lab" != "true" ]; }; then
    echo "precondition failed: variant $v is not running with the lab endpoints. Start it with: bash scripts/start.sh --variant $v --lab" >&2
    exit 2
  fi
  return 0
}

# require_db: exit 2 (precondition missing) unless 127.0.0.1:20605 accepts a TCP connection and .run/db-password exists.
require_db() {
  if ! port_in_use "$DB_PORT" || [ ! -s "$DB_PASSWORD_FILE" ]; then
    echo "precondition failed: the database is not available (127.0.0.1:$DB_PORT closed or .run/db-password missing). Start it with: bash scripts/db-up.sh" >&2
    exit 2
  fi
  return 0
}

# start_variant <VARIANT> [PERSISTENCE]: bash scripts/start.sh --variant V --persistence P --lab (P defaults to memory, layered: jdbc).
# Returns start.sh's status (non-zero when the start failed or was refused), so 'if start_variant ...' works.
start_variant() {
  local v="${1:-}" p="${2:-}" rc=0
  is_variant "$v" || die "start_variant: unknown variant '$v'"
  if [ -z "$p" ]; then p="$(default_persistence "$v")"; fi
  case "$p" in
    jdbc|memory) ;;
    *) die "start_variant: PERSISTENCE must be jdbc or memory, got '$p'" ;;
  esac
  bash "$PROJECT_DIR/scripts/start.sh" --variant "$v" --persistence "$p" --lab || rc=$?
  if [ "$rc" -ne 0 ]; then log "start.sh failed (variant=$v persistence=$p, exit $rc)"; fi
  return "$rc"
}

# stop_variant <VARIANT>: bash scripts/stop.sh V (idempotent; nothing running is not an error).
stop_variant() {
  is_variant "${1:-}" || die "stop_variant: unknown variant '${1:-}'"
  bash "$PROJECT_DIR/scripts/stop.sh" "$1" >/dev/null 2>&1 || true
  return 0
}

# restore_default_runtime: the documented final state of a scenario that started variants: nothing is left running
# (bash scripts/stop.sh all). Scenarios call it from their EXIT trap.
restore_default_runtime() {
  bash "$PROJECT_DIR/scripts/stop.sh" all >/dev/null 2>&1 || true
  return 0
}

# wait_ready [VARIANT] [SECONDS]: bounded wait (default 60) until GET /actuator/health answers UP, for the named variant or, without
# one, for every variant that has a pid file. The arguments may come in any order (a known variant name, an unsigned integer).
# Returns 1 at once for a variant whose JVM died; start.sh records the pid of a subshell that only BECOMES java a moment later (exec),
# so a live recorded pid is accepted for the first 5 seconds even when its command line does not match yet.
wait_ready() {
  local limit=60 sel="" a vs v start deadline body rec
  for a in "$@"; do
    if is_variant "$a"; then sel="$a"
    elif is_uint "$a"; then limit="$a"
    else die "wait_ready: unexpected argument '$a'"
    fi
  done
  if [ -n "$sel" ]; then vs="$sel"; else vs="$(running_variants)"; fi
  [ -n "$vs" ] || return 1
  for v in $vs; do
    start="$(date +%s)"
    deadline=$((start + limit))
    while :; do
      [ "$(date +%s)" -lt "$deadline" ] || return 1
      if ! variant_pid "$v" >/dev/null 2>&1; then
        rec="$(read_first_line "$RUN_DIR/$v.pid")"
        if ! is_uint "$rec" || ! kill -0 "$rec" 2>/dev/null || [ $(( $(date +%s) - start )) -ge 5 ]; then return 1; fi
      fi
      body="$(curl -sS --max-time 2 "$(url_of "$v")/actuator/health" 2>/dev/null || true)"
      if printf '%s' "$body" | grep -Eq '"status" *: *"UP"'; then break; fi
      sleep 0.5
    done
  done
  return 0
}

# ------------------------------------------------------------------------------------ database (Compose)

# need_docker: docker and the 'docker compose' v2 plugin must exist.
need_docker() {
  need_cmd docker
  docker compose version >/dev/null 2>&1 || die "the 'docker compose' v2 plugin is required (docker compose version failed)"
}

# random_hex48: 48 hex characters (24 random bytes) from openssl when present, else from /dev/urandom through od. Never printed here.
random_hex48() {
  local s=""
  if command -v openssl >/dev/null 2>&1; then
    s="$(openssl rand -hex 24 2>/dev/null | tr -d '\n\r ' || true)"
  fi
  if [ "${#s}" -ne 48 ]; then
    s="$(od -An -N24 -tx1 /dev/urandom | tr -d ' \n')"
  fi
  printf '%s' "$s"
}

# ensure_secret_file <file>: creates the file with a new random 48 hex character secret (mode 600) ONLY when it is missing or empty.
ensure_secret_file() {
  local f="$1" s
  if [ -s "$f" ]; then
    chmod 600 "$f"
    return 0
  fi
  s="$(random_hex48)"
  [ "${#s}" -eq 48 ] || die "could not generate a random secret (got ${#s} characters)"
  mkdir -p "$RUN_DIR"
  chmod 700 "$RUN_DIR" 2>/dev/null || true
  printf '%s' "$s" > "$f"
  chmod 600 "$f"
  log "generated $(basename "$f") (mode 600; never printed)"
}

# dc <docker compose args...>: docker compose for THIS project only (-p pocketbank-w06, this compose.yaml). The two passwords are
# exported for the command inside a subshell (environment only). compose.yaml refuses to be read without them (the ':?' form), so
# for commands that never use them (down, ps, logs) a non-secret placeholder stands in when the files are missing; 'up' is refused then.
dc() {
  local a="" p=""
  if [ -s "$DB_ADMIN_PASSWORD_FILE" ]; then a="$(cat "$DB_ADMIN_PASSWORD_FILE")"; fi
  if [ -s "$DB_PASSWORD_FILE" ]; then p="$(cat "$DB_PASSWORD_FILE")"; fi
  if [ -z "$a" ] || [ -z "$p" ]; then
    case " $* " in
      *" up "*) die "the database secrets are missing: run bash scripts/db-up.sh (it generates them), not docker compose directly" ;;
    esac
    [ -n "$a" ] || a="unused-placeholder-not-a-secret"
    [ -n "$p" ] || p="unused-placeholder-not-a-secret"
  fi
  (
    export PB_DB_ADMIN_PASSWORD="$a" PB_DB_PASSWORD="$p"
    exec docker compose -p "$COMPOSE_PROJECT" -f "$PROJECT_DIR/compose.yaml" "$@"
  )
}

# bounded <seconds> <command...>: runs the command (a function or a program) in the background and abandons it after <seconds>, so a
# hung 'docker compose exec' can never block a script for ever. Output is discarded. Returns the command's status, or 1 on timeout.
bounded() {
  local limit="$1" pid i=0
  shift
  ( "$@" >/dev/null 2>&1 ) &
  pid=$!
  while kill -0 "$pid" 2>/dev/null; do
    if [ "$i" -ge "$limit" ]; then
      kill "$pid" 2>/dev/null || true
      wait "$pid" 2>/dev/null || true
      return 1
    fi
    i=$((i + 1))
    sleep 1
  done
  wait "$pid"
}

# db_container_running: prints true or false for the container of this project (never touches another container).
db_container_running() {
  local s
  s="$(docker inspect --format '{{.State.Running}}' "$DB_CONTAINER" 2>/dev/null || true)"
  if [ "$s" = "true" ]; then printf 'true'; else printf 'false'; fi
}
