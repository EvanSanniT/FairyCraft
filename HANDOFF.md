# HANDOFF: step 3.7 polish round 3 (branch magic/step-3.7-polish-3)

Evan (Dec 13): "Better but I'm not content with it" after PR 109. Round 3 changes the body itself:
- client/PowerUpSkin.java: skin marks (textures/entity/powerup/*.png, made by tools/art/fx/make_powerup_skins.py)
  on a copy of the player model (deformation .27), and a two-shell energy-swirl aura (.6 and 1.15) in the
  power-up's colour. Called from PlayerFormLayer.render when a power-up attachment exists.
- Step37Shapes: no more outline boxes (silhouette), body orb (shell) or held floor circle; the circle only flashes
  in the eruption (eruptCircle). Bigger, taller flames. Dark flames have a coloured glow and no ink outline.
  Demonization uses ice light flames. Eruption flames are see-through (alpha .7).
- CI: bench power-up review runs on this branch too (ci.yml).

Status: second pass after the first bench: one aura shell (.4, fine streaks), glow flames (no cel cones), more body sprites. Waiting on CI bench. Remove this file before merge.
