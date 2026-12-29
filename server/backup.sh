#!/usr/bin/env bash
# Backs up the FairyCraft world into backups/<world>-<timestamp>.zip and keeps the newest 14.
# While the server runs, it pauses saving first (save-off, save-all flush), then turns it back
# on (save-on). It talks to the server through RCON (needs mcrcon and enable-rcon=true) or a
# tmux session named fairycraft (TMUX_SESSION to change). With neither, stop the server first.
#
# Nightly at 04:00 (crontab -e):
#   0 4 * * * /path/to/server/backup.sh >> /path/to/server/backups/backup.log 2>&1
set -euo pipefail
cd "$(dirname "$0")"
KEEP="${KEEP:-14}"
SESSION="${TMUX_SESSION:-fairycraft}"
prop() { grep -E "^$1=" server.properties 2>/dev/null | tail -n 1 | cut -d= -f2- || true; }
WORLD="$(prop level-name)"; WORLD="${WORLD:-world}"
[ -d "$WORLD" ] || { echo "No world folder '$WORLD' here"; exit 1; }

send() {
  if [ "$(prop enable-rcon)" = "true" ] && command -v mcrcon >/dev/null 2>&1; then
    mcrcon -H 127.0.0.1 -P "$(prop rcon.port)" -p "$(prop rcon.password)" "$1" >/dev/null && return 0
  fi
  if command -v tmux >/dev/null 2>&1 && tmux has-session -t "$SESSION" 2>/dev/null; then
    tmux send-keys -t "$SESSION" "$1" Enter && return 0
  fi
  return 1
}

LIVE=0
if send "save-off"; then
  LIVE=1
  trap 'send "save-on" || true' EXIT
  send "save-all flush"
  sleep "${FLUSH_WAIT:-10}"
else
  echo "Server not reachable by RCON or tmux; backing up as if it is stopped."
fi

mkdir -p backups
STAMP="$(date +%Y-%m-%d_%H-%M-%S)"
OUT="backups/$WORLD-$STAMP.zip"
if command -v zip >/dev/null 2>&1; then
  zip -qr "$OUT" "$WORLD" -x "$WORLD/session.lock"
else
  OUT="backups/$WORLD-$STAMP.tar.gz"
  tar -czf "$OUT" --exclude="$WORLD/session.lock" "$WORLD"
fi
echo "Saved $OUT"

if [ "$LIVE" = 1 ]; then send "save-on"; trap - EXIT; fi

# Keep only the newest $KEEP backups of this world.
# (With only one of the two kinds there, ls ends with an error; that must not make a good backup look failed.)
{ ls -1t backups/"$WORLD"-*.zip backups/"$WORLD"-*.tar.gz 2>/dev/null || true; } | tail -n +"$((KEEP + 1))" | while read -r old; do
  rm -f -- "$old"; echo "Removed old $old"
done
