#!/usr/bin/env bash
# Week 02 owns the single PostgreSQL 16 server. Never rotate an existing role's password.
set -euo pipefail
umask 077
root=$(cd "$(dirname "$0")/../../.." && pwd)
week=$1
case "$week" in
  week-03) role=pocketbank_app; schemas="pocketbank pocketbank_test"; file=db-app-password ;;
  week-06) role=pocketbank_w06; schemas="pb_layered pb_clean pb_hexagonal pb_onion"; file=db-password ;;
  week-08) role=coinledger_app; schemas=coinledger; file=db-password ;;
  *) exit 2 ;;
esac
host=phonerush-w02-db
if ! docker inspect "$host" >/dev/null 2>&1; then
  bash "$root/week-02/scripts/db-up.sh"
elif [ "$(docker inspect -f '{{.State.Running}}' "$host")" != true ]; then
  docker start "$host" >/dev/null
fi
for i in {1..60}; do
  if docker exec "$host" pg_isready -U phonerush_admin -d phonerush >/dev/null; then break; fi
  sleep 1
done
dir="$root/$week/.run"
mkdir -p "$dir"
if [ ! -s "$dir/$file" ]; then openssl rand -hex 24 > "$dir/$file"; fi
export PGPASSWORD="$(cat "$dir/$file")"
docker exec -i -e PGPASSWORD "$host" psql -Xq -v ON_ERROR_STOP=1 -U phonerush_admin -d phonerush -v role="$role" -v schemas="$schemas" <<'SQL'
\getenv pw PGPASSWORD
BEGIN;
SELECT format('CREATE ROLE %I LOGIN PASSWORD %L', :'role', :'pw')
WHERE NOT EXISTS (SELECT FROM pg_roles WHERE rolname = :'role') \gexec
GRANT CONNECT ON DATABASE phonerush TO :"role";
SELECT format('CREATE SCHEMA IF NOT EXISTS %I AUTHORIZATION %I', s, :'role')
FROM unnest(string_to_array(:'schemas',' ')) AS s \gexec
COMMIT;
SQL
docker exec -e PGPASSWORD "$host" psql -XqAt -h db -U "$role" -d phonerush -c 'SELECT 1' >/dev/null
echo "$week ready on 127.0.0.1:20202/phonerush ($schemas)"
