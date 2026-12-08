#!/usr/bin/env bash
# jfr.sh - Java Flight Recorder helper for a running PhoneRush instance and for recordings (JDK tools jcmd and jfr).
#
# Usage (from week-02):
#   bash scripts/jfr.sh start FILE.jfr [--baseline]    jcmd PID JFR.start name=phonerush settings=profile filename=FILE
#   bash scripts/jfr.sh dump FILE.jfr [--baseline]     jcmd PID JFR.dump name=phonerush filename=FILE   (recording keeps running)
#   bash scripts/jfr.sh pinned FILE.jfr                count jdk.VirtualThreadPinned events and show the most common stacks
#   bash scripts/jfr.sh summary FILE.jfr               'jfr summary' (event counts per type)
#   FILE must be a path under .run/ ending in .jfr (letters, digits, . _ / - only, no '..'). The recording name "phonerush" is
#   also what 'start.sh --jfr FILE' uses, so 'dump' works for both ways of starting a recording.
# Output keys: jfr_file=PATH (start, dump), virtual_thread_pinned_events=N (pinned).
#
# SECURITY: recordings can contain the process environment and therefore the admin token and the database password. start.sh
# disables the environment event for --jfr recordings, but 'jfr.sh start' on a RUNNING JVM uses the plain "profile" settings and
# does not. Treat every .jfr as sensitive, never share or commit one, and delete .run/ when finished (bash scripts/reset.sh --yes).
# The text layout of 'jfr print' (a line 'stackTrace = [' followed by one frame per line, closed by ']') is parsed with awk and is
# JDK-version dependent: UNVERIFIED on the Mac (check C-06, C-20); if it differs, run 'jfr print' by hand.
set -euo pipefail
. "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"

SUB="${1:-}"
case "$SUB" in
  -h|--help|'') sed -n '2,17p' "$0"; [ -n "$SUB" ] && exit 0; exit 1 ;;
  start|dump|pinned|summary) shift ;;
  *) sed -n '2,17p' "$0" >&2; die "unknown subcommand: $SUB" ;;
esac

FILE=""
KIND="app"
while [ $# -gt 0 ]; do
  case "$1" in
    --baseline) KIND="baseline"; shift ;;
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
    PID="$(app_pid "$KIND" || true)"
    [ -n "$PID" ] || die "PhoneRush ($KIND) is not running"
    need_cmd jcmd
    if [ "$SUB" = "start" ]; then
      jcmd "$PID" JFR.start name=phonerush settings=profile "filename=$FILE"
    else
      jcmd "$PID" JFR.dump name=phonerush "filename=$FILE"
    fi
    echo "jfr_file=$FILE"
    ;;
  summary)
    [ -f "$FILE" ] || die "no such recording: $FILE"
    need_cmd jfr
    jfr summary "$FILE"
    ;;
  pinned)
    [ -f "$FILE" ] || die "no such recording: $FILE"
    need_cmd jfr
    TMP="$RUN_DIR/results/jfr-pinned-$$.txt"
    mkdir -p "$RUN_DIR/results"
    trap 'rm -f "$TMP"' EXIT
    jfr print --stack-depth 64 --events jdk.VirtualThreadPinned "$FILE" > "$TMP"
    EVENTS="$(grep -c '^jdk.VirtualThreadPinned' "$TMP" || true)"
    echo "virtual_thread_pinned_events=$EVENTS"
    if [ "$EVENTS" = "0" ]; then
      echo "no jdk.VirtualThreadPinned events in $FILE (no pinned blocking longer than the event threshold, the event is disabled, or the app was not started with --vthreads)"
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
    echo "== most common pinned stacks (top 3 frames), most events first =="
    ( set +o pipefail; awk "$AWK_PROGRAM" "$TMP" | sort -rn | head -n 10 )
    ;;
esac
