#!/usr/bin/env bash
# Reset only this week's schemas. Keep shared credentials and all other labs.
set -euo pipefail
cd "$(dirname "$0")/.."
if [ "$#" -ne 1 ] || [ "$1" != --yes ]; then
  echo "Use --yes to erase this week's PostgreSQL schemas." >&2
  exit 1
fi
bash scripts/stop.sh
docker exec -i phonerush-w02-db psql -X -v ON_ERROR_STOP=1 -U phonerush_admin -d phonerush <<'SQL'
BEGIN;
SET LOCAL lock_timeout = '5s';
DROP SCHEMA IF EXISTS phonerush CASCADE;
CREATE SCHEMA phonerush AUTHORIZATION phonerush_app;
DROP SCHEMA IF EXISTS phonerush_test CASCADE;
CREATE SCHEMA phonerush_test AUTHORIZATION phonerush_app;
DROP SCHEMA IF EXISTS baseline CASCADE;
CREATE SCHEMA baseline AUTHORIZATION phonerush_app;
COMMIT;
SQL
