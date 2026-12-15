# Playtest 3.13 Checklist (Evan & Brad)

Use this checklist to duel and verify the Phase 3 Step 3.13 balance pass in game before merging to `main`.

---

## 1. Quick Op Setup Commands

Run as an operator (`@s` or player name):

```mcfunction
# Toggle dev-mode Power line ("Power XX · band LO-HI (±%)") on spell tooltips & K-menu cards
/fc devmode

# Allow swapping loadouts without standing near a Loadout Lacrima
/fc loadout bypass

# Set magic school (any Phase 1/2/3 school slug without namespace, e.g. fire, ice_make, earth, water, sword_magic, guns_magic)
/fc magic set @s water

# Set rank via level (1 = D, 50 = C, 60 = B, 70 = A, 85 = S, 100 = cap) and prestige (0..5, +12% spell dmg per prestige)
/fc rank set @s 85
/fc prestige set @s 1

# Grant items / keys / souls from any Arsenal magic (tab-completes for your current school)
/fc arsenal give @s armor_heavens_wheel
/fc arsenal give @s gun_alzack_revolvers
/fc arsenal give @s open_gate_leo
/fc arsenal give @s sitri

# Offer Lost Magic cleanly (generation 1, 2, or 3; gen 1 gives +10% Dragon Slayer spell power)
/fc lost offer @s fire_dragon_slayer 1
/fc lost offer @s sky_god_slayer 0
/fc lost offer @s ice_devil_slayer 0

# Unlock dual-element or power-up test states directly
/fc powerup unlock @s lightning_flame_mode
/fc powerup unlock @s iron_shadow_mode
/fc powerup unlock @s white_shadow_mode

# Optional: dump live server balance table or calibrated bands
/fc balance report
/fc balance calibrate
```

---

## 2. Duel Matchups & What Should Feel Fair

### A. Flagged Over-Band Starters & Pools vs Balanced Peers
- [ ] **Water Lock vs Ice-Make / Earth / Fire starters** (`Lv 1`, `/fc magic set @p1 water`, `/fc magic set @p2 ice_make`)
  - Water Lock should hold for 3 s, deal 3 ticks, and **keep its 5 s cooldown after the lock ends (8 s total lock-out)** without deleting 70%+ of a peer's bar in one cast.
- [ ] **Water Slicer & High Speed: Rush vs Fire / Lightning / Solid Script** (`Lv 1`)
  - Water Slicer and High Speed: Rush should trade cleanly on cost/targets without instantly out-damaging Fire or Solid Script lanes.
- [ ] **Rock Avalanche & Storm Bringer & Ice-Make: Snow Dragon vs Wind / Earth / Ice pool spells** (`Lv 60`)
  - Rock Avalanche (1.5 s cd, slows instead of hard-pinning at huge radius) and Storm Bringer (1.5 s cd) should no longer steamroll close-range or pool spells; Snow Dragon sits evenly against other Rank C/B pool AoE lanes.
- [ ] **Weak pool spells lifted (`Sensory Link`, `Darkness Stream`)** (`Lv 60`)
  - `Sensory Link` should now chunk reliably across its 3 pulses while sharing link damage, and `Darkness Stream` should hit like a real Demon pool lane (not a 4-damage tickle).

### B. Defensive Rules & Cooldown Ceilings
- [ ] **Shields & Walls (`Ice-Make: Shield`, `Iron Rock Wall`, `Dark Écriture: Reflection`, `X-Formation`, item shields)**
  - Tapped small wall lasts **1 s**, short hold **2 s**, full hold **3 s** max — never longer.
- [ ] **Teleport spells (`Direct Line`, `Rescue`, `Drop`, `Recall`, `Teleport: Blink`)**
  - All keep **2 s cooldowns** (3 s rookie cooldown on `Direct Line` below Lv 3). Rescuing an ally (`Direct Line: Rescue`) braces the rescuer briefly on arrival instead of leaving them defenseless.
- [ ] **Beast Soul Iron Hide (`V` full Beast Soul -> slot 4)**
  - Keeps **5 circling iron plates for 3 s**, each absorbing 1 incoming hit and shattering visually.

### C. Movement Forms (`B` key) & Dodges (`C`, Shift+C for Rank C)
- [ ] **Lightning Travel vs Teleport: Blink & Star Step & High Speed: Run** (`Prestige II+`)
  - `Lightning Travel` costs **14 Mana** with a **2.5 s** cooldown (vs Blink **12 Mana / 2.0 s**; Star Step **10 Mana / 2.0 s**). You cannot blink-spam across an arena faster than High Speed can run.
- [ ] **Water Ride & Ice-Make: Floor vs High Speed: Run & Meteor & Flight Armor**
  - Water & Ice feel clearly faster than normal sprinting (plus dolphin swim / ice skate), while **High Speed: Run** stays the fastest ground runner; **Meteor** hovers steps while draining **7 Mana/s**; **Flight Armor** stays below High Speed.
- [ ] **Rookie & Rank C Dodge Spells (`C` and `Shift+C`)**
  - Shots in flight pass cleanly through the brief dodge pass-through window (~6 ticks), without free damage.

### D. Items, Area Volleys, Weapons & Rarity Climb
- [ ] **Item Rarity Climb (`Requip`, `Guns`, `Cards`, `Celestial`, `Souls`)**
  - Test a Common item (e.g. `Iron Sword` / `Flintlock` / `Badger`) vs Uncommon (`Alzack's Revolvers`) vs Rare (`Black Wing` / `Lightning Card` / `Horologium`) vs Epic (`Heaven's Wheel` / `Scorpio` / `Alegria`) vs Legendary (`Armadura Fairy` / `Leo` / `Sitri`).
  - Turn `/fc devmode` on and hover cards: **Common < Uncommon < Rare < Epic < Legendary** power scores should climb strictly (`28 -> 33 -> 38 -> 43 -> 48`).
- [ ] **Area Volleys (`Revolvers: Ricochet`, `Card Storm`, `Circle Sword`, `Sword Storm`)**
  - Wide-fan AoE volleys should hit **multiple mobs cleanly (1 hit per target, no multi-hit burst shotgun)** and match their dev-tooltip Power score.
- [ ] **Melee & Gun Basic Swings (`sword`, `spear`, `axe`, `hammer`, `pistol`, `rifle`)**
  - Rifle feels lethal at range (2 Mana/shot) while Pistol stays brisk without overwhelming melee swords/axes; Weapon Arts keep 15 Mana / 6 s cooldown.

### E. Lost Magic, Power-Ups & Prestige
- [ ] **1st-Gen Dragon Slayer (`+10%`) vs 2nd/3rd-Gen & God/Devil/Other Lost Magic**
  - With `/fc devmode` on, Dragon Slayer tooltips reflect 1st-gen's `+10%`, and all Lost moves sit cleanly in `lost_starter` / `lost_pool`.
- [ ] **Power-Ups (`H` key) & Prestige Scaling (`/fc prestige set`)**
  - Full power-ups (`Dragon Force`, `God's Wrath`, `Demonization`) drain a flat **9 Mana/s**.
  - Prestige I -> V adds **+12% damage per prestige** (`+60%` at Prestige V), and new Prestige I full forms (`Dark Écriture: Darkness` & `Astral Body`) drain sustainably against normal full forms (`Satan Soul`, `Beast Soul`).
