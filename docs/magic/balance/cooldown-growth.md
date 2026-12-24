# Shorter waits as you progress

Evan (Dec 23): attack and defense spells should have lower cooldowns as players progress, without changing the power balance. The same night he asked for them to go lower still, so the cuts below are the second, bigger set.

## The categories

Every spell already falls into one category by what it does (`FairFights.category`). `cooldown_growth` in `balance.json` is how much of its wait a category can lose in the end.

| Category | Spells | In the end | Usual wait at the start | Level 100 | Prestige III, Level 100 | Prestige X, Level 100 |
| --- | --- | --- | --- | --- | --- | --- |
| Quick shot (`poke`) | 26 | -35% | 1.5 s | 1.2 s | 1.1 s | 1.0 s |
| Single target | 761 | -50% | 1.5 s | 1.1 s | 0.9 s | 0.8 s |
| Area | 474 | -55% | 3 s | 2.2 s | 1.7 s | 1.5 s |
| Finisher | 36 | -55% | 10 s | 7.2 s | 5.6 s | 5.0 s |
| Shield or wall | 55 | -30% | 1.8 s | 1.6 s | 1.4 s | 1.3 s |
| Support (guards, heals, buffs) | 192 | -45% | 1.5 s | 1.1 s | 0.9 s | 0.9 s |
| Hold | 126 | none | 6 s | 6 s | 6 s | 6 s |
| Dodge and teleport | 103 | none | 1.5 s | 1.5 s | 1.5 s | 1.5 s |
| Form | 104 | none | 1 s | 1 s | 1 s | 1 s |

- **Holds** stay, so nobody can be held over and over. A slow still can't come back before 1.5 times its own length.
- **Dodges** stay, or strong mages could no longer be hit.
- **Second Origin Release** stays at 90 s (`fixed_cooldown`), as Evan settled it.

## How it grows

Progress is `runs / (runs + 1)`, where `runs` is the prestige plus the level out of 100. It never stops growing, and starting a new prestige at Level 1 never makes a spell slower.

A fair duel uses the lower level and prestige of the two for both mages. The Techniques menu shows the real wait.

## Why the balance stays

Two mages at the same point have the same shorter waits. Some schools gain more from casting often than others, so every school's player-versus-player dial was set again until its average win rate was back within about 7 points of where it was, at Prestige V and below (Script Magic at Level 100, Prestige I was 9 off and got one more fix). Monsters don't have dials, so in quests the shorter waits are a plain bonus.

These counts are from before the test bots had their free dodge key; the current ones are in [openings-and-combos.md](openings-and-combos.md).

Lopsided pairs out of 703 (75% or more), 80 duels a pair, against the balance before any of this:

| | Level 1 | Level 50 | Level 100 |
| --- | --- | --- | --- |
| Before Prestige I | 28, now 10 | 24, now 13 | 14, now 30 |
| Prestige I | 14, now 10 | 17, now 22 | 15, now 33 |
| Prestige III | 9, now 7 | 32, now 33 | 18, now 42 |
| Prestige V | 10, now 11 | 36, now 50 | 25, now 50 |

At Prestige X, Level 100 it is 55, now 102: small differences decide more in long fights between strong mages.

A mage who is ahead wins about as often as before:

| Ahead | Behind | Before | Now |
| --- | --- | --- | --- |
| Level 60 | Level 50 | 70% | 72% |
| Level 100 | Level 50 | 100% | 100% |
| Level 50, Prestige I | Level 50 | 66% | 74% |
| Level 50, Prestige III | Level 50, Prestige I | 98% | 98% |
| Level 50, Prestige V | Level 50, Prestige III | 66% | 66% |
| Level 50 | Level 40 | 65% | 66% |

Making each hit weaker as the wait shrinks was tried too. It moved the schools further apart, not closer, because punches, weapons and spirits don't shrink with it.

`CooldownGrowthTest` guards the rules.
