# FairyCraft public launch runbook

The public launch comes after Phase 4 (Evan, Dec 18 2026). This page is the checklist for launch week, so the server opens with no surprises. Commands are in [COMMANDS.md](COMMANDS.md); hosting basics are in [server/README.md](../server/README.md).

## What players get on day one

- **The pack:** FairyCraft plus the helper mods in [`pack/mods.json`](../pack/mods.json): that file is the only list, with a reason for each mod. `clientOnly` mods stay off the server. Simple Voice Chat, LuckPerms and Open Parties and Claims are left out on purpose; our own land, party and staff commands do that work.
- **Join line and `/guide`:** every join says "Type /guide to get started". The line also switches Xaero's maps to fair-play mode (no entity radar, no cave mode), so rare Lost Magic teachers can't be found from a map.
- **Hall of Firsts (`/firsts`):** the first player to reach rank S, awaken Lost Magic (and each Lost Magic school), earn a Star Mark, carry all twelve, break a Tartaros gate, down the Underworld King or the Dorma Anim is announced to the whole server and kept for good. Creative and spectator players never claim one, and neither does anybody through a staff command (`/fc rank set`, `/fc xp add`, `/fc reward`); `/firsts reset <key>` clears a mistake.
- **Founding Guilds:** the first 4 guilds founded with `/guild create` are announced and listed in `/firsts`. A guild that ends frees its place for the next one founded.
- **Weekly bounty (`/bounty`):** always on. Each week (Monday to Sunday, UTC) one hunt for everyone, shown on the request board too; finishing it pays Jewel and XP once a week.

## Week before launch

1. Release build: run the Release workflow with Evan's or Brad's yes. Put the server ZIP on the host, and add the other mods from its `mods/required-mods.txt` to the host's `mods/` (the Apex auto-upload only sends FairyCraft and Architectury).
2. Rerun the bot playtest (`.github/workflows/playtest.yml`) on the release build: every spell casts, no crash, no block changed, server ZIP boots.
3. Real join test on the host: one Mac and one Windows player import the CurseForge ZIP, join, cast, enter each realm, rejoin. Check `latest.log` on both sides for errors.
4. Upgrade test: open a copy of the current world with the new build; levels, Arsenal, loadouts and realm progress survive.
5. Realm setup on the real world, in the order in COMMANDS.md (Spirit World, Tartaros with `/tartaros runs prepare` at a quiet time, then Edolas).
6. **Places and safe land:** run `/fc quest setup` and wait for `/fc quest setup status` to say it is done. Then stand at spawn and run `/zone create spawn safe radius <blocks>`, big enough for the whole walled city, so nobody is attacked while joining. Check it with `/zone show spawn`.
7. **World border and chunks:** Fiore is about 9,000 blocks across and wild land has to start beyond it, so the border must be at least 16,000 wide: `/worldborder center 0 0`, then `/worldborder set 16000`. Pre-generate the same area: `/chunky center 0 0`, `/chunky radius 8000`, `/chunky start`. That is about a million chunks, so let it run for a night or two with nobody online and check free disk space first (plan for 10 GB or more). `/chunky pause` and `/chunky continue` stop and resume it. FTB Essentials' `/rtp` lands between 5,000 blocks out and the border by itself.
8. Backups: the server backs the world up by itself every 6 hours and keeps 4 (`/staff backup status`, `/staff backup every <hours>`). Copy them off the host now and then. Restore one to a copy once to prove it works.
9. Whitelist on (`white-list=true`) while friends and staff test; turn it off for the public opening.
10. Staff: `/op` only for trusted staff. Show them `/staff`, `/report` and the block log with its rollback (COMMANDS.md).

## CurseForge

CurseForge checks every pack by hand and doesn't allow other people's mods inside the ZIP. The release asks CurseForge for all of those by number, Architectury too. Four of our own mods are still inside the ZIP: FairyCraft itself, Jewel Economy, Brightmarch Merchants and Brightmarch Living.

1. The owner of each mod makes a CurseForge project for it (Minecraft, Mods, NeoForge 1.21.1) and uploads its jar.
2. When a page is approved, move that mod in `pack/mods.json` from `bundled` to `curseforge` with its project and file number. The release then leaves the jar out of the pack by itself.
3. Upload the pack ZIP as a modpack once no jar is left in `overrides/mods`.

## Opening in stages

200 players at once has never been tried, so raise `max-players` step by step. Go up only after an evening with the server nearly full, `/spark tps` near 20 and no crash.

| Step | `max-players` | Memory to start with | When |
| --- | ---: | --- | --- |
| 1 | 20 | 8 GB | Friends night, whitelist on |
| 2 | 50 | 10 GB | Public opening, whitelist off |
| 3 | 100 | 12 GB | After a good first weekend |
| 4 | 200 | 16 GB | After step 3 held at 20 TPS |

The memory numbers are a starting guess, not a measurement; `/spark health` shows what is really used. A fast processor matters more than memory, because one core does most of the work.

## Launch day

1. Morning: restart, check TPS with `/spark tps`, start a profile with `/spark profiler start`.
2. Post the download link, this page's "what players get" list and the bug report template (version, what you did, `latest.log`).
3. Evening opening ceremony, the Edolas rift: around the guild building run `/edolas rift region <from> <to>`, `/edolas rift rehearse`, then `/edolas rift schedule <minutes>` and announce the time.
4. Trailer: the 2-minute highlight reel from the playtest (`playtest/highlights-every-school.mp4` in the project files), or better, a 30-second capture on a real graphics card.

## After launch

- **Updates:** every player must have exactly the server's version and is told so when it differs. Release at a quiet hour, say so a day ahead, and update the server only when the new pack can be downloaded.
- Read `/spark profiler` results after the first hour; lower view distance (8) or simulation distance (6) only if TPS drops under 18.
- Collect bug reports for a hotfix release; never skip the playtest rerun before it.
