# Step 4.8 Second Origin, aura, seal marks, title cards; Celestial spirit companions

- **Last agent** Claude, 2026-12-20 UTC.
- **Goal** docs/magic/phase-4-plan.md section 6 (Second Origin) and section 10 (spirit companions).
- **Done (4.8a)** magic/SecondOrigin: release at Prestige I (or next login for older saves) = 1.5 s eruption (no casting), title card, sounds, full Mana; +25% max Mana (Stats.maxMana) and regen (Stats.regenMultiplier); later prestiges get a title card. Aura pulses ("second_origin" effect) on cast/hit (throttled 2 s, shows 5 s), release and Arc of Time boost; K menu Forms tab card with Show/Hide aura ("aura_toggle", saved in extra arcaneguilds.second_origin). Client SecondOriginFx (motes spiral, grows with prestige, Lost fuller) and seal marks (PowerUpSkin.renderSeals, texture from tools/art/fx/make_second_origin_seals.py) during the release and a prestiged mage's power-ups. GameTests Step48Tests.
- **Not changed** Arc of Time "Second Origin Release" numbers stay 20 s / +50% regen (the plan says 10 s / +25%; changing them would move its PowerScore band). Ask Evan.
- **Next (4.8b)** Celestial spirit companions from Prestige I: pick one owned key, the spirit walks and fights beside you with its own two moves, Mana per second (Zodiac more than silver), two spirits at Prestige III, Leo can come out alone, knocked out = back for 60 s. Needs a spirit entity + renderer (CelestialKeyShapes has the looks).
- **How to run** CI only (the sandbox can't build): push to magic/** and read the logs.
