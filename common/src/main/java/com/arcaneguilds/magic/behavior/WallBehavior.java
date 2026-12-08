package com.arcaneguilds.magic.behavior;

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
            long chargeTicks = b.integer("charge_ticks", 9);
            if (!ctx.placeAimedShield(ctx.tellElapsedTicks() >= chargeTicks)) {
                ctx.hint("Make room in front of the shield.");
                return false;
            }
            return true;
        }
        double reach = b.num("reach", 2.6);
        double halfHeight = b.num("half_height", 1.5);
        double radius = ctx.netRadius();
        int life = Math.max(1, b.integer("life_ticks", 120));
        if (!ctx.placeGroundWall(reach, halfHeight, radius, life)) {
            ctx.hint("Make room in front of you for the wall.");
            return false;
        }
        return true;
    }
}
