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
        boolean wide = IceGuard.wide(ctx.tellElapsedTicks());
        if ("ice_shield".equals(kind)) {
            if (!ctx.placeAimedShield(wide)) {
                ctx.hint("Make room in front of the shield.");
                return false;
            }
            return true;
        }
        // Every wall uses Ice-Make: Shield's size (Evan, 2026-12-09): see IceGuard.
        // Defensives last 2-4 s by size (Evan, 2026-12-10): see IceGuard.lifeTicks.
        if (!ctx.placeGroundWall(wide, IceGuard.lifeTicks(wide))) {
            ctx.hint("Make room in front of you for the wall.");
            return false;
        }
        return true;
    }
}
