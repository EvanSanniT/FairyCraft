# Step 2.0: Phase 1 behaviour checklist

Evan (Dec 8 2026): before Phase 2, every Phase 1 move must work the way it looks. Ice-Make: Shield is the reference. Written by Claude from `main` @ 0.8.5 (`Casting.java`, move JSON). Gemini fixes the code and adds the tests; every row needs a passing GameTest (batch `behaviour`) on both loaders.

## Rules for every move

| # | Rule | Today (from the code) |
| --- | --- | --- |
| R1 | Spells stop at the first solid block. | Done: `clip()` / `lane()` use `ClipContext.Block.COLLIDER`. Test it per move shape (bolt, lane, strike, burst, summon). |
| R2 | Spells stop at an enemy magic wall and the wall takes the hit. Own spells pass own walls. | Done for lanes and bolts via `wallHit()` (all `Guard`s). Check bursts: `burst` targets use a line-of-sight `clip` per target (≈ line 951), so a wall between the burst centre and a target must protect it. Test. |
| R3 | A spell hits what it touches: the first body in its path, not one behind it. | `lock()` picks the nearest target on the line. Test: two dummies in a line, only the front one is hit by single-target bolts. |
| R4 | Walls are solid: players and mobs can't walk through, arrows and enemy spells stop. | **Fixed & tested:** All 5 barriers (Ice-Make: Shield, Iron Rock Wall, Solid Script: Guard, Dark Écriture: Reflection, X Formation) now raise solid `IceWallPart` columns (`BehaviourTests.r4AllWallsAreSolid`). |
| R5 | Traps hold the target in place for their full duration, players and mobs alike. | **Fixed & tested:** Water Lock (`60 t`), Purple Net (`40 t`), and Gravity Change (`40 t`) pin both players and mobs every server tick (`BehaviourTests.r5TrapsPinBothPlayersAndMobs`, `move04`, `move07`, `move27`). |
| R6 | Armour forms reduce damage while held. | **Fixed & tested:** Storm Mail cuts arrows and enemy spells (`60%`) and knocks melee back; Lizardman cuts melee (`50%` + thorns) & other (`75%`); Satan Soul cuts incoming hits (`75%`) (`BehaviourTests.r6FormsAndAurasCutIncomingSpellsAndAttacks`). |
| R7 | No move ever places or breaks blocks. | **Tested (`BehaviourTests.r7NoMovePlacesOrBreaksBlocks`).** |
| R8 | **Spells crash into each other** (Evan, Dec 8 19:46). Two enemy spells that meet in the air clash: the stronger one carries on weakened by the weaker one's damage, equal ones both burst. | **Implemented & tested:** Bolt and lane moves travel as server-side `SpellShot`s (~40 blocks/s) in `CasterState`, testing segment-vs-segment capsule collisions via `SpellGeometry.closestSegments` (`BehaviourTests.r8EqualBoltsBurstAndStrongerCarriesOn`, `r8PartySpellsNeverClashAndBurstsDoNotClash`). Strikes and bursts do not clash; own and guildmate spells never clash. |

## Per move

| Move | Magic | Looks like | Must do | Fix? |
| --- | --- | --- | --- | --- |
| Ice-Make: Eagle | Ice-Make | flock of ice birds | bolt, stops at walls/blocks | test |
| Ice-Make: Shield | Ice-Make | ice wall | the reference wall: solid, breaks on 2nd hit, vanishes on another cast | test |
| Ice-Make: Lance, Snow Dragon | Ice-Make (pool) | lances / dragon lane | lane stops at walls | test |
| Water Lock | Water | water sphere around target | target can't move for 60 t (players too), damage every 20 t | **fix: pin players** |
| Water Slicer | Water | cutting blades | lane, up to 6 targets, stops at walls | test |
| Purple Rain | Fire | purple flame bullets | bolt; colour stays purple | test |
| Purple Net | Fire | ring of fire that traps | everyone inside can't leave the ring for 40 t | **fix: real hold** (pin or ring barrier) |
| Storm Shred | Wind | wind blades | bolt | test |
| Storm Mail | Wind | wind armour | cuts arrows **and enemy spells**, throws melee back | **check spells** |
| Lightning Magic, Thunder Palace | Lightning | bolt / trap field | bolt; Palace hits after its delay only inside the field | test |
| Iron Rock Spikes | Earth | spikes from the ground | hits only a target standing on ground; no blocks placed | test |
| Iron Rock Wall | Earth | rock wall | solid, blocks bodies, arrows and spells | test |
| Black Wing: Moon Flash, Heaven's Wheel: Blumenblatt | Requip | slash / sword ring | strike or burst; walls protect | test |
| Explosion Cards, Thunderbolt's Fate | Card | thrown cards / lightning card | bolt / burst | test |
| Homing Shot, Tornado Shot | Guns | bullet / spiral lane | bolt / lane; homing still stops at walls | test |
| Beast Arm: Iron Bull | Beast | punch | short strike | test |
| Beast Soul: Lizardman | Beast | partial form | damage cut while held | test |
| Satan Soul, Soul Extinctor | Demon | partial form with wings / dark orb | form cuts damage and glides; Extinctor only in form | **check cut** |
| Open Gate: Leo, Aquarius | Celestial | spirit strike / wave | single / burst, walls protect | test |
| Solid Script: Fire | Solid Script | word FIRE flies | bolt | test |
| Solid Script: Guard | Solid Script | wall of letters | solid like Iron Rock Wall | test |
| Dark Écriture: Pain | Dark Écriture | rune on target | damage over time | test |
| Dark Écriture: Reflection | Dark Écriture | rune barrier | **solid** barrier, sends the 1st hit back | **fix: solid parts** |
| Animal Soul: Cat, Penguin | Animal Soul | claw / belly slide | strike / burst | test |
| Line Formation, X Formation | Seith | dolls fire / doll wall | bolt; X Formation **solid** for 3 hits | **fix: solid parts** |
| Ground Shattering Wave, Sacred Song | Edolas staves | ground wave / circles | strike / burst | test |
| Undrawn Slice Kata, Gravity Change | Gravity sword | slash / gravity field | strike; Gravity Change holds targets down for its duration | **fix: real hold** |
| Altairis, Grand Chariot | Heavenly Body | dark sphere / star burst | bolt / burst | test |

## Also in step 2.0
- Ledger: no drop-shadow smear (done, fbd11c2), tidier layout (WIP 2790dd3). `AutoBench` captures `ledger` screenshots at GUI scale 2, 3, and 4 (compact width `< 410`, browse & details).
- Fire colours per move (Evan, Dec 8): `purple_rain.json` keeps `#B04BFF`; `purple_net.json` sets `#B04BFF` with `#FF5522` red-orange outer ring (`KitShapes.purpleNet`, tested in `KitShapesTest`); `MoveDef.Fx` adds per-move `fx.tint` / `rainbow` across meshes, particles, impacts, and cast silhouettes (`KitRulesTest`).

## Reading
"Magic collision on" (Evan) = R1-R4 (spells hit what they touch, never pass walls or blocks) plus R8 (spells crash into each other), confirmed Dec 8 19:46.
