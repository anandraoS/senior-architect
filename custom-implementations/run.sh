#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
umask 077
if [[ $# -gt 2 || ( $# -eq 2 && $1 != cache ) ]]; then
  echo 'Choose one exercise, test, or cache with an optional capacity.' >&2
  exit 2
fi
case "${1:-}" in
  [1-9]|test|cache) ;;
  *) echo 'Usage: bash custom-implementations/run.sh 1..9 | test | cache [capacity]' >&2; exit 2 ;;
esac
mkdir -p .run/classes
javac --release 21 -d .run/classes src/*.java
if [[ $1 == cache ]]; then
  exec java -cp .run/classes CacheShell "${2-3}"
fi
exec java -cp .run/classes Exercises "$1"
