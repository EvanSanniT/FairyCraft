package com.arcaneguilds.magic.behavior;

import com.arcaneguilds.magic.kit.BehaviorDef;
import com.arcaneguilds.magic.kit.KnownBehaviors;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** High-speed forward dash attacking either the first target or every pierced target along the line. */
public final class DashBehavior implements SpellBehavior {
    @Override
    public String id() {
        return KnownBehaviors.DASH;
    }

    @Override
    public boolean execute(BehaviorContext ctx) {
        BehaviorDef b = ctx.params();
        double range = Math.max(1.0, ctx.move().range());
        double width = b.num("width", 0.6);
        boolean pierce = b.flag("pierce", false);
        double kb = b.num("knockback", 0.0);
        double launchY = b.num("launch_y", 0.0);
        int fxTicks = b.integer("duration_ticks", 14);
        Vec3 a = ctx.eye(), dir = ctx.look(), flat = ctx.flatDir();
        if (b.flag("dodge", false)) {
            ctx.grantDodgePass(b.integer("pass_through_ticks", com.arcaneguilds.magic.MovementSpells.DEFAULT_PASS_THROUGH_TICKS));
            Vec3 moveDir = dodgeVector(ctx);
            Vec3 start = ctx.caster().getEyePosition().add(0, -0.45, 0);
            Vec3 clipEnd = ctx.clip(start, start.add(moveDir.scale(range)));
            double reach = Math.max(0.4, Math.min(range, start.distanceTo(clipEnd) - 0.35));
            ctx.dashCaster(moveDir, reach);
            ctx.liftCaster(b.num("lift", 0.0));
            Vec3 after = ctx.caster().getEyePosition().add(0, -0.45, 0);
            Vec3 to = after.distanceToSqr(start) > 0.04 ? after : start.add(moveDir.scale(Math.max(1.0, reach)));
            ctx.fx("strike", start, to, fxTicks, Math.max(0.8, width));
            return true;
        }
        Vec3 end = ctx.lane(a, a.add(dir.scale(range)));

        double rushSpeed = b.num("rush_speed", 0.0);
        if (rushSpeed > 0) {
            // Step 2.18 (playtest: High Speed felt like Teleport): run the path over a few ticks, building momentum.
            Vec3 start = ctx.caster().getEyePosition().add(0, -0.45, 0);
            LivingEntity first = pierce ? null : ctx.firstIn(a, end, width);
            Vec3 to = first != null ? first.getBoundingBox().getCenter() : start.add(flat.scale(Math.min(range, a.distanceTo(end))));
            ctx.fx("strike", start, to, fxTicks, pierce ? width : 1);
            ctx.rushCaster(flat, Math.min(range, a.distanceTo(end)), rushSpeed, width, pierce,
                    b.num("stop_offset", 1.3), kb, launchY, b.integer("momentum_ticks", 0));
            return true;
        }

        if (pierce) {
            var hits = ctx.nearest(ctx.targets(a, end, width));
            Vec3 start = ctx.caster().getEyePosition().add(0, -0.45, 0);
            ctx.dashCaster(flat, Math.min(range, a.distanceTo(end)));
            Vec3 after = ctx.caster().getEyePosition().add(0, -0.45, 0);
            ctx.fx("strike", start, after.add(flat.scale(1.2)), fxTicks, width);
            for (var e : hits) {
                if (ctx.hit(e, ctx.move().damage()) && (kb > 0 || launchY > 0)) {
                    e.push(flat.x * kb, launchY, flat.z * kb);
                    e.hurtMarked = true;
                }
            }
            return true;
        }

        LivingEntity first = ctx.firstIn(a, end, width);
        double stopOffset = b.num("stop_offset", 1.3);
        double reach = BehaviorMath.dashReach(
                first != null,
                first == null ? range : Math.sqrt(ctx.caster().distanceToSqr(first)),
                range, stopOffset);
        Vec3 start = ctx.caster().getEyePosition().add(0, -0.45, 0);
        ctx.dashCaster(flat, reach);
        Vec3 to = first == null
                ? ctx.caster().getEyePosition().add(0, -0.45, 0).add(flat.scale(1.2))
                : first.getBoundingBox().getCenter();
        ctx.fx("strike", start, to, fxTicks, 1);
        if (first != null && com.arcaneguilds.magic.Casting.enemy(ctx.caster(), first)
                && ctx.hit(first, ctx.move().damage())) {
            if (kb > 0 || launchY > 0) {
                first.push(flat.x * kb, launchY, flat.z * kb);
                first.hurtMarked = true;
            }
        }
        return true;
    }

    public static Vec3 dodgeVector(BehaviorContext ctx) {
        Vec3 flat = ctx.flatDir();
        String dir = ctx.dodgeDirection();
        if ("back".equals(dir) || (dir.isEmpty() && "back".equals(ctx.params().text("direction", ""))))
            return flat.scale(-1);
        if ("left".equals(dir)) return new Vec3(flat.z, 0, -flat.x);
        if ("right".equals(dir)) return new Vec3(-flat.z, 0, flat.x);
        return flat;
    }
}
