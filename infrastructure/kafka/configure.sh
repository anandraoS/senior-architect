#!/usr/bin/env bash
# Toggle the launch scripts locally. IntelliJ run configurations use program arguments.
set -euo pipefail
cd "$(dirname "$0")/../.."
case "${1:-}" in
  on|off) ;;
  *) echo "Usage: bash infrastructure/kafka/configure.sh on|off" >&2; exit 2;;
esac
for dir in week-?? local-weeks/week-??/week-??; do
  [ -f "$dir/scripts/start.sh" ] || continue
  marker="$dir/.run/kafka.enabled"
  if [ "$1" = on ]; then
    (umask 077; mkdir -p "$dir/.run"; touch "$marker")
  elif [ -f "$marker" ]; then
    rm -- "$marker"
  fi
  echo "Kafka $1 for $dir on next script start"
done
