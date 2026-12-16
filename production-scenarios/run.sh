#!/usr/bin/env bash
set -euo pipefail
umask 077
cd "$(dirname "$0")"
[[ ${1:-} =~ ^[0-9][0-9]$ ]] || { echo 'Usage: bash production-scenarios/run.sh 01'; exit 2; }
projects=("$1"-*/Scenario.java)
[[ ${#projects[@]} == 1 && -f ${projects[0]} ]] || { echo 'Choose an ID available on this branch'; exit 2; }
dir=${projects[0]%/*}
out=.run/"$dir"
mkdir -p "$out"
if [[ -f "$out/pid" ]] && kill -0 "$(cat "$out/pid")" 2>/dev/null; then
  echo "This project may still be running. Check its PID before restarting." >&2
  exit 1
fi
cp="$out"
if [[ -f "$dir/POSTGRES" ]]; then
  jar="$HOME/.m2/repository/org/postgresql/postgresql/42.7.10/postgresql-42.7.10.jar"
  if [[ ! -s "$jar" ]]; then
    mvn -B -q org.apache.maven.plugins:maven-dependency-plugin:3.8.1:get -Dartifact=org.postgresql:postgresql:42.7.10 -Dtransitive=false
  fi
  [[ -s ../week-02/.run/db-app-password ]] || { echo 'Start the shared database with bash week-02/scripts/db-up.sh'; exit 2; }
  cp="$cp:$jar"
fi
javac --release 21 -d "$out" shared/Lab.java "$dir/Scenario.java"
if [[ ${2:-} == --batch ]]; then
  exec java -Xms48m -Xmx160m -XX:ActiveProcessorCount=2 -cp "$cp" Lab "$dir" "$out" --batch
fi
echo "Open http://127.0.0.1:20990  |  Evidence in $out  |  Ctrl-C stops the lab"
exec java -Xms48m -Xmx160m -XX:ActiveProcessorCount=2 -cp "$cp" Lab "$dir" "$out"
