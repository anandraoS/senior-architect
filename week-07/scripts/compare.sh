#!/usr/bin/env bash
# compare.sh - runs the Coupling tool over the modular app and the baseline:
#   java tools/Coupling.java --app modular=apps/modular:package --app baseline=apps/baseline:name --format <flat|table>
#
# Usage (from week-07):  bash scripts/compare.sh [--format flat|table]       (default: flat)
# The tool (tools/Coupling.java, JDK only, single-file source program, no build step) scans src/main/java and src/test/java of each app
# and prints per app: classes, areas_with_classes, area_edges, bidirectional_area_pairs, area_cycles, fan_out_max, fan_out_avg_x100,
# cross_area_internal_refs, main_files, main_lines, test_files, test_methods, tests_plain, tests_with_spring. The modular app is
# read with area style 'package' (the module packages), the baseline with area style 'name' (class name keywords). It counts imports
# and word matches after stripping comments and strings, so the numbers are indicative (known defect 14); it never writes a file and
# makes no judgement. For other arguments use: bash scripts/tool.sh ...
# Exit status: the tool's (0 ran, 1 an unreadable source file, 2 usage error); 1 for a bad --format given to this script.
set -euo pipefail
. "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"

FORMAT="flat"
while [ $# -gt 0 ]; do
  case "$1" in
    --format) need_val "$@"; FORMAT="$2"; shift 2 ;;
    -h|--help) usage_of "$0"; exit 0 ;;
    *) usage_of "$0" >&2; die "unknown option: $1" ;;
  esac
done
case "$FORMAT" in
  flat|table) ;;
  *) die "--format must be flat or table" ;;
esac

run_tool --app modular=apps/modular:package --app baseline=apps/baseline:name --format "$FORMAT"
