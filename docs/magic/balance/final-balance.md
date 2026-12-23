# Final spell balance (Phase 4 Part 9)

Evan's rule: fix specific spells, no global nerfs. Slayer magic is hard to get, so it stays a little stronger.

## How it was measured

`SparringSim` now tries 40 loadouts per school (was 5) and 120 duels per pair (was 30). It also counts burns, poison,
damage over time from binds, blindness and slows, which it used to ignore. The numbers below average four runs with
different random seeds.

The bots only cast spells. They don't use Weapon Arts, armour, element eating or power-ups, and they fight at mid range,
so short-range schools (Requip, Beast, Titan) do better with real players than the table says.

| | Before | After |
| --- | ---: | ---: |
| Matchups won by one side more than 75% of the time (of 703) | 128 | 45 |
| Weakest school | 24% | 37% |
| Strongest school | 70% | 66% |

## What changed

- **Slows are not stuns.** The "cooldown is 3 times the hold" rule also caught spells that only slow, so an 11-damage slow
  bolt had a 9 second cooldown. Slows now use 1.5 times their length. Real holds keep 3 times and 6 seconds.
- **Five spells were too strong** and hit softer.
- **64 spells in weak schools were too weak** and hit harder. Most were priced for a 1 second cooldown and never
  made up for the longer cooldown floors.

"Base cooldown" is what the file says; the floors in `balance.json` can make the real one longer.

## School win rates

| School | Before | After |
| --- | ---: | ---: |
| shadow_dragon_slayer | 69% | 66% |
| animal_soul | 70% | 65% |
| demon | 57% | 65% |
| arc_of_embodiment | 66% | 64% |
| poison_dragon_slayer | 66% | 63% |
| fire_dragon_slayer | 67% | 61% |
| lightning_god_slayer | 64% | 59% |
| celestial_spirit | 62% | 58% |
| memory_make | 58% | 57% |
| sky_dragon_slayer | 60% | 56% |
| white_dragon_slayer | 60% | 56% |
| fire_god_slayer | 60% | 54% |
| guns_magic | 57% | 54% |
| iron_dragon_slayer | 57% | 52% |
| heavenly_body | 57% | 52% |
| lightning_dragon_slayer | 54% | 52% |
| crash | 56% | 51% |
| card_magic | 50% | 51% |
| ice_make | 48% | 50% |
| sky_god_slayer | 54% | 49% |
| script_magic | 45% | 49% |
| water | 51% | 48% |
| arc_of_time | 45% | 47% |
| seith_magic | 44% | 47% |
| wind | 48% | 45% |
| fire | 33% | 44% |
| ice_devil_slayer | 40% | 43% |
| earth | 31% | 42% |
| edolas_staves | 24% | 42% |
| sensory_link | 27% | 42% |
| high_speed | 46% | 42% |
| solid_script | 42% | 41% |
| gravity_sword | 39% | 41% |
| teleport | 44% | 40% |
| sword_magic | 38% | 40% |
| lightning | 36% | 39% |
| beast | 41% | 38% |
| titan | 33% | 37% |

## Spells

| Spell | School | Damage | Mana | Base cooldown (ticks) |
| --- | --- | ---: | ---: | ---: |
| Animal Soul: Feather Shot | animal_soul | 12 → 7 | 8 → 5 | 45 → 42 |
| Animal Soul: Quill Flick | animal_soul | 14 → 7 | 9 → 5 | 48 → 43 |
| Arc of Embodiment: Glass Hound | arc_of_embodiment | 16 → 13 | 6 | 31 → 25 |
| Darkness Stream | demon | 12 → 9 | 9 | 20 → 15 |
| Animal Soul: Rabbit Kick | animal_soul | 12 → 9 | 9 | 20 → 15 |
| Static Net | lightning | 10 → 16 | 9 | 20 → 32 |
| Branching Current | lightning | 10 → 16 | 11 | 17 → 27 |
| Bedrock Stamp | earth | 10 → 16 | 9 | 21 → 34 |
| Rock Mountain | earth | 12 → 16 | 10 | 20 → 27 |
| Giant: Hammer Fist | titan | 10 → 16 | 9 | 20 → 32 |
| Giant: Wide Palm | titan | 10 → 16 | 11 | 17 → 27 |
| "Sink" Kata | gravity_sword | 10 → 16 | 11 | 17 → 27 |
| Heavy Draw | gravity_sword | 10 → 16 | 9 | 20 → 32 |
| Requip: Axe Cleave | sword_magic | 10 → 16 | 9 | 20 → 32 |
| Basalt Half-Dome | earth | 12 → 16 | 7 | 28 → 37 |
| Giant: Ground Pound | titan | 12 → 16 | 10 | 23 → 31 |
| Giant: Basin Slam | titan | 15 → 24 | 10 | 22 → 35 |
| Crimson Firestorm | fire | 12.5 → 24 | 9 | 23 → 44 |
| Eight-Layered Magic Circle: Lantern Vault | edolas_staves | 15 → 24 | 10 | 23 → 37 |
| Giant: Hammer Sweep | titan | 11 → 15 | 9 | 19 → 26 |
| Giant: Palm | titan | 11 → 15 | 9 | 20 → 27 |
| Giant: Knuckle Rain | titan | 11 → 15 | 9 | 21 → 29 |
| Maguilty Bloom | sensory_link | 10 → 15 | 9 | 20 → 30 |
| Maguilty Convergence | sensory_link | 10 → 15 | 7 | 27 → 40 |
| Maguilty Pulse | sensory_link | 11 → 15 | 10 | 20 → 27 |
| Maguilty Rain | sensory_link | 12 → 15 | 10 | 21 → 26 |
| Storm Cell | lightning | 10 → 15 | 11 | 17 → 26 |
| Lightning Magic: Chain Bolt | lightning | 10 → 15 | 9 | 20 → 30 |
| Supreme King Rock Crush | earth | 11 → 15 | 10 | 20 → 27 |
| Incandescent Halo | fire | 10 → 15 | 11 | 17 → 26 |
| Searing Brand | fire | 10 → 15 | 9 | 20 → 30 |
| Requip: Spear Rain | sword_magic | 11 → 15 | 9 | 22 → 30 |
| Requip: Blade Wheel | sword_magic | 11 → 15 | 10 | 20 → 27 |
| Requip: Whip Lash | sword_magic | 11 → 15 | 10 | 20 → 27 |
| Maguilty Tangle | sensory_link | 4 → 6 | 11 | 15 → 22 |
| Maguilty Chain | sensory_link | 4 → 6 | 8 | 20 → 30 |
| Illusion Magic | edolas_staves | 4 → 6 | 8 | 20 → 30 |
| Quicksand Grip | earth | 4 → 6 | 8 | 20 → 30 |
| Flame Coil | fire | 4 → 6 | 8 | 20 → 30 |
| Requip: Bladed Pinwheel | sword_magic | 4 → 6 | 8 | 21 → 32 |
| Sensory Link | sensory_link | 3 → 6 | 8 | 20 → 40 |
| Three Spread Sensory Link | sensory_link | 3 → 5 | 11 | 14 → 23 |
| Link Snare | sensory_link | 3 → 5 | 10 | 20 → 33 |
| Sleep Magic | edolas_staves | 3 → 5 | 10 | 20 → 33 |
| Thunder Snare | lightning | 3 → 5 | 10 | 20 → 33 |
| "Anchor" Kata | gravity_sword | 3 → 5 | 10 | 20 → 33 |
| Maguilty Second Pulse | sensory_link | 10 → 15 | 8 | 22 → 33 |
| Giant: Shoulder Charge | titan | 10 → 15 | 9 | 19 → 28 |
| Giant: Grip | titan | 10 → 15 | 8 | 20 → 30 |
| Yellow Fire | fire | 11 → 15 | 9 | 20 → 27 |
| Blue Fire | fire | 11 → 15 | 9 | 20 → 27 |
| Wickline | fire | 11 → 15 | 6 | 30 → 41 |
| Boulder Throw | earth | 11 → 15 | 9 | 20 → 27 |
| Gravel Bolt | earth | 11 → 15 | 6 | 30 → 41 |
| Bolt Spear | lightning | 11 → 15 | 9 | 20 → 27 |
| Grounded Circuit | lightning | 11 → 15 | 11 | 16 → 22 |
| Requip: Hammer Fall | sword_magic | 11 → 15 | 9 | 20 → 27 |
| Seven-Layered Seal | edolas_staves | 11 → 14 | 9 | 20 → 25 |
| Mirage Needle | edolas_staves | 11 → 14 | 6 | 28 → 36 |
| Giant: Shoulder Drop | titan | 13 → 16 | 13 → 9 | 12 → 21 |
| Maguilty Lash | sensory_link | 13 → 15 | 8 | 20 → 23 |
| Shared Wound | sensory_link | 13 → 15 | 9 | 18 → 21 |
| Maguilty Crosslink | sensory_link | 13 → 15 | 6 | 27 → 31 |
| Giant: Shadow | titan | 13 → 15 | 8 | 20 → 23 |
| Forked Flash | lightning | 7 → 13 | 9 | 18 → 33 |
| Lightning Body | lightning | 7 → 13 | 8 | 20 → 37 |
| Conductor Line | lightning | 7 → 13 | 6 | 28 → 52 |
| Spark Lance | lightning | 7 → 13 | 6 | 28 → 52 |
| Giant: Pebble Flick | titan | 7 → 13 | 8 | 20 → 37 |
