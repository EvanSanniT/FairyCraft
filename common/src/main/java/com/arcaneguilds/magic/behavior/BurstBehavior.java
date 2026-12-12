package com.arcaneguilds.magic.behavior;

import com.arcaneguilds.magic.SpellGeometry;
import com.arcaneguilds.magic.kit.BehaviorDef;
import com.arcaneguilds.magic.kit.KnownBehaviors;
import com.arcaneguilds.magic.kit.MoveDef;

import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** Radial AoE blast around the caster or an aimed point, with optional pin, slow and knockback. */
public final class BurstBehavior implements SpellBehavior {
    @Override
    public String id() {
        return KnownBehaviors.BURST;
    }

    @Override
    public boolean execute(BehaviorContext ctx) {
        MoveDef m = ctx.move();
        BehaviorDef b = ctx.params();
        Vec3 a = ctx.eye(), dir = ctx.look();

        if (b.flag("aimed_lane_spot", false)) {
            Vec3 end = ctx.lane(a, a.add(dir.scale(m.range())));
            var first = ctx.firstIn(a, end, b.num("lock_width", 1.1));
            Vec3 at = first == null ? end : first.getBoundingBox().getCenter();
            double areaR = b.num("area_radius", SpellGeometry.FATE_RADIUS);
            ctx.fx("strike", a, at, b.integer("duration_ticks", 10), areaR);
            ctx.blast(at, areaR, m.damage(), List.of());
            return true;
        }

        if (b.flag("aimed_ground", false)) {
            Vec3 spot = ctx.aimedSpot(1.0);
            double radius = ctx.netRadius();
            ctx.fx("strike", spot, spot.add(0, b.num("fx_height", 6.0), 0), b.integer("duration_ticks", 16), radius);
            ctx.blast(spot.add(0, 0.9, 0), radius, m.damage(), List.of());
            // Step 2.7: an aimed spot can bury what it hits too (Rock Avalanche).
            int groundSlow = b.integer("slow_ticks", 0);
            boolean groundPin = b.flag("pin", false);
            if (groundSlow > 0 || groundPin) {
                int pinUntil = b.integer("duration_ticks", 16);
                for (var e : ctx.areaTargets(spot.add(0, 0.9, 0), radius, List.of())) {
                    if (groundPin) ctx.pin(e, ctx.now() + pinUntil, false);
                    if (groundSlow > 0)
                        e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, groundSlow, b.integer("slow_amp", 1)), ctx.caster());
                }
            }
            return true;
        }

        Vec3 feet = ctx.caster().position().add(0, 0.3, 0);
        double radius = ctx.netRadius();
        if (b.flag("break_guard", false)) ctx.shatterNearbyGuards(feet.add(0, .7, 0), radius);
        int duration = b.integer("duration_ticks", 40);
        ctx.fx("strike", feet, feet.add(ctx.flatDir()), duration, radius);
        boolean pin = b.flag("pin", false);
        boolean heavy = b.flag("heavy_gravity", false);
        double kb = b.num("knockback", 0.0);
        double vp = b.num("vertical_push", 0.0);
        int slowTicks = b.integer("slow_ticks", 0);
        int slowAmp = b.integer("slow_amp", 1);

        for (var e : ctx.areaTargets(feet, radius, List.of())) {
            ctx.hit(e, m.damage());
            if (kb != 0.0) {
                Vec3 away = e.position().subtract(ctx.caster().position());
                Vec3 push = away.lengthSqr() < 1e-4 ? ctx.flatDir() : away.normalize();
                e.push(push.x * kb, vp, push.z * kb);
                e.hurtMarked = true;
            } else if (vp != 0.0) {
                e.push(0, vp, 0);
                e.hurtMarked = true;
            }
            if (pin) ctx.pin(e, ctx.now() + duration, heavy);
            if (slowTicks > 0)
                e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, slowTicks, slowAmp), ctx.caster());
        }
        return true;
    }
}
