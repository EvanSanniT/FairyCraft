package com.arcaneguilds.magic.behavior;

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
        int life = Math.max(1, b.integer("life_ticks", 50));
        boolean reflect = b.flag("reflect", false);
        return ctx.placeShieldWall(ctx.netRadius(), hits, ctx.now() + life, reflect);
    }
}
