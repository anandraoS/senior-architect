#!/usr/bin/env bash
# jfr-hotspots.sh - summarises a Java Flight Recording with the JDK's own 'jfr' tool.
#
# Usage (from week-01):  bash scripts/jfr-hotspots.sh FILE.jfr [cpu|alloc|summary]
#   cpu      jdk.ExecutionSample: top frames (self) and application frames present anywhere in the sampled stacks
#   alloc    jdk.ObjectAllocationSample: the same two views for allocation samples
#   summary  'jfr summary' (event counts per type)
# Output keys for scripts: execution_samples=N (cpu) and allocation_samples=N (alloc).
#
# The text layout of 'jfr print' is parsed with awk (a line 'stackTrace = [' followed by one frame per line, closed by
# a line ']'). That layout is JDK-version dependent and UNVERIFIED on the Mac; if it differs, run 'jfr print' by hand
# or open the file in JDK Mission Control.
set -euo pipefail
. "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"

FILE="${1:-}"
MODE="${2:-cpu}"
[ -n "$FILE" ] || { sed -n '2,11p' "$0" >&2; die "usage: jfr-hotspots.sh FILE.jfr [cpu|alloc|summary]"; }
case "$MODE" in cpu|alloc|summary) ;; *) die "mode must be cpu, alloc or summary" ;; esac
printf '%s' "$FILE" | grep -Eq '\.jfr$' || die "FILE must end in .jfr"
[ -f "$FILE" ] || die "no such recording: $FILE"
need_cmd jfr

if [ "$MODE" = "summary" ]; then
  jfr summary "$FILE"
  exit 0
fi

if [ "$MODE" = "cpu" ]; then
  EVENT="jdk.ExecutionSample"
  COUNT_KEY="execution_samples"
else
  EVENT="jdk.ObjectAllocationSample"
  COUNT_KEY="allocation_samples"
fi

mkdir -p "$RUN_DIR/results"
TMP="$RUN_DIR/results/jfr-print-$$.txt"
trap 'rm -f "$TMP"' EXIT
jfr print --stack-depth 64 --events "$EVENT" "$FILE" > "$TMP"

SAMPLES="$(grep -c "^$EVENT" "$TMP" || true)"
echo "$COUNT_KEY=$SAMPLES"
if [ "$SAMPLES" = "0" ]; then
  echo "no $EVENT samples in $FILE (recording too short, or the event is disabled in the chosen settings)"
  exit 0
fi

# One awk pass: per sample take the first frame (self) and every distinct com.senior.booknest frame (inclusive).
AWK_PROGRAM='
  /stackTrace = \[/ { inStack = 1; first = 1; n = 0; next }
  inStack {
    line = $0
    gsub(/^[ \t]+/, "", line)
    if (line == "]") {
      for (i = 1; i <= n; i++) { if (!(frames[i] in seen) && index(frames[i], "com.senior.booknest.") == 1) { seen[frames[i]] = 1; app[frames[i]]++ } }
      delete seen
      inStack = 0
      next
    }
    if (line == "") next
    sub(/ line:.*/, "", line)
    n++
    frames[n] = line
    if (first) { top[line]++; first = 0 }
  }
  END {
    for (f in top) printf "TOP %7d %s\n", top[f], f
    for (f in app) printf "APP %7d %s\n", app[f], f
  }'
RESULT="$(awk "$AWK_PROGRAM" "$TMP")"

echo
echo "== top frames (self), most samples first =="
( set +o pipefail; printf '%s\n' "$RESULT" | sed -n 's/^TOP //p' | sort -rn | head -n 15 )
echo
echo "== booknest frames present in the sampled stacks (inclusive), most samples first =="
( set +o pipefail; printf '%s\n' "$RESULT" | sed -n 's/^APP //p' | sort -rn | head -n 15 )
