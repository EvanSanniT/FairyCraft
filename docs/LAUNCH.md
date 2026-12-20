# FairyCraft public launch runbook

The public launch comes after Phase 4 (Evan, Dec 18 2026). This page is the checklist for launch week, so the server opens with no surprises. Commands are in [COMMANDS.md](COMMANDS.md); hosting basics are in [server/README.md](../server/README.md).

## What players get on day one

- **The pack:** FairyCraft plus the helper mods in [`pack/mods.json`](../pack/mods.json): JEI (with its library MezzConfig), Jade, spark, ModernFix, FerriteCore, Chunky, Controlling, Xaero's Minimap and World Map, AppleSkin, Mouse Tweaks. Client-only mods are marked `clientOnly`.
- **Join line and `/guide`:** every join says "Type /guide to get started". The line also switches Xaero's maps to fair-play mode (no entity radar, no cave mode), so rare Lost Magic teachers can't be found from a map.
- **Hall of Firsts (`/firsts`):** the first player to reach rank S, awaken Lost Magic (and each Lost Magic school), earn a Star Mark, carry all twelve, break a Tartaros gate, down the Underworld King or the Dorma Anim is announced to the whole server and kept for good. Creative and spectator players never claim one; `/firsts reset <key>` clears a mistake.
- **Founding Guilds:** the first 4 guilds founded with `/guild create` are announced and listed in `/firsts`.
- **Weekly bounty (`/bounty`):** always on. Each week (Monday to Sunday, UTC) one hunt for everyone, shown on the request board too; finishing it pays Jewel and XP once a week.

## Week before launch

1. Release build: run the Release workflow with Evan's or Brad's yes. Put the server ZIP on the host, and add every non-`clientOnly` mod from `pack/mods.json` to the host's `mods/` (the Apex auto-upload only sends FairyCraft and Architectury).
2. Rerun the bot playtest (`.github/workflows/playtest.yml`) on the release build: every spell casts, no crash, no block changed, server ZIP boots.
3. Real join test on the host: one Mac and one Windows player import the CurseForge ZIP, join, cast, enter each realm, rejoin. Check `latest.log` on both sides for errors.
4. Upgrade test: open a copy of the current world with the new build; levels, Arsenal, loadouts and realm progress survive.
5. Realm setup on the real world, in the order in COMMANDS.md (Spirit World, Tartaros with `/tartaros runs prepare` at a quiet time, then Edolas).
6. Pre-generate: `/chunky radius 3000`, `/chunky start`, then `/worldborder set 6000` around spawn.
7. Backups: run `server/backup.sh` hourly from cron plus before each restart. Restore one to a copy once to prove it works.
8. Whitelist on (`white-list=true`) for the first week; add players from sign-ups.
9. Staff: `/op` only for trusted staff.

## Launch day

1. Morning: restart, check TPS with `/spark tps`, start a profile with `/spark profiler start`.
2. Post the download link, this page's "what players get" list and the bug report template (version, what you did, `latest.log`).
3. Evening opening ceremony, the Edolas rift: around the guild building run `/edolas rift region <from> <to>`, `/edolas rift rehearse`, then `/edolas rift schedule <minutes>` and announce the time.
4. Trailer: the 2-minute highlight reel from the playtest (`playtest/highlights-every-school.mp4` in the project files), or better, a 30-second capture on a real graphics card.

## After launch

- Read `/spark profiler` results after the first hour; lower view distance (8) or simulation distance (6) only if TPS drops under 18.
- Collect bug reports for a hotfix release; never skip the playtest rerun before it.
