package com.arcaneguilds.magic.behavior;

import com.arcaneguilds.magic.IceGuard;
import com.arcaneguilds.magic.kit.BehaviorDef;
import com.arcaneguilds.magic.kit.KnownBehaviors;

/** Frontal hit-limited barrier that absorbs or reflects enemy projectiles and spells. */
public final class ShieldBehavior implements SpellBehavior {
    @Override
    public String id() {
        return KnownBehaviors.SHIELD;
    }

    @Override
    public boolean execute(BehaviorContext ctx) {
        BehaviorDef b = ctx.params();
        int hits = Math.max(1, b.integer("hits", 1));
        boolean reflect = b.flag("reflect", false);
        int size = IceGuard.size(ctx.tellElapsedTicks());
        // Defensives last 1/2/3 s by size (Evan, 2026-12-11): see IceGuard.lifeTicks.
        if (!ctx.placeShieldWall(size, hits, ctx.now() + IceGuard.lifeTicks(size), reflect)) {
            ctx.hint("Make room in front of you for the shield.");
            return false;
        }
        return true;
    }
}
