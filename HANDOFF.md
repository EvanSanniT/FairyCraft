# HANDOFF: step 2.0 Phase 1 behaviour audit (magic/step-2.0-behaviour-audit)

Plan: docs/magic/phase-2-plan.md (branch claude/project-thread-hpnp8l, PR 52), step 2.0.

## Done
- Ledger readability (Evan's screenshot, Dec 8 19:31 UTC): button labels in MagicChoiceScreen were drawn by renderScrollingString WITH a drop shadow, so dark ink got a dark shadow and smeared; "Transformation" overflowed its tab. Now drawn without shadow, centred, darker ink, "Transform" when it doesn't fit, scaled down as last resort.

## Next (step 2.0 rest)
- Behaviour checklist per move (Claude writes docs/magic/research/phase1-behaviour-checklist.md).
- Magic collision, solid Reflection and X Formation, traps hold, one GameTest per move (Gemini).
