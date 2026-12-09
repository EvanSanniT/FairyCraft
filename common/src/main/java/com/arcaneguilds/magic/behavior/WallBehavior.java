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
        if ("ice_shield".equals(kind)) {
            if (!ctx.placeAimedShield(IceGuard.wide(ctx.tellElapsedTicks()))) {
                ctx.hint("Make room in front of the shield.");
                return false;
            }
            return true;
        }
        // Every wall uses Ice-Make: Shield's size (Evan, 2026-12-09): see IceGuard.
        int life = Math.max(1, b.integer("life_ticks", 120));
        if (!ctx.placeGroundWall(IceGuard.wide(ctx.tellElapsedTicks()), life)) {
            ctx.hint("Make room in front of you for the wall.");
            return false;
        }
        return true;
    }
}
