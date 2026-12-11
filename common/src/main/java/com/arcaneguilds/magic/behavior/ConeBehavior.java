package com.arcaneguilds.magic.behavior;

import com.arcaneguilds.magic.kit.KnownBehaviors;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;

/** Forward cone AoE filtered by {@link BehaviorMath#inCone} and line-of-sight clip. */
public final class ConeBehavior implements SpellBehavior {
    @Override
    public String id() {
        return KnownBehaviors.CONE;
    }

    @Override
    public boolean execute(BehaviorContext ctx) {
        double range = Math.max(1.0, ctx.move().range());
        double halfDeg = ctx.params().num("half_angle_deg", 35.0);
        Vec3 eye = ctx.eye(), look = ctx.look();
        ctx.fx("strike", eye, eye.add(look.scale(range)), ctx.params().integer("duration_ticks", 12), halfDeg);
        if (ctx.params().flag("clash_roar", false)) ctx.queueRoar();
        else land(ctx, 1);
        return true;
    }

    /** A Roar uses the release-time origin and aim even if its clash window lasts several ticks. */
    public static void land(BehaviorContext ctx, double strength) {
        double range = Math.max(1.0, ctx.move().range());
        double halfDeg = ctx.params().num("half_angle_deg", 35.0);
        Vec3 eye = ctx.eye(), look = ctx.look();
        var p = ctx.caster();
        var candidates = new ArrayList<LivingEntity>();
        for (var e : p.level().getEntitiesOfClass(LivingEntity.class, new AABB(eye, eye).inflate(range + 1),
                mob -> com.arcaneguilds.magic.Casting.enemy(p, mob))) {
            Vec3 center = e.getBoundingBox().getCenter();
            Vec3 d = center.subtract(eye);
            if (!BehaviorMath.inCone(d.x, d.y, d.z, look.x, look.y, look.z, range, halfDeg)) continue;
            if (ctx.clip(eye, center).distanceToSqr(center) > 0.01) continue;
            candidates.add(e);
        }
        for (var e : ctx.nearest(candidates)) {
            if (ctx.hit(e, ctx.move().damage() * strength)) {
                double kb = ctx.params().num("knockback", 0.0);
                if (kb > 0) {
                    Vec3 flat = ctx.flatDir();
                    e.push(flat.x * kb, ctx.params().num("vertical_push", 0.1), flat.z * kb);
                    e.hurtMarked = true;
                }
            }
        }
    }
}
