#!/usr/bin/env bash
# compare.sh - runs the Compare tool over the four variants: java tools/Compare.java --variants variants --format <flat|table>
#
# Usage (from week-06):  bash scripts/compare.sh [--format flat|table]       (default: flat)
# The tool (tools/Compare.java, JDK only, single-file source program, no build step) scans each variant's src/main/java and
# src/test/java and prints per variant: main_files, main_lines, main_packages, inner_files, inner_spring_imports,
# inner_jdbc_imports, framework_imports_total, transactional_sites, ports_or_interfaces, test_files, test_methods, tests_with_spring,
# tests_plain. It counts text and import lines, so the numbers are indicative (known defect 14); it never writes a file and makes no
# judgement. For other arguments use: bash scripts/tool.sh ...
# Exit status: the tool's (0 ran, 2 usage error).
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

run_tool --variants variants --format "$FORMAT"
