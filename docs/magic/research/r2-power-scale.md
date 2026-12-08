# R2: mob health and the mage power scale (step 2.2)

Researched 2026-12-08 by Claude. Numbers are for Minecraft Java 1.21.1.

## Toughest vanilla mobs (max health)

| Mob | Max health | Melee damage | Note |
| --- | --- | --- | --- |
| Warden | 500 | 30 | boss-level |
| Wither | 300 | ranged | boss |
| Ender Dragon | 200 | | boss |
| Iron Golem | 100 | 15 | toughest non-boss |
| Ravager | 100 | 12 | toughest non-boss |
| Elder Guardian | 80 | 8 | mini-boss |
| Piglin Brute | 50 | 7 | |
| Hoglin | 40 | 6 | |
| Breeze | 30 | | |
| Creeper, zombie, skeleton | 20 | | |

Source: [wikily.gg mob health and damage](https://wikily.gg/minecraft/charts/mob-health-and-damage). Damage on Normal difficulty; the page does not state the difficulty, so treat damage as approximate.

**So a starter hit of 100 per target one-shots every non-boss vanilla mob** (Iron Golem and Ravager are the ceiling). Treat Warden, Wither, Ender Dragon and Elder Guardian as bosses.

## Attribute limits (NeoForge docs, 1.21)

| Attribute | Default | Range |
| --- | --- | --- |
| max_health | 20 | 1 to **1,024** |
| attack_damage | 2 | 0 to 2,048 |
| armor | 0 | 0 to 30 |
| armor_toughness | 0 | 0 to 20 |
| movement_speed | 0.7 | 0 to 1,024 |
| scale | 1 | 0.0625 to 16 |

Source: [NeoForge docs: attributes](https://docs.neoforged.net/docs/1.21.4/entities/attributes).

## Recommendation for the health cap

Mage health starts at 500 and grows with the Health stat, which would pass 1,024 at high levels. Two ways:

1. **Raise the cap (recommended).** A small mixin on each loader raises `max_health`'s upper bound (as the AttributeFix-style mods do) to, for example, 100,000. Everything else (regeneration, potions, armor, other mods) keeps working, and we already hide the vanilla hearts behind the side panel's number. Risk: other mods that draw hearts draw too many; the panel replaces them anyway.
2. **Stay under 1,024.** Design Health so a Prestige V mage tops out near 1,000. Simpler, but leaves little room above the 500 base.

Armor stays vanilla (capped at 30); mage Defense is our own damage reduction, applied in the damage hook, not through the armor attribute. Titan (Giant) can use `scale` for its partial and full giant forms.

## Proposed mage scale (tunable, Evan to confirm)

- Starter hit 100+ per target; AoE starters 100+ per target as well, so every starter clears normal mobs.
- Mage health 500 at Lv 1; fists 25; +20% speed.
- Bosses: ×10 health when a mage is within 64 blocks at spawn (config), or always on mage servers (config).
- PvP: mage-on-mage damage ×0.25, so a 100 hit is 25 against 500 health (about 20 hits, 15 to 30 s at a 1 s cooldown).
- Magic Deficiency: vanilla stats, current health scaled to the 20 max.
