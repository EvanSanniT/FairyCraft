# Catch your breath: no endless chains

Evan, Jan 1 2027: "iron dragon slayer spells are easy to spam, i thought we fixed this already".

## What was wrong

- **Attacks.** The anti-spam work (Fair Fights) gives every spell its own wait, and all spells share a 0.4 s gap. Nothing counted the chain: with four attacks a mage of any school could cast 1.2 to 1.9 spells a second until the Mana ran out, 30 to 90 seconds later. The later update that shortens waits with progress made it easier still.
- **Armour.** Iron Dragon's Scales last 3 s and came back after 1 s or less, so the armour never dropped. Every school with an armour or buff aura had the same hole (up for 2 to 12 times its own wait).

## The rules now

| Rule | Number | Where |
| --- | --- | --- |
| Attacks a mage can chain | 4 (a poke counts as half) | `breath.spells`, `breath.poke` |
| Time to get one attack's breath back | 1.2 s, down to about 0.8 s far into prestige | `breath.rest_ticks`, `breath.growth` |
| An armour or buff aura's wait | at least 1.5 times as long as it lasts | `FairFights.GUARD_COOLDOWN` |

A dodge at the last moment, with a hit no more than 0.4 s away, gives one attack back (`Casting.threatened`, `MagicData.catchBreath`).

Free of breath: dodges, teleports, shields, walls, armour, heals, forms and weapon arts. The spell bar shows the wait, and pressing early says "Catch your breath!".

All numbers are in `balance.json` `fair_fights`. Code: `FairFights.breath*`, `MagicData.breathLeft`, `Casting.startCast`. Tests: `BreathTest`.

## Win rates

The same bots duel with the same rule. The PvP dials were moved so that every school wins about as often as before, at Level 1, 50 and 100 and at Prestige 0, I and III.
