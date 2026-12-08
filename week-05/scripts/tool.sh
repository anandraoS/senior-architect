#!/usr/bin/env bash
# tool.sh - runs the PayPlay lab tool (com.senior.payplay.lab.Cli): builds first when needed, then
#   java -cp target/classes com.senior.payplay.lab.Cli ARGS
#
# Usage (from week-05):  bash scripts/tool.sh <command> [options]
# Commands (see GENERATION_BRIEF section 5): duplicates, webhook, timeline, changecost. Examples:
#   bash scripts/tool.sh duplicates --base http://127.0.0.1:20501 --order O1 --count 20 --mode same-key
#   bash scripts/tool.sh timeline --base http://127.0.0.1:20501 --payment-id PAY-000001
#   bash scripts/tool.sh changecost --root .
#   bash scripts/tool.sh webhook --base http://127.0.0.1:20501 --provider upinet --merchant-ref PAY-000001 \
#        --event payment.succeeded --event-id evt-manual-0001 --secret-file .run/webhook-secret
# The webhook secret is given only as a FILE (--secret-file), never as a value on the command line. Standard output is the tool's
# key=value lines (last line result=done); build messages go to standard error. The working directory of the tool is the project root, so
# relative paths such as .run/webhook-secret and '--root .' work from anywhere.
# Exit status: the tool's (0 ok, 2 usage error, 3 a request could not be made); 1 when the build fails.
set -euo pipefail
. "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"

case "${1:-}" in
  -h|--help) usage_of "$0"; exit 0 ;;
esac

run_tool "$@"
