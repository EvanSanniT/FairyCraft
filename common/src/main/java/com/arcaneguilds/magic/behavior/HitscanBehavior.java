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
        if (ctx.params().flag("from_above", false)) {
            // Evan (Dec 18): Raging Bolt "isn't doing anything". It needed a mob inside a 0.65 lane, and under a
            // ceiling lower than half a block it drew nothing. Now it aims a little wider, always strikes the aimed
            // spot (so a miss is visible), and a bolt that lands next to a mob still hits it.
            var target = ctx.firstIn(a, end, Math.max(width, 1.0));
            Vec3 impact = target != null ? target.getBoundingBox().getCenter() : ctx.aimedSpot(width);
            Vec3 underside = ctx.clip(impact, impact.add(0, 5, 0));
            if (underside.distanceToSqr(impact) < 0.25) underside = impact.add(0, 0.6, 0);
            ctx.fx("strike", underside, impact, ctx.params().integer("duration_ticks", 8), width);
            if (target == null) {
                var near = ctx.nearest(ctx.targets(impact.add(0, 1.6, 0), impact.add(0, -0.6, 0), 1.2));
                if (!near.isEmpty()) target = near.get(0);
            }
            if (target != null) ctx.hit(target, ctx.move().damage());
            return true;
        }
        ctx.fx("strike", a, end, ctx.params().integer("duration_ticks", 8), width);
        for (var target : ctx.nearest(ctx.targets(a, end, width)))
            ctx.hit(target, ctx.move().damage());
        return true;
    }
}
