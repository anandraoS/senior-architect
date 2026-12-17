#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
umask 077
if [[ $# -gt 2 || ( $# -eq 2 && $1 != cache ) ]]; then
  echo 'Choose one exercise, test, or cache with an optional capacity.' >&2
  exit 2
fi
case "${1:-}" in
  [1-9]|1[0-9]|2[01]|test|cache) ;;
  *) echo 'Usage: bash custom-implementations/run.sh 1..21 | test | cache [capacity]' >&2; exit 2 ;;
esac
mkdir -p .run/classes
javac --release 21 -d .run/classes src/*.java
if [[ $1 == cache ]]; then
  exec java -cp .run/classes CacheShell "${2-3}"
fi
cp=.run/classes
if [[ $1 == 13 || $1 == 18 || $1 == test ]]; then
  jar="$HOME/.m2/repository/org/postgresql/postgresql/42.7.10/postgresql-42.7.10.jar"
  if [[ ! -s "$jar" ]]; then
    mvn -B -q org.apache.maven.plugins:maven-dependency-plugin:3.8.1:get -Dartifact=org.postgresql:postgresql:42.7.10 -Dtransitive=false
  fi
  cp="$cp:$jar"
  running=$(docker ps --filter name=^/phonerush-w02-db$ --format '{{.Names}}')
  if [[ -z $running ]]; then
    bash ../week-02/scripts/db-up.sh
    trap 'docker stop phonerush-w02-db >/dev/null' EXIT
  fi
fi
java -cp "$cp" Exercises "$1"
