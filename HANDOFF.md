# HANDOFF: step 2.14 item loadouts

Branch: `magic/step-2.14-item-loadouts`, stacked on `magic/step-2.13-full-form-kits` (PR 70, not merged yet). After 2.13 merges, merge main into this branch (no rebase). Agent: Claude.

## Ask (Evan, Dec 10 02:43-02:53 UTC)
Every item a Holder magic collects (Requip armours and weapons, Guns guns, Card Magic cards, Celestial keys) has its own spells and its own loadout. Not Edolas Staves. Evan approved the first-wave names below.

## Built
- `ItemKits` (magic/): item spells are form-only moves (`"form_only": true`) with `"item": true` and `"form": "<Arsenal entry id>"`. Covers items, swap order, choices, active bar (unsaved: item spells first, then the normal bar), problem/set. Per-item loadouts are saved in `Loadout.form_slots` under the entry id (no schema change).
- `LoadoutRules.known` adds the spells of items on the shelf. They never go in the normal bar, because they're form-only.
- `Casting`: `drawnItems` per player. `input("item")` calls `swapItem` (cycles shelf items with spells, then empty hands; 10-tick gap). `slotDef(p, …)` uses the item bar when no full form is up. Item spells cast only with their item drawn. `clear` puts the item away.
- Network: state `item` / `item_title`. `loadout.forms` also carries items (`title`, `item: true`). `form_loadout_set` saves item loadouts. The `item` action passes through to `Casting.input`.
- Client: key G (`key.arcaneguilds.swap_item`). The side HUD title shows the drawn item. The K menu Techniques chips list items ("With <item>" header and an item hint line).
- `KitRules`: an item spell must name an Arsenal entry of its magic.
- Data: 8 Arsenal entries and 15 item spells.
  - Requip: Heaven's Wheel Armor (Trinity Sword, Sword Storm) and Morning Star Armor (Photon Slicer, Light Burst).
  - Guns: Bisca's Rifle (Target Lock, Pierce Shot) and Alzack's Revolvers (Quick Draw, Ricochet).
  - Card: The Lovers Card (Lovers) and Lightning Card (Summon Lightning, Card Storm).
  - Celestial: Leo's Key (Regulus Impact, Lion Brilliance) and Aries's Key (Wool Bomb, Wool Wall).

- Evan's picks after 2.13 (Dec 10 03:02 UTC, "1 2 3 4"): 2 = dummy best DPS this practice session (`ClientPayloads.bestDummyDps`, HUD line "DPS · best · last"); 3 = item pictures on the Arsenal shelf (`ArsenalEntry.icon`, synced in the catalog NBT; a corner mark plus a tooltip listing the item's spells); 4 = "G: items" in the HUD action line when you hold items. Pick 1 (own looks for form and item spells) = step 2.15.
- Release note: new intents ("item") and a new key mean the next release should bump BuildCheck.PROTOCOL (11 -> 12).

## Tests
- JUnit `Step214RulesTest`. Counts updated to 102 -> 117 moves and 8 -> 23 form-only spells (15 item spells).
- GameTest `Step214Tests.drawingAnItemSwapsTheBarAndCasts`.
- Bench: `loadout-hud-it`, `loadout-menu-it-scale2` and `arsenal-menu-it-scale2`.

## Next
- CI green, screenshots, PR (base main once 2.13 merges), merge card, numbered recommendations.
- Open question: how many items per magic. Claude suggested that low-rarity items share spells and Rare and up get unique ones (unanswered).
