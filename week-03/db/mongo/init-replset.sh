#!/bin/sh
# init-replset.sh - runs INSIDE the pocketbank-w03-mongo container as its health check (compose.yaml mounts db/mongo read-only at
# /pb-mongo). GENERATED / NOT EXECUTED; the whole Mongo stack is UNVERIFIED (checks C-13, C-14).
#
# Exit status 0 only when this node is PRIMARY of the replica set rs0; any other state exits non-zero, so the container health
# check stays "unhealthy" until the set is up. The script also INITIATES the replica set when it is not initiated yet (this is
# the only place that does it: initdb scripts run on a temporary server that is not a replica-set member).
#
# SECURITY: mongosh is started WITHOUT credentials and /pb-mongo/init-replset.js authenticates as the root user pb_mongo_admin with
# process.env.MONGO_INITDB_ROOT_PASSWORD (this container's own environment), so the password is on NO command line, not even inside the
# container (this script runs every 5 seconds as the health check). UNVERIFIED: that mongosh exposes process.env to a --file script and
# that auth() on an unauthenticated connection is accepted (check C-13). Until the root user exists (first start) the login fails and the
# script exits non-zero: that is expected.
#
# Usage inside the container:  sh /pb-mongo/init-replset.sh
# Prints PRIMARY on success. Also used by scripts/db-up.sh --mongo to wait for the primary.

if [ -z "${MONGO_INITDB_ROOT_PASSWORD:-}" ]; then
  echo "MONGO_INITDB_ROOT_PASSWORD is not set in the container environment" >&2
  exit 2
fi

exec mongosh --quiet --host 127.0.0.1 --port 27017 --file /pb-mongo/init-replset.js
