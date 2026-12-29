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
  # Without a needed mod the server would stop much later with a harder message, so stop here and say which one.
  if ! curl -fsSL --retry 3 -o "mods/$file.part" "$url"; then
    rm -f -- "mods/$file.part"
    echo "Couldn't download $file. Check the connection and start again, or put it in mods/ yourself from: $url" >&2
    exit 1
  fi
  mv -- "mods/$file.part" "mods/$file"
done < "$LIST"
