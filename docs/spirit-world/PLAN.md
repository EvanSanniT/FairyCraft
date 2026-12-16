# The Celestial Spirit World: build plan (draft)

An extra dimension for the FairyCraft server, built to match Phase 5 step 5.8 ([phase-5-plan.md](../magic/phase-5-plan.md)). The research and design are in the deck *The Celestial Spirit World* (shared separately).

**Server rules for every step:**
- It is a server dimension: everything works for many players at once.
- Staff control it with commands, and no coordinates are hard-coded except the dimension's own arrival point.
- Saves keep working.
- The tick and frame budgets from look-update.md hold.
- Builds are original, NPCs have descriptive titles (never character names), and move names are canon.

## Canon it follows
- One day in the Spirit World is three months in the human world (Ch. 262 / Ep. 153).
- A place of peace and of spirits' homes, ruled by the Celestial Spirit King.
- Spirits recover there.
- Lucy's team were the first humans invited inside.

## Steps

| Step | What | Status |
|---|---|---|
| **S1.1 The realm** | Starlit void dimension (`arcaneguilds:spirit_world`, fixed night, ambient light). A temporary Gate Plaza. `/spiritworld enter/leave` for Celestial Spirit mages, `send/open/close/rebuild` for staff. Place of peace: no damage of any kind (only `/kill`), falling players caught and set back on the plaza, builds protected from non-creative players. Leaving tells you how much human-world time "passed" (1 Spirit Day = 20 real minutes = three months). | done (local) |
| S1.2 Gate Plaza and Hall of the King | Real builds made by code in `tools/art/spirit/make_spirit.py` (original art). **Gate Plaza:** a floating island with a twelve-ray star inlay, the Celestial Gate (a golden ring crowned by a key's bow), 12 lantern pedestals and floating shards. **Hall of the King:** across a 42-block bridge, with twin towers, a star window over the door, column rows, a starlight vault, a rose window and a giant-scale throne on a four-step dais, and the pact altar in front. Placed on first arrival and re-placed when `layout.json`'s version goes up. Previews are in `docs/spirit-world/img/`. **Detail pass (layout version 2):** the plaza gained a balustrade, twelve Zodiac shrines with floating golden keys in each sign's colour, a lit water ring round the centre, a three-deep jewelled Gate on stepped bases, crystal spikes and hanging lanterns below, and two gold rings orbiting the island. The hall gained buttresses with pinnacles, gold ribs and a lantern spire on the vault, tall banded spires on the towers and turrets at the back, a portico, a gold-edged path, gardens and fountains, a bridge gateway and balusters; inside, railed galleries with stairs and banners, chandeliers, a star-studded nave floor, a canopy over the throne, and twelve sign-coloured candles round the pact altar. | done (local) |
| S1.2b Starfield sky | **done (local).** `world/spirit/client/SpiritSky` replaces the vanilla sky in the Spirit World (a `renderSky` HEAD hook on both loaders; vanilla clouds are hidden there): an indigo dome with a violet horizon glow, a painted nebula band with a dust of faint stars (`tools/art/spirit/make_sky.py`), 2,600 twinkling stars, the twelve Zodiac constellations traced in gold (`SkyChart`, original stick figures), a gold halo overhead with a bead per sign, and falling stars. The chart turns once per Spirit Day. Reduced motion stops the twinkle and the falling stars. The biome's fog and the terrain fog now match the horizon. Open: 1.64 ms a frame on a software renderer (budget 0.5 ms); measure on a real GPU. | done (local) |
| S1.3 The training stay | One Spirit Day (20 real minutes, may be split over visits) a real week (Monday to Sunday, UTC) pays "three months of training": 1.5 levels' worth of XP at the mage's level *(Claude's number)*. A progress line every minute, a title and sound on completion, and the week's progress in `/spiritworld`. Per player, so many can train at once. | done (local) |
| S1.4 Twelve Zodiac Isles | **done (local).** Twelve isles, made by code (`tools/art/spirit/isles.py`, original art), float out from the plaza along their shrines' directions (the two that would hit the Hall flank its far end). Each has a gold return ring, a lawn with a star inlay, a pavilion for its host, the sign's glyph in gold, stepping stones climbing to a gold perch, and its own character (wool clouds and horn curls, standing stones, twin towers, tide pools, a sun terrace, a garden, a great balance, a stinging arch, an archery range, crags, an urn and canals, two fish ponds). **Travel:** stand on a sign's shrine on the plaza to go to its isle; walk through the ring to come back. A fall on or near an isle sets you back on it. **Hosts:** `zodiac_host`, a robed figure of starlight in the sign's colour with a twelve-bead halo, titled "Keeper of the Ram" and so on; never saved, put back when someone is near. **Trials** (right-click the host): Star Chase (8 stars, any order, 90 s), Star Path (8 stars in order up the stones, 80 s), Falling-Star Vigil (hold the lawn 40 s, step out of the rings; 3 hits or leaving ends it; knockback only, never damage). A clear earns the sign's **star mark** (saved with the player, `ZodiacIsles.hasMark` for Star Dress in Phase 4) and 800 XP the first time; later clears record a best time. Commands: `/spiritworld marks [player]`, `/spiritworld trial abandon`, staff `/spiritworld isle <sign> [player]`. Previews: `img/zodiac_isles.png`, `img/ingame-isles.png`. | done (local) |
| S1.5 Silver Garden and Banquet Terrace | Daily chores for a chance at a silver key; one feast per stay for a long training buff. | |
| S1.6 The King's pact | With magic: offer a gold key at the Hall (locked for 7 real days) for one Meteor Blade strike anywhere in Earthland. Sealing Stones (5.7) block it. | needs magic side |
| S1.7 Celestial gate entry | Replace the command entry with a gate ritual using a gold key; a Celestial mage can bring a party. | |

## Open questions (for Evan and Brad)
- Entry: a gate block, a key ritual, or both?
- Length of a Spirit Day and the XP for "three months".
- Anime-only content (Eclipse event, Polaris, Deneb)?
- Ophiuchus as a 13th gold key?
