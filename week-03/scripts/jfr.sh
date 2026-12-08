#!/usr/bin/env bash
# jfr.sh - Java Flight Recorder helper for the running PocketBank and for recordings (JDK tools jcmd and jfr).
#
# Usage (from week-03):
#   bash scripts/jfr.sh start FILE.jfr     jcmd PID JFR.start name=pocketbank settings=profile jdk.InitialEnvironmentVariable#enabled=false filename=FILE
#   bash scripts/jfr.sh dump FILE.jfr      jcmd PID JFR.dump name=pocketbank filename=FILE   (recording keeps running)
#   bash scripts/jfr.sh summary FILE.jfr   'jfr summary' (event counts per type)
#   bash scripts/jfr.sh locks FILE.jfr     count jdk.JavaMonitorEnter events (monitor contention) and show the most common stacks
#   FILE must be a path under .run/ ending in .jfr (letters, digits, . _ / - only, no '..'). The recording name "pocketbank" is
#   also what 'start.sh --jfr FILE' uses, so 'dump' works for both ways of starting a recording.
# Output keys: jfr_file=PATH (start, dump), monitor_enter_events=N (locks).
#
# SECURITY: recordings can contain the process environment and therefore the admin token and the database passwords. Both
# start.sh --jfr and 'jfr.sh start' disable the environment event (jdk.InitialEnvironmentVariable#enabled=false; the option
# syntax is UNVERIFIED, check C-20: inspect a recording with 'jfr summary' and expect no jdk.InitialEnvironmentVariable events).
# Treat every .jfr as sensitive anyway, never share or commit one, and delete .run/ when finished (bash scripts/reset.sh --yes).
# The text layout of 'jfr print' (a line 'stackTrace = [' followed by one frame per line, closed by ']') is parsed with awk and is
# JDK-version dependent: UNVERIFIED on the Mac (check C-20); if it differs, run 'jfr print' by hand.
set -euo pipefail
. "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"

SUB="${1:-}"
case "$SUB" in
  -h|--help|'') sed -n '2,17p' "$0"; [ -n "$SUB" ] && exit 0; exit 1 ;;
  start|dump|locks|summary) shift ;;
  *) sed -n '2,17p' "$0" >&2; die "unknown subcommand: $SUB" ;;
esac

FILE=""
while [ $# -gt 0 ]; do
  case "$1" in
    -*) die "unknown option: $1" ;;
    *)
      [ -z "$FILE" ] || die "only one FILE may be given"
      FILE="$1"
      shift
      ;;
  esac
done
[ -n "$FILE" ] || die "FILE.jfr is required"
printf '%s' "$FILE" | grep -Eq '^\.run/[A-Za-z0-9._/-]+\.jfr$' || die "FILE must be a path under .run/ ending in .jfr, using only letters, digits, . _ / -"
case "$FILE" in *..*) die "FILE must not contain '..'" ;; esac

cd "$PROJECT_DIR"
mkdir -p "$RUN_DIR"

case "$SUB" in
  start|dump)
    PID="$(app_pid || true)"
    [ -n "$PID" ] || die "PocketBank is not running"
    need_cmd jcmd
    if [ "$SUB" = "start" ]; then
      jcmd "$PID" JFR.start name=pocketbank settings=profile 'jdk.InitialEnvironmentVariable#enabled=false' "filename=$FILE"
    else
      jcmd "$PID" JFR.dump name=pocketbank "filename=$FILE"
    fi
    echo "jfr_file=$FILE"
    ;;
  summary)
    [ -f "$FILE" ] || die "no such recording: $FILE"
    need_cmd jfr
    jfr summary "$FILE"
    ;;
  locks)
    [ -f "$FILE" ] || die "no such recording: $FILE"
    need_cmd jfr
    TMP="$RUN_DIR/results/jfr-locks-$$.txt"
    mkdir -p "$RUN_DIR/results"
    trap 'rm -f "$TMP"' EXIT
    jfr print --stack-depth 64 --events jdk.JavaMonitorEnter "$FILE" > "$TMP"
    EVENTS="$(grep -c '^jdk.JavaMonitorEnter' "$TMP" || true)"
    echo "monitor_enter_events=$EVENTS"
    if [ "$EVENTS" = "0" ]; then
      echo "no jdk.JavaMonitorEnter events in $FILE (no monitor wait longer than the event threshold, or the event is disabled)"
      exit 0
    fi
    # Per event: the first three frames form a signature; count identical signatures.
    AWK_PROGRAM='
      /stackTrace = \[/ { inStack = 1; n = 0; sig = ""; next }
      inStack {
        line = $0
        gsub(/^[ \t]+/, "", line)
        if (line == "]") {
          if (sig != "") count[sig]++
          inStack = 0
          next
        }
        if (line == "") next
        sub(/ line:.*/, "", line)
        n++
        if (n <= 3) sig = (sig == "" ? line : sig " <- " line)
      }
      END { for (s in count) printf "%7d  %s\n", count[s], s }'
    echo
    echo "== most common monitor-enter stacks (top 3 frames), most events first =="
    ( set +o pipefail; awk "$AWK_PROGRAM" "$TMP" | sort -rn | head -n 10 )
    ;;
esac
