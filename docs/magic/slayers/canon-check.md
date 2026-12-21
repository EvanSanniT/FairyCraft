# Slayer canon check (Phase 4 Part 6)

Every Dragon, God and Devil Slayer move (386) was checked against its canon kind: Roars are breath cones,
Iron Fists are punches, Wings sweep wide, Claws and Fangs rake, Horns are charging headbutts.
The fixes live in `tools/data/slayers_p6.py` (`apply_slayer_fix`, called from the audit generator).

## Fixed in the first pass (PR 180)

| Move | Was | Now |
|---|---|---|
| Fire / Lightning / White Iron Fist, Crimson Lotus Fist, Breakdown Fist, Zeroth Destruction Fist | strike 4 blocks away | lunge + punch |
| Fire / Sky Wing Attack, Twilight Wing | narrow | 75° sweep per side |
| Brilliant Flame (Fire, Lightning Flame) | small shot | big thrown fireball, 5-block blast |
| Fire / Sky Crushing Fang | strike | wide claw swipe |
| Fire Dragon's Sword Horn | strike | launching headbutt |

## Fixed in this pass

| Move | Was | Now |
|---|---|---|
| Sky Dragon's Roar (canon) | a dash | breath cone like Fire Dragon's Roar |
| Shadow Dragon's Hollow Roar | point-blank fist, 17 damage | breath cone, 11 damage |
| Thundercoil Roar, Lightless Roar, Full-Spectrum Roar (items) | point-blank fist | breath cone, 11 damage |
| Poison Dragon's Sharp Horn (canon) | 4-block strike with the Ice Devil fist look | launching headbutt, own poison look |

All Roars share the roar look (`dragon_roar`) with their own element tint. Damage, cost and cooldown were refit
into the balance band by the audit tune; the Part 4 floors still apply on top.

## Kept on purpose (original spells, creative variants)

- Wing spells that are a strike or dash: Blackwing Slice, Midnight Wings, Umbral Wing Rush, Thunderwing,
  Ashen Wing, Dazzling Wing, Waxwing Flash.
- Thrown claw or fist originals: Burning Backfist, Spitting Claw, Hornstrike, Shadow Dragon's Dusk Talon.
- Starter moves stay as they are (slot 1 single target, slot 2 area, the kit rule).

## Tests

`SlayerCanonTests`: Iron Fist lunges, Wing Attack hits 60° off-aim, Brilliant Flame bursts wide,
every Roar is a cone, Sky Dragon's Roar reaches a foe 8 blocks away without moving the mage.
