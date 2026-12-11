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
            var target = ctx.firstIn(a, end, width);
            if (target == null) return true;
            Vec3 impact = target.getBoundingBox().getCenter();
            Vec3 sky = impact.add(0, 5, 0);
            Vec3 underside = ctx.clip(impact, sky);
            if (underside.distanceToSqr(impact) > 0.25) {
                ctx.fx("strike", underside, impact, ctx.params().integer("duration_ticks", 8), width);
                ctx.hit(target, ctx.move().damage());
            }
            return true;
        }
        ctx.fx("strike", a, end, ctx.params().integer("duration_ticks", 8), width);
        for (var target : ctx.nearest(ctx.targets(a, end, width)))
            ctx.hit(target, ctx.move().damage());
        return true;
    }
}
