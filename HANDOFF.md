# Handoff: film tool for marketing videos (`claude/project-thread-os6zto`)

Evan asked (Dec 28 2026) for short story videos like other servers make, with and without BSL shaders.

## Done
- Film camera inside the game (`neoforge/.../film/Film.java` and the `Film*Mixin` classes), only on with `-Dfairycraft.film`.
- Cutting scripts and one script per shot in `tools/film` (start with its README).
- Video "Dragon Slayer": second take after Evan's notes (livelier voice, server's texture pack, Natsu skin, played like a person). Done without shaders; the BSL version is being filmed.

## Tests
- `:neoforge:compileJava` and `:neoforge:runFilmClient` work, and every shot was filmed with this code. The GameTests and unit tests were not run.

## Next
- Put the server IP on the end card (`IP` in `tools/film/edit.py`) once Evan sends it.
- Evan kept "Dragon Slayer" for the voice and captions (not the new names from PR 288).
- The texture pack on main holds 48 old `assets/arcaneguilds` pictures that cover the mod's own. Evan was asked if it should be fixed.
- Nothing here needs to go to `main` for the videos. No pull request is open.
