# HANDOFF: Step 2.8, roles, 5-star mastery and bigger numbers

Status: **built by Claude; waiting on CI** (branch `magic/step-2.8-roles` from main 4ac0cbc, 2.4-2.7 merged, none released).
Read AGENTS.md first; push WIP checkpoints often. Scope: magic system only.

Evan picked recommendations 1, 2, 3 and 5 after step 2.7 (Dec 9 20:40 UTC):
1. **Roles** (Evan Dec 9 19:46-19:48): every magic has one, and every mage can still hold their own in a fight.
   - School JSON `"role"`: attacker (Fire, Requip, Demon, Heavenly Body, Guns, Gravity Sword, Ice-Make), tank (Earth,
     Beast, Titan), speed (High Speed, Teleport, Wind, Lightning, Animal Soul), control (Water, Dark Écriture, Seith,
     Edolas), support (Sensory Link, Celestial, Card, Solid Script). `kit/MagicRole`, `MagicKits.role(...)`.
   - Small edges (constants in MagicRole): attacker spells +10% damage (Casting.hitRaw), tank takes 10% less
     (Power.scaleIncoming), speed +10% movement (Power.syncAttributes), control spell hits slow 0.5 s (hitRaw),
     support Mana regen x1.25 (Stats.regenMultiplier).
   - Stat weights reshaped so each school's top weight is a role stat; KitRules flags an off-role top stat.
   - Shown: Ledger details chip + help line, K menu Character tab line.
2. **Mastery 5 stars** at 50 / 200 / 500 / 1000 / 2000 uses (`Mastery.STAR_USES`); moves still grow at 2 stars (200 uses).
   HUD shows up to 5 pips.
3. **Bigger numbers**: `power.json` `"display_scale": 10`; every number players read (HP, Mana, costs, damage numbers,
   stat tooltips, biggest hit) is shown x10 via `Power.shown(...)` / `PowerConfig.shown(...)`. The math stays small
   because Minecraft caps max health at 1024. Size card (x10 / x100 / keep) still open with Evan: x100 = change the
   one number.
5. **Grows-into preview**: Techniques cards name the move a starter grows into ("→ Ice-Make: Lance") with a bar to
   200 uses; tooltip says "Grows into X at ★★ (N uses to go)".

Tests: `Step28RulesTest` (JUnit), Step27 tests moved to the new star counts, StatsTest x10 text.
Next: CI green, bench screenshots (menu / ledger / hud), PR, merge card.
