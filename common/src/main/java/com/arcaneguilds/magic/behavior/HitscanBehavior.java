package com.arcaneguilds.magic.behavior;

import com.arcaneguilds.magic.kit.KnownBehaviors;

import net.minecraft.world.phys.Vec3;

/** Instant line-of-sight beam attack along the caster's aim vector. */
public final class HitscanBehavior implements SpellBehavior {
    @Override
    public String id() {
        return KnownBehaviors.HITSCAN;
    }

    @Override
    public boolean execute(BehaviorContext ctx) {
        double width = ctx.params().num("width", 0.45);
        Vec3 a = ctx.eye();
        Vec3 end = ctx.lane(a, a.add(ctx.look().scale(ctx.move().range())));
        ctx.fx("strike", a, end, ctx.params().integer("duration_ticks", 8), width);
        for (var target : ctx.nearest(ctx.targets(a, end, width)))
            ctx.hit(target, ctx.move().damage());
        return true;
    }
}
