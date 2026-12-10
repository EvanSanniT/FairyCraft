# HANDOFF: magic/step-2.19-movement-looks

Goal (Evan, Dec 10 06:38 UTC, picked 0.8.8 rec 1): every movement form gets its own look instead of a puff of
its school's first spell.

Done (checkpoint 1):
- `magic/client/TravelFx.java`: world-space looks drawn around the mage (everyone sees them, the mage sees their own
  in first person): run (green speed lines + heel kicks), ice (hex ice sheet + fading patches + frost spikes; visual
  only), ride (3 wind strands + ring), surf (water ankle ring + droplet wake + spray), giant (amber rune band +
  stride shocks), blink (fold-away / pop-open columns + dotted line), bolt (jagged lightning + scorch rings).
  Start ring in the form's colour. Bird keeps Step218Shapes wings.
- Server: `TravelModes.look(schoolId, mode)` ("ice" for Ice-Make: Floor, else kind); held forms broadcast it at
  start and every 5 s; taps send `ModNetwork.broadcastTravelTap` (phase `travel_tap`). `Casting.travelFx` removed.
- Bench: `LookScenes.Scene.TRAVEL` + AutoBench job `travel` (camera "travel"), CI contact sheet `travel`.
- JUnit `Step219RulesTest`.

Next: CI green, read the `travel` contact sheet, tune sizes/colours. Bump BuildCheck.PROTOCOL at the next release
(new effect phase). Remove this file before merge. Merge/release need Evan's yes.
