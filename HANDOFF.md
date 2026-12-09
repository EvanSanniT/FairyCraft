# HANDOFF: Step 2.5 follow-up, a player menu for each magic

Status: **built by Claude, waiting on CI** (Dec 9). Branch `magic/step-2.5-school-menu` from main c580e91 (step 2.5 merged).
Evan (Dec 9 16:28-16:29 UTC): "make sure it's specific for each magic school" and "you should be able to pick what
transformation you want to have equipped (only one at a time)". Wall-size consistency is a separate thread.

## What is in
- `magic/FormSlots`: each magic has at most one transformation slot (the starter slot holding a held form; Beast = slot 2,
  Lizardman). That slot casts the equipped transformation (`Casting.slotDef`). Choices = its starter form + unlocked held
  forms of the same magic (`MagicData.Forms.unlocked`, filled by step 2.11). Attack forms (Cat, Penguin) and Beast's Iron Bull
  stay moves. Intent `equip_form` (refused while transformed). Saved in a nested `forms` block (schema 6, still unreleased).
- `magic/SchoolMenu`: per-magic Arsenal (name, what you collect, what it gives, step 2.7/2.8; from the plan's Arsenal table)
  and full forms by Prestige (research R7). Draft Arsenal texts not in the plan, for Evan to approve: Dark Écriture "Rune Book",
  Gravity Sword "Sword Arts", High Speed "Speed Trials", Titan "Giant's Trophies", Sensory Link "Bonds".
- Menu: Forms tab = Equip/Equipped cards, forms that stay moves, full forms with Prestige chips and padlocks; Arsenal tab =
  that magic's Arsenal with empty slots; school colour stripes; title bar shows path and canon mage.
- Tests: `FormSlotsTest`, `SchoolMenuTest`. Bench: `menu-school-*` shots (Beast/Requip/Fire forms, Celestial/Ice-Make arsenal).

## Left
- Read the `menu` contact sheet on CI, fix overflow; Evan reviews and says merge.
