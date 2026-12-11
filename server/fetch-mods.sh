#!/usr/bin/env bash
# Downloads any mod in mods/required-mods.txt that mods/ does not have yet. These are mods
# FairyCraft needs on the server but may not bundle (their licence forbids it), so they come
# straight from CurseForge's file server. The start script runs this; you can run it by hand.
set -euo pipefail
cd "$(dirname "$0")"
LIST=mods/required-mods.txt
[ -f "$LIST" ] || exit 0
while IFS=$'\t' read -r file url; do
  case "$file" in ''|'#'*) continue ;; esac
  [ -f "mods/$file" ] && continue
  echo "Downloading $file"
  curl -fsSL -o "mods/$file.part" "$url" && mv "mods/$file.part" "mods/$file"
done < "$LIST"
