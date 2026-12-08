# HANDOFF: step 2.0 Phase 1 behaviour audit (magic/step-2.0-behaviour-audit, draft PR 54)

Plan: docs/magic/phase-2-plan.md step 2.0 (branch claude/project-thread-hpnp8l, PR 52) and the styled plan page.
Checklist (the work list): docs/magic/research/phase1-behaviour-checklist.md.

## Done (Claude)
- Ledger smear fix: button labels drawn without the dark drop shadow (fbd11c2). Evan saw it in game: readable.
- Ledger layout WIP (2790dd3): framed list panel, details sheet with move slips (role or cost), centred empty state, footer divider. CI build + gametest green; not yet seen in game or bench.
- Behaviour checklist written.

## Next (Gemini, in order)
1. Fixes marked **fix** in the checklist: Water Lock pins players, Purple Net and Gravity Change really hold, Reflection and X Formation get solid parts (reuse `IceWallPart.raise`), Storm Mail and Satan Soul damage cuts vs enemy spells.
2. One GameTest per row in batch `behaviour` (wall blocks a test arrow, a test spell and a walking mob; trap target doesn't move; spell doesn't pass a wall or block; front dummy shields the back one).
3. R8 spell clashes: travelling bolt/lane shots that crash into enemy shots (checklist R8). Test: two dummies firing equal bolts at each other, both burst mid-way; a stronger bolt carries on with less damage.
4. Fire per-move tint field + Purple Net ring.
5. Bench scene: Ledger screenshots at GUI scale 2/3/4 and compact width.
6. CI green on both loaders, then ask Evan or Brad before merge; ships as 0.8.6.
