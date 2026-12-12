package com.arcaneguilds.magic.behavior;

import com.arcaneguilds.magic.kit.BehaviorDef;
import com.arcaneguilds.magic.kit.KnownBehaviors;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Damage-over-time hold, immobilization pin, or sensory damage-share link on a lane target. */
public final class BindBehavior implements SpellBehavior {
    @Override
    public String id() {
        return KnownBehaviors.BIND;
    }

    @Override
    public boolean execute(BehaviorContext ctx) {
        BehaviorDef b = ctx.params();
        Vec3 a = ctx.eye(), dir = ctx.look();
        Vec3 end = ctx.lane(a, a.add(dir.scale(ctx.move().range())));
        LivingEntity first = ctx.firstIn(a, end, b.num("width", 0.6));
        if (first == null) {
            ctx.fx("strike", a, end, 4, 0);
            return true;
        }
        int duration = Math.max(1, b.integer("duration_ticks", 60));
        int interval = Math.max(1, b.integer("interval_ticks", 20));
        boolean pin = b.flag("pin", true);
        boolean resetImmunity = b.flag("reset_immunity", false);
        boolean anchorTarget = b.flag("anchor_target", false);
        int slowPlayerTicks = b.integer("slow_players_ticks", 0);
        int slowAmp = b.integer("slow_amp", 3);
        boolean linkShare = b.flag("link_share", false);

        Vec3 targetCenter = first.getBoundingBox().getCenter();
        double size = anchorTarget ? 1.0 : first.getBbWidth() * 0.5 + first.getBbHeight() * 0.35;
        ctx.fx("strike", anchorTarget ? targetCenter : a,
                anchorTarget ? targetCenter.add(0, 1, 0) : targetCenter, duration, size);
        double slowFraction = b.num("slow_fraction", 0);
        if (slowFraction > 0) {
            if (ctx.hit(first, ctx.move().damage())) ctx.slowFor(first, slowFraction, duration);
        } else {
            ctx.addHold(first, interval, duration, pin, resetImmunity, slowPlayerTicks > 0, slowAmp, linkShare);
        }
        return true;
    }
}
