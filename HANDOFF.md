# Handoff: simpler commands

Branch `server/simpler-commands`, from main at b9fa4b7f. Brad's request, Dec 26 2026. No pull request until Brad asks. Delete this file before one.

**Done:** duplicates removed (`/dual`, `/warp earthland`, `/party list`, `/parkour quit`, `/edolas parkour top`, `/edolas city where`); `/create`, `/invite`, `/join`, `/leave` now only under `/guild` and `/council` (`/guild leave` asks first); `/rep` and `/wanted` are `/reputation edolas` and `/reputation wanted`; staff name moderation is `/staff names mark|pet|exceed`. Every `/fc` command stays (Evan is used to them).
Tartaros: only `/tartaros enter` for players; the void or dying goes home; an empty run is kept 5 minutes; a conquered Cube sends everyone home after 60 s. `/party warp` is in `land/PartyWarp.java`.
`CommandListTests.oldCommandsAreGoneAndNotRecommended` fails if an old command comes back or any text recommends one.

**Next:** once #280 and #282 are in main, merge main here: `/dual` and its docs row must stay out, and any new text must use the new commands. Not tried in a real client yet.
