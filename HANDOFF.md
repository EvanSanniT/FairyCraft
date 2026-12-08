# HANDOFF: Step 2.2, power scale (ships in 0.8.8)

Status: **not started**. Spec by Claude, code by Gemini. Branch from main @ 7e77928 (step 2.1 merged).
Scope: magic system only (no quests, bosses, NPCs). Evan approved these numbers on Dec 8 (100 HP, x10 monster bonus).
Read AGENTS.md first. Push WIP checkpoints here often and keep this file current.

## Goal
Mages one-shot ordinary monsters, but a duel between two fresh mages is a 15 to 30 second fight
(8 to 10 clean hits each) where mana management decides it. No health above Minecraft's 1,024 cap, so no engine mixin.

## What to build
1. **One config file** `data/arcaneguilds/magic/power.json` (datapack, reloadable, loaded like the move JSON) with:
   - `mage_max_health`: 100 (vanilla 20). Applied as a permanent `MAX_HEALTH` attribute modifier with a fixed
     ResourceLocation id once the player has picked a magic (`MagicData.hasChosen()`); removed if magic is reset.
     Heal to full the first time it is applied. Survives relog, death and dimension change.
   - `monster_bonus`: 10.0. Spell damage x10 against any `Mob` that is NOT a player and NOT in the entity tag
     `arcaneguilds:bosses` (new tag: wither, ender_dragon, warden, elder_guardian).
   - `mob_damage_taken`: 0.5. Mages take half damage from mobs (not from players, not from fall/fire/void).
   - `fist_bonus_vs_players`: +4 attack damage (fists 5) and `fist_monster_bonus`: 4.0 (20 vs monsters, one-shots a zombie).
     Fists only (empty main hand); weapons keep vanilla damage.
   - `max_mana`: 100 (unchanged), used by `MagicData.maxMana()` instead of the literal.
2. **Move numbers.** Rescale the move JSON so starters do **10 to 14** against players and cost **8 to 10** Ethernano.
   Pool moves scale by the same ratio (damage about x2, cost about x0.5). DoTs and rain waves scale too.
   0-damage moves stay 0. Keep each school's role balance; the balance sheet test must stay green (update its targets).
3. **Where the bonus applies.** One helper, e.g. `Power.damageFor(ServerPlayer caster, LivingEntity target, float raw)`,
   called from `Casting.hit`/`hitRaw`/blast/area paths and from behaviors through the 2.1 context. Order:
   raw x `ServerSettings.damageMultiplier()` x `MageLevel.spellDamage` (still there until 2.3) x monster bonus.
   Clash maths (`Elements.resolveClash`) keeps using raw move damage, never the monster bonus.
4. **Health on the HUD.** Show mage health as a number (e.g. `86 / 100`) on the existing side panel / SpellHud,
   since 100 HP is 50 hearts. Vanilla hearts can stay; don't hide them in this step.
5. **Non-mages** (no magic picked yet) are untouched: 20 HP, vanilla fists.

## Part B: combat feel extras (Evan approved all 4, Dec 8 21:11 UTC)
6. **Floating damage numbers.** When your spell or fist lands, a number pops above the target and floats up
   for about 1 s (ink-outlined, school colour, bigger and gold when the monster bonus applied). Only on the
   attacker's own screen; the server sends the final damage in the existing `hit` fx phase. Client toggle
   `/fc damagenumbers on|off` (default on), saved in the client config. Respects the FxBudget caps.
7. **Break free by mashing jump.** Replaces the single tap from 2.1: 3 jump presses within 20 ticks while pinned.
   Each press shows a small crack on the trap (client fx); the 3rd spends the 15 Ethernano and frees you,
   same 2 s cooldown. Server counts presses (`Casting.breakFreePress`); `Casting.breakFree` stays for tests.
   Update Step21Tests to press 3 times, and add a test that 2 presses do not free.
8. **"Clash won!" callout.** When your shot wins a clash or struggle, show the callout (LabelStack) on your screen,
   and add `clashesWon` to MagicData as a lifetime counter (save schema bump with a migration test) for the
   Records tab in 2.5.
9. **Ledger hover card.** The Tell/Move/Result art strip on MagicChoiceScreen is hidden at normal GUI sizes.
   Show it as a hover card next to the hovered move row instead, measured so it never leaves the screen
   (no drop shadow, same ink colours). Add bench screenshots at GUI scale 2, 3 and 4.

## Tests (GameTests in a new `Step22Tests`, wait SPAWN_SAFE = 62 ticks before any damage check, see Step21Tests)
- Mage after pick has 100 max HP and full health; non-mage has 20.
- Starter single-target spell one-shots a zombie and an iron golem (100+ damage with bonus).
- Same spell on a mage player does 10 to 14.
- Same spell on a Wither (in the bosses tag) gets no bonus.
- Zombie hit on a mage deals half its normal damage.
- Empty-hand punch: 5 vs a player, kills a zombie in one hit; with a sword, vanilla damage.
- Modifier survives a save/load round trip (JUnit in common if simpler).
- A JUnit check that every starter is within 10 to 14 damage and 8 to 10 cost.

## Done when
CI green on build, gametest, bench (both loaders); Claude reviews; Evan says merge. Don't bump mod_version (release later).
