# Handoff: film tool for marketing videos (`claude/project-thread-os6zto`)

Evan asked (Dec 28 2026) for short story videos like other servers make, with and without BSL shaders.

## Done
- Film camera inside the game (`neoforge/.../film/Film.java` and the `Film*Mixin` classes), only on with `-Dfairycraft.film`.
- Cutting scripts and one script per shot in `tools/film` (start with its README).
- Video "Dragon Slayer": finished without shaders. The BSL version is being filmed.

## Tests
- `:neoforge:compileJava` and `:neoforge:runFilmClient` work, and every shot was filmed with this code. The GameTests and unit tests were not run.

## Next
- Put the server IP on the end card (`IP` in `tools/film/edit.py`) once Evan sends it.
- Evan picks "Dragon Slayer" or the new names from PR 288 for the voice and captions.
- Nothing here needs to go to `main` for the videos. No pull request is open.
