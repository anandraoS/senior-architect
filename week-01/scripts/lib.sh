#!/usr/bin/env bash
# lib.sh - shared helpers for the Week 01 scripts and scenarios. SOURCED, never executed directly:
#   . "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"
#
# Written for macOS bash 3.2 (no associative arrays, no ${var,,}, no mapfile). NOT EXECUTED on the generation
# machine; verify on the Mac (docs/17-VERIFICATION.md). Nothing here needs sudo or touches anything outside the
# project folder, and no secret is ever stored in a script or placed on a command line.

if [ -n "${BOOKNEST_LIB_LOADED:-}" ]; then
  return 0
fi
BOOKNEST_LIB_LOADED=1

LIB_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
PROJECT_DIR="$(cd "$LIB_DIR/.." && pwd)"
RUN_DIR="$PROJECT_DIR/.run"

PASS_COUNT=0
FAIL_COUNT=0

# ------------------------------------------------------------------------------------------------ basics

log() { printf '[booknest] %s\n' "$*" >&2; }
die() { printf '[booknest] ERROR: %s\n' "$*" >&2; exit 1; }
need_cmd() { command -v "$1" >/dev/null 2>&1 || die "required command not found: $1"; }

is_int() {
  case "${1:-}" in
    ''|-|*[!0-9-]*|?*-*) return 1 ;;
    *) return 0 ;;
  esac
}

# ------------------------------------------------------------------------------------------------- .env

# Only these keys (the ones documented in env.example) are read from ".env". The file is parsed line by line and
# NEVER sourced, so it cannot execute code. A value must consist of letters, digits, dot, underscore or dash.
# A variable that is already exported in the environment always wins over the file.
ENV_KEYS="BOOKNEST_PORT BOOKNEST_HEAP BOOKNEST_SEED_BOOKS BOOKNEST_SEED_CUSTOMERS BOOKNEST_CACHE_MAX_ENTRIES BOOKNEST_CACHE_PADDING_BYTES"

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
    fi
  done < "$file"
}
load_env_file

BASE_URL="http://127.0.0.1:${BOOKNEST_PORT:-20101}"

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

# Prints the pid of the running app (from .run/booknest.pid) and returns 0, or returns 1.
app_pid() {
  local f="$RUN_DIR/booknest.pid" pid
  [ -f "$f" ] || return 1
  pid="$(sed -n '1p' "$f")"
  case "$pid" in
    ''|*[!0-9]*) return 1 ;;
  esac
  kill -0 "$pid" 2>/dev/null || return 1
  printf '%s' "$pid"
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

wait_ready() {
  local limit="${1:-60}" i=0 body
  while [ "$i" -lt "$limit" ]; do
    # the JVM died right after launch (bad option, port clash): stop waiting at once
    app_pid >/dev/null 2>&1 || return 1
    body="$(curl -sS --max-time 2 "$BASE_URL/actuator/health" 2>/dev/null || true)"
    case "$body" in
      *'"status":"UP"'*) return 0 ;;
    esac
    i=$((i + 1))
    sleep 1
  done
  return 1
}

api_get() { curl -fsS --max-time 20 "$1"; }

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

# kv <text> <key>: the value of the first "key=value" token (space or newline separated), empty when absent.
kv() {
  awk -v k="$2" '{
    n = length(k) + 1
    for (i = 1; i <= NF; i++) {
      if (substr($i, 1, n) == k "=") { print substr($i, n + 1); exit }
    }
  }' <<<"$1"
}

# ------------------------------------------------------------------------------------------- assertions

pass() { PASS_COUNT=$((PASS_COUNT + 1)); printf 'PASS  %s\n' "$1"; }
fail() { FAIL_COUNT=$((FAIL_COUNT + 1)); printf 'FAIL  %s\n' "$1"; }

assert_eq() { # description expected actual
  if [ "$2" = "$3" ]; then pass "$1 (= $3)"; else fail "$1 (expected '$2', got '$3')"; fi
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
  if awk -v a="$2" -v b="$3" 'BEGIN { exit !(a + 0 >= b + 0) }'; then
    pass "$1 ($2 >= $3)"
  else
    fail "$1 (expected >= $3, got '$2')"
  fi
}

assert_contains() { # description text extended-regex
  if grep -Eq -- "$3" <<<"$2"; then pass "$1"; else fail "$1 (pattern not found: $3)"; fi
}

assert_file_contains() { # description file extended-regex
  if [ -f "$2" ] && grep -Eq -- "$3" "$2"; then pass "$1"; else fail "$1 (pattern not found in $2: $3)"; fi
}

assert_status() { # description expected-status url (GET)
  local actual
  actual="$(http_status "$3" 15)"
  assert_eq "$1" "$2" "$actual"
}

finish_assertions() {
  printf '\nASSERTIONS: pass=%s fail=%s\n' "$PASS_COUNT" "$FAIL_COUNT"
  if [ "$FAIL_COUNT" -eq 0 ] && [ "$PASS_COUNT" -gt 0 ]; then
    echo "RESULT: PASS"
    return 0
  fi
  echo "RESULT: FAIL"
  return 1
}

# --------------------------------------------------------------------------------------------- results

# result_file <name>: prints the path of a new timestamped result file under .run/results.
result_file() {
  case "$1" in
    ''|*[!A-Za-z0-9_-]*) die "invalid result name: $1" ;;
  esac
  mkdir -p "$RUN_DIR/results"
  printf '%s/results/%s-%s.txt' "$RUN_DIR" "$1" "$(date +%Y%m%d-%H%M%S)"
}

# ---------------------------------------------------------------------------------------------- memory

# heap_used_mib: asks the JVM for a GC (jcmd GC.run, when jcmd exists), then prints used heap in whole MiB from the
# actuator metric jvm.memory.used?tag=area:heap. Prints nothing when the metric cannot be read.
heap_used_mib() {
  local pid json token
  pid="$(app_pid || true)"
  if [ -n "$pid" ] && command -v jcmd >/dev/null 2>&1; then
    jcmd "$pid" GC.run >/dev/null 2>&1 || true
    sleep 1
  fi
  json="$(curl -sS --max-time 5 "$BASE_URL/actuator/metrics/jvm.memory.used?tag=area:heap" 2>/dev/null || true)"
  token="$(sed -n 's/.*"statistic":"VALUE","value":\([0-9.eE+-]*\).*/\1/p' <<<"$json")"
  if [ -n "$token" ]; then
    awk -v v="$token" 'BEGIN { printf "%d", v / 1048576 }'
  fi
}

# ------------------------------------------------------------------------------------------- building

warn_if_stale() { # artefact
  local newer
  newer="$(find "$PROJECT_DIR/src" "$PROJECT_DIR/pom.xml" -type f -newer "$1" 2>/dev/null | head -n 1 || true)"
  if [ -n "$newer" ]; then
    log "WARNING: $newer is newer than $1 - you may be measuring OLD code. Rebuild: bash scripts/_mvn.sh -q -DskipTests package"
  fi
}

# ensure_jar: builds target/booknest.jar once if it is missing; always warns when sources are newer than the jar.
ensure_jar() {
  local jar="$PROJECT_DIR/target/booknest.jar"
  if [ ! -f "$jar" ]; then
    log "target/booknest.jar is missing: building it (needs Maven and, on the first run, internet access)"
    ( cd "$PROJECT_DIR" && bash scripts/_mvn.sh -q -DskipTests package ) || die "build failed; see the Maven output above"
  fi
  [ -f "$jar" ] || die "build did not produce $jar"
  warn_if_stale "$jar"
}

# ensure_classes: compiles target/classes once if the lab classes are missing; warns when sources are newer.
ensure_classes() {
  local marker="$PROJECT_DIR/target/classes/com/senior/booknest/lab/LoadGenerator.class"
  if [ ! -f "$marker" ]; then
    log "compiled classes are missing: compiling (needs Maven and, on the first run, internet access)"
    ( cd "$PROJECT_DIR" && bash scripts/_mvn.sh -q -DskipTests compile ) || die "compile failed; see the Maven output above"
  fi
  [ -f "$marker" ] || die "compile did not produce $marker"
  warn_if_stale "$marker"
}

# run_load <LoadGenerator args...>: runs the bounded, loopback-only load generator.
run_load() {
  ensure_classes
  ( cd "$PROJECT_DIR" && java -cp target/classes com.senior.booknest.lab.LoadGenerator "$@" )
}
