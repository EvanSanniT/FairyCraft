package com.arcaneguilds.magic.behavior;

import com.arcaneguilds.magic.IceGuard;
import com.arcaneguilds.magic.kit.BehaviorDef;
import com.arcaneguilds.magic.kit.KnownBehaviors;

/** Solid barrier wall behavior (floating ice shield or standing rock/script wall). */
public final class WallBehavior implements SpellBehavior {
    @Override
    public String id() {
        return KnownBehaviors.WALL;
    }

    @Override
    public boolean execute(BehaviorContext ctx) {
        BehaviorDef b = ctx.params();
        String kind = b.text("kind", "rock_wall");
        if ("pillar_ring".equals(kind)) {
            return ctx.placePillarRing(b.integer("pillar_count", 8), b.integer("duration_ticks", 60));
        }
        int size = IceGuard.size(ctx.tellElapsedTicks());
        if ("ice_shield".equals(kind)) {
            if (!ctx.placeAimedShield(size)) {
                ctx.hint("Make room in front of the shield.");
                return false;
            }
            return true;
        }
        // Every wall uses Ice-Make: Shield's size (Evan, 2026-12-09): see IceGuard.
        // Defensives last 1/2/3 s by size (Evan, 2026-12-11): see IceGuard.lifeTicks.
        if (!ctx.placeGroundWall(size, IceGuard.lifeTicks(size))) {
            ctx.hint("Make room in front of you for the wall.");
            return false;
        }
        return true;
    }
}
