#!/usr/bin/env bash
# grpc.sh - calls the gRPC server of the running tracking-mvc runtime (127.0.0.1:20402, plaintext) through the lab tool grpc-call.
#
# Usage (from week-04):
#   bash scripts/grpc.sh --method GetTracking --parcel PP-000050
#   bash scripts/grpc.sh --method ListHistory --parcel PP-000050 [--limit 20] [--cursor C]
#   bash scripts/grpc.sh --method GetEta --parcel PP-000050 [--deadline-ms 300] [--cancel-after-ms 200]
# Every argument is forwarded to:  run_lab grpc-call --target 127.0.0.1:20402 <your arguments>
# (builds the lab tools first when they are missing or stale; run_lab is defined in scripts/lib.sh).
# Output: key=value lines: grpc_status (OK, NOT_FOUND, INVALID_ARGUMENT, DEADLINE_EXCEEDED, CANCELLED, ...), error_code, body (one-line
# JSON equal in shape to the REST body), then result=done. Exit status: the tool's.
#
# Optional equivalent with grpcurl (NOT required, not installed by any script; UNVERIFIED, check C-18; the server has no reflection service,
# so the proto file is passed explicitly; run it from week-04):
#   grpcurl -plaintext -import-path backend/grpc-contract/src/main/proto -proto parcelpath/v1/parcel_tracking.proto \
#     -d '{"parcel_id":"PP-000050"}' 127.0.0.1:20402 parcelpath.v1.ParcelTracking/GetTracking
set -euo pipefail
. "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"

case "${1:-}" in
  ''|-h|--help) usage_of "$0"; if [ "${1:-}" = "" ]; then exit 1; else exit 0; fi ;;
esac

require_java21
run_lab grpc-call --target 127.0.0.1:20402 "$@"
