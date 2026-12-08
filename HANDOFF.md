# HANDOFF: step 2.0 Phase 1 behaviour audit (magic/step-2.0-behaviour-audit)

Plan: docs/magic/phase-2-plan.md (branch claude/project-thread-hpnp8l, PR 52), step 2.0.

## Done
- Ledger readability (Evan's screenshot, Dec 8 19:31 UTC): button labels in MagicChoiceScreen were drawn by renderScrollingString WITH a drop shadow, so dark ink got a dark shadow and smeared; "Transformation" overflowed its tab. Now drawn without shadow, centred, darker ink, "Transform" when it doesn't fit, scaled down as last resort.

- WIP (not yet built or seen in game): Ledger layout reorganised (Evan: "make it more organized"): framed list panel with the tab blurb as its header, framed details sheet on the right (big school name, "as used by", Starter moves as slips with role or cost, measured description, Cast line + Tell/Move/Result strip anchored to the bottom), centred "Choose your magic" empty state, footer divider, Sign/Receipt pages on one sheet. Check CI build, then bench screenshot at GUI scale 2-4 and compact width.

## Next (step 2.0 rest)
- Fire magic colour: Evan wants a nice mix of purple and red (SchoolFx.FIRE is gold 0xFFDD92 / violet 0xB04BFF / 0x3A0F5C; Materials.PURPLE_FLAME; particle sprites FLAME/EMBER). Keep Macao's purple identity, shift toward magenta-red, e.g. core 0xFF6A8A, mid 0xC2338F, dark 0x4A0E3A; re-tint flame/ember sprites; update style guide palette.
- Behaviour checklist per move (Claude writes docs/magic/research/phase1-behaviour-checklist.md).
- Magic collision, solid Reflection and X Formation, traps hold, one GameTest per move (Gemini).
