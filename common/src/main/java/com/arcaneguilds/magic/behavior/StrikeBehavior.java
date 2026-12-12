package com.arcaneguilds.magic.behavior;

import com.arcaneguilds.magic.SpellGeometry;
import com.arcaneguilds.magic.kit.BehaviorDef;
import com.arcaneguilds.magic.kit.KnownBehaviors;
import com.arcaneguilds.magic.kit.MoveDef;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Single-target strike variants: ground spikes, aimed spot pillar, lane cut, or giant fist. */
public final class StrikeBehavior implements SpellBehavior {
    @Override
    public String id() {
        return KnownBehaviors.STRIKE;
    }

    @Override
    public PreCast preCast(ServerPlayer p, MoveDef m, BehaviorDef b, LivingEntity lockedTarget, Vec3 aimedFloor,
                           String activeFormId, boolean finisherSpent) {
        if (b.flag("require_ground", false) && aimedFloor == null)
            return PreCast.deny("Aim at a visible floor.");
        return PreCast.ok(lockedTarget, aimedFloor);
    }

    @Override
    public boolean execute(BehaviorContext ctx) {
        MoveDef m = ctx.move();
        BehaviorDef b = ctx.params();
        String kind = b.text("kind", "default");
        Vec3 a = ctx.eye(), dir = ctx.look();

        if ("ground_spikes".equals(kind)) {
            Vec3 floor = ctx.tellFloor();
            if (floor == null) return false;
            var p = ctx.caster();
            if (a.distanceTo(floor) > m.range() + 1
                    || ctx.clip(a, floor).distanceTo(floor) > 0.1
                    || p.level().getBlockState(BlockPos.containing(floor.add(0, -0.03, 0))).isAir())
                return false;
            int fxTicks = b.integer("pin_ticks", SpellGeometry.SPIKES_TICKS);
            double r = b.num("spike_radius", SpellGeometry.SPIKES_RADIUS);
            double h = b.num("spike_height", SpellGeometry.SPIKES_HEIGHT);
            ctx.fx("strike", floor, floor.add(0, 1, 0), fxTicks, 1);
            Vec3 origin = floor.add(0, 0.5, 0);
            var box = new AABB(floor.x - r, floor.y - 0.2, floor.z - r, floor.x + r, floor.y + h, floor.z + r);
            var targets = ctx.nearest(p.level().getEntitiesOfClass(LivingEntity.class, box,
                    e -> com.arcaneguilds.magic.Casting.enemy(p, e)
                            && standingOnGround(p.level(), e)
                            && ctx.clip(origin, e.getBoundingBox().getCenter())
                                    .distanceToSqr(e.getBoundingBox().getCenter()) < 0.01));
            for (var e : targets)
                if (ctx.hit(e, m.damage()) && fxTicks > 0) ctx.pin(e, ctx.now() + fxTicks, false);
            return true;
        }

        double width = b.num("width", 0.6);
        int duration = b.integer("duration_ticks", 12);
        Vec3 end = ctx.lane(a, a.add(dir.scale(m.range())));
        LivingEntity first = ctx.firstIn(a, end, width);

        if ("spot_pillar".equals(kind)) {
            Vec3 spot = first == null ? end : first.position();
            ctx.fx("strike", spot, spot.add(0, 3, 0), duration, 1);
            if (first != null) ctx.hit(first, m.damage());
            return true;
        }

        if ("lane_cut".equals(kind) || "giant_fist".equals(kind)) {
            Vec3 impact = first == null ? end : first.getBoundingBox().getCenter();
            ctx.fx("strike", a, impact, duration, "giant_fist".equals(kind) ? width : 1);
            if (first != null && ctx.hit(first, m.damage())) {
                int pinTicks = b.integer("pin_ticks", 0);
                if (pinTicks > 0 && first.isAlive()) ctx.pin(first, ctx.now() + pinTicks, false);
                double kb = b.num("knockback", 0.0);
                double vp = b.num("vertical_push", 0.0);
                if (kb != 0.0) {
                    Vec3 flat = ctx.flatDir();
                    first.push(flat.x * kb, vp, flat.z * kb);
                } else if (vp != 0.0) {
                    first.push(0, vp, 0);
                }
                first.hurtMarked = true;
            }
            return true;
        }

        ctx.fx("strike", a, end, duration, width);
        for (var e : ctx.nearest(ctx.targets(a, end, width))) ctx.hit(e, m.damage());
        return true;
    }

    private static boolean standingOnGround(Level level, LivingEntity e) {
        if (e.onGround()) return true;
        AABB box = e.getBoundingBox();
        AABB feet = new AABB(box.minX, box.minY - 0.35, box.minZ, box.maxX, box.minY - 0.01, box.maxZ);
        return !level.noBlockCollision(e, feet);
    }
}
