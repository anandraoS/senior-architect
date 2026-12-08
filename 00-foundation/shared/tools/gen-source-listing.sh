#!/usr/bin/env bash
# Generates the full-source listing volumes for one week folder, straight from the files on disk, so that the
# listing can never drift from the code.
#
# Usage (run from the repository root, senior-architect/):
#   bash 00-foundation/shared/tools/gen-source-listing.sh week-01
#
# Writes <week>/docs/06a-SOURCE-LISTING-MAIN.md, 06b-...-TEST.md and 06c-...-SCRIPTS.md. Each file is listed with its
# line count and sha256 and its complete content in a fenced block. Re-run after ANY change to a source file.
# Reads files only inside the given week folder; writes only the three listing files.
set -euo pipefail

PROJECT="${1:?usage: gen-source-listing.sh <week-folder, for example week-01>}"
case "$PROJECT" in
  week-[0-9][0-9]) ;;
  *) echo "ERROR: argument must look like week-01" >&2; exit 2 ;;
esac
[ -d "$PROJECT" ] || { echo "ERROR: no such directory: $PROJECT (run from senior-architect/)" >&2; exit 1; }
cd "$PROJECT"
mkdir -p docs

sha() {
  if command -v shasum >/dev/null 2>&1; then shasum -a 256 "$1" | cut -d ' ' -f 1
  else sha256sum "$1" | cut -d ' ' -f 1; fi
}

lang() {
  case "$1" in
    *.java) echo java ;;
    *.xml) echo xml ;;
    *.properties) echo properties ;;
    *.sh|*.example) echo bash ;;
    *.csv) echo csv ;;
    *.sql) echo sql ;;
    *.js) echo javascript ;;
    *.proto) echo protobuf ;;
    *.json) echo json ;;
    *.yaml|*.yml) echo yaml ;;
    *) echo text ;;
  esac
}

# volume <out-file> <title> <description> <file-list...>
volume() {
  local out="$1" title="$2" description="$3"
  shift 3
  local count=0 f
  {
    echo "# $title"
    echo
    echo "Status: GENERATED / NOT EXECUTED. Produced by \`00-foundation/shared/tools/gen-source-listing.sh\` from the files on disk; do not hand-edit."
    echo "Regenerate after any source change: \`bash 00-foundation/shared/tools/gen-source-listing.sh $PROJECT\` (run from the repository root)."
    echo
    echo "$description"
    echo
    echo "Every file is shown completely. The sha256 lets you check that a copy of the file is identical to the one listed."
    echo
    echo "## Index"
    echo
    echo "| # | File | Lines | sha256 |"
    echo "|---|---|---|---|"
    for f in "$@"; do
      count=$((count + 1))
      echo "| $count | \`$f\` | $(wc -l < "$f" | tr -d ' ') | \`$(sha "$f")\` |"
    done
    echo
    for f in "$@"; do
      echo "## \`$f\`"
      echo
      echo "\`\`\`\`\`$(lang "$f")"
      cat "$f"
      case "$(tail -c 1 "$f" | od -An -c | tr -d ' ')" in
        '\n') ;;
        *) echo ;;
      esac
      echo "\`\`\`\`\`"
      echo
    done
  } > "docs/$out"
  echo "wrote $PROJECT/docs/$out ($count files)"
}

list() { find "$@" -type f 2>/dev/null | LC_ALL=C sort; }

MAIN_FILES=()
# Build and infrastructure files that exist in this week (compose.yaml and db/ appear from Week 02 on), then main sources.
# Multi-module weeks (Week 04 on) keep their modules under backend/<module>/ (pom.xml, src/main, src/test) and may carry
# a contracts/ folder; single-module weeks use src/ directly.
while IFS= read -r f; do MAIN_FILES+=("$f"); done < <( {
  echo pom.xml; echo env.example; echo .gitignore
  [ -f compose.yaml ] && echo compose.yaml
  [ -d db ] && list db
  [ -d contracts ] && list contracts
  if [ -d src/main ]; then list src/main; fi
  if [ -d backend ]; then
    find backend -mindepth 2 -maxdepth 2 -name pom.xml -type f 2>/dev/null | LC_ALL=C sort
    find backend -type f -path '*/src/main/*' 2>/dev/null | LC_ALL=C sort
  fi
} )
TEST_FILES=()
while IFS= read -r f; do TEST_FILES+=("$f"); done < <( {
  if [ -d src/test ]; then list src/test; fi
  if [ -d backend ]; then find backend -type f -path '*/src/test/*' 2>/dev/null | LC_ALL=C sort; fi
} )
SCRIPT_FILES=()
while IFS= read -r f; do SCRIPT_FILES+=("$f"); done < <(list scripts scenarios | grep -E "\.(sh|csv|txt|json)$" || true)

volume "06a-SOURCE-LISTING-MAIN.md" "Source listing A - build, configuration and main code" \
  "Build file, environment template, ignore rules, container and database initialisation files (when present), configuration and every main source file." "${MAIN_FILES[@]}"
volume "06b-SOURCE-LISTING-TEST.md" "Source listing B - tests" \
  "Every test source file." "${TEST_FILES[@]}"
volume "06c-SOURCE-LISTING-SCRIPTS.md" "Source listing C - scripts and scenarios" \
  "Every shell script, scenario script and scenario fixture." "${SCRIPT_FILES[@]}"
