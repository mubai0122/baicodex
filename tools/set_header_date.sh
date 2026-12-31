#!/usr/bin/env bash
#
# set_header_date.sh: rewrite the Date field of the AGPL-3.0 license header of every
# project source file to today. Only the date value is touched, every other header
# field and the rest of the file stay byte identical.
#
# Usage:
#   ./tools/set_header_date.sh            # rewrite the whole repository
#   ./tools/set_header_date.sh <dir>      # rewrite one subtree
#   DRY_RUN=1 ./tools/set_header_date.sh  # list what would change, write nothing
#   DATE=2026-12-30 ./tools/set_header_date.sh   # pin the date instead of today
#   STRIP_TIME=1 ./tools/set_header_date.sh      # also drop a trailing HH:MM:SS
#
# Notes:
#   * handles both header styles the project uses: ` * Date:` (block) and `# Date:` (hash)
#   * scans only the first 20 lines, so a date inside a prompt template is never touched
#   * skips build output, third party trees and binary files, same skip list as 许可.sh
#   * idempotent, a second run reports zero changes

set -uo pipefail

SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"
ROOT_DIR="${1:-$(cd "$SCRIPT_DIR/.." && pwd)}"
DRY_RUN="${DRY_RUN:-0}"
STRIP_TIME="${STRIP_TIME:-1}"
TODAY="${DATE:-$(date '+%Y-%m-%d')}"
SELF="$(basename "$0")"

# A Date line of either header style, anchored at the start of the line
HAS_DATE='^[[:space:]]*(\*|#)[[:space:]]*Date:[[:space:]]*[0-9]{4}-[0-9]{2}-[0-9]{2}'

# Directories that never carry a project header
PRUNE=(.git .gradle .cxx node_modules build out target dist .idea .vscode
       _third_party third_party thirdparty vendor external deps subprojects
       jniLibs assets res libs .docs .work .tmp)

prune_args=()
for d in "${PRUNE[@]}"; do
  prune_args+=(-o -name "$d")
done

# Collect the candidate files: text files that really carry a Date line
mapfile -t files < <(
  find "$ROOT_DIR" -type d \( -name .git "${prune_args[@]}" \) -prune -o -type f -print0 2>/dev/null \
    | xargs -0 grep -lE "$HAS_DATE" 2>/dev/null \
    | grep -v "/$SELF$" \
    | sort
)

changed=0
already=0
skipped=0

for f in "${files[@]}"; do
  # Skip binaries, a Date line inside a binary is a coincidence
  if ! LC_ALL=C grep -qI '' "$f" 2>/dev/null; then
    skipped=$((skipped + 1))
    continue
  fi
  # Nothing to do when the header already carries today, the trailing time has to be gone too
  if grep -qE "Date:[[:space:]]*${TODAY}[[:space:]]*$" "$f" 2>/dev/null; then
    already=$((already + 1))
    continue
  fi
  if grep -qE "Date:[[:space:]]*${TODAY}[[:space:]]+[0-9]{2}:[0-9]{2}:[0-9]{2}[[:space:]]*$" "$f" 2>/dev/null \
     && [[ "$STRIP_TIME" != "1" ]]; then
    already=$((already + 1))
    continue
  fi
  if [[ "$DRY_RUN" == "1" ]]; then
    echo "  [DRY-RUN] $f"
    changed=$((changed + 1))
    continue
  fi
  # Keep the whitespace run after the colon so the header columns stay aligned
  if [[ "$STRIP_TIME" == "1" ]]; then
    expr="1,20 s/^([[:space:]]*\*[[:space:]]*|#[[:space:]]*)Date:([[:space:]]+)[0-9]{4}-[0-9]{2}-[0-9]{2}([[:space:]]+[0-9]{2}:[0-9]{2}:[0-9]{2})?/\1Date:\2${TODAY}/"
  else
    expr="1,20 s/^([[:space:]]*\*[[:space:]]*|#[[:space:]]*)Date:([[:space:]]+)[0-9]{4}-[0-9]{2}-[0-9]{2}/\1Date:\2${TODAY}/"
  fi
  sed -i -E "$expr" "$f"
  changed=$((changed + 1))
done

echo "----------------------------------------"
echo "date=$TODAY root=$ROOT_DIR"
echo "改写: $changed 个文件, 已是当日: $already 个, 跳过二进制: $skipped 个"
[[ "$DRY_RUN" == "1" ]] && echo "(DRY_RUN, 未写盘)"