package com.arcaneguilds.magic.behavior;

import com.arcaneguilds.magic.SpellGeometry;
import com.arcaneguilds.magic.kit.BehaviorDef;
import com.arcaneguilds.magic.kit.KnownBehaviors;
import com.arcaneguilds.magic.kit.MoveDef;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.IdentityHashMap;
import java.util.Map;

/** Travelling projectile behavior (single bolt, fan spread, piercing storm, or homing lock). */
public final class ProjectileBehavior implements SpellBehavior {
    @Override
    public String id() {
        return KnownBehaviors.PROJECTILE;
    }

    @Override
    public PreCast preCast(ServerPlayer p, MoveDef m, BehaviorDef b, LivingEntity lockedTarget, Vec3 aimedFloor,
                           String activeFormId, boolean finisherSpent) {
        if (b.flag("require_target", false) && lockedTarget == null)
            return PreCast.deny("Aim at a visible foe.");
        return PreCast.ok(lockedTarget, aimedFloor);
    }

    @Override
    public boolean execute(BehaviorContext ctx) {
        MoveDef m = ctx.move();
        BehaviorDef b = ctx.params();
        Vec3 a = ctx.eye(), dir = ctx.look();
        int count = Math.max(1, b.integer("count", 1));
        double spread = b.num("spread_rad", 0.0);
        double width = b.num("width", 0.45);
        double blastRadius = b.num("projectile_blast_radius", 0);
        boolean pierce = b.flag("pierce", false);
        boolean homing = b.flag("homing", false);
        boolean requireTarget = b.flag("require_target", false);
        int maxHomingTicks = b.integer("max_homing_ticks", SpellGeometry.HOMING_TICKS);
        int durationTicks = b.integer("duration_ticks", 0);
        double speed = durationTicks > 0
                ? Math.max(b.num("speed", 2.0), m.range() / durationTicks)
                : b.num("speed", 2.0);
        int maxHits = b.integer("max_hits_per_target", 0);
        Map<LivingEntity, Integer> shared = maxHits > 0 ? new IdentityHashMap<>() : null;
        double dmg = ctx.effectiveDamage(m.damage());

        if (homing) {
            LivingEntity target = requireTarget
                    ? ctx.tellTarget()
                    : ctx.firstIn(a, ctx.clip(a, a.add(dir.scale(m.range()))), b.num("lock_width", 0.7));
            int duration = target != null
                    ? (int) Math.clamp(Math.round(a.distanceTo(target.getBoundingBox().getCenter()) / speed),
                            4, maxHomingTicks)
                    : SpellGeometry.TORNADO_TICKS;
            if (!requireTarget) {
                Vec3 end = target != null ? target.getBoundingBox().getCenter()
                        : ctx.clip(a, a.add(dir.scale(m.range())));
                ctx.fx("strike", a, end, duration, 1);
            }
            ctx.spawnShot(a, dir, speed, width, m.range(), target, target != null ? duration : 0,
                    pierce, blastRadius > 0, blastRadius, dmg, shared);
            return true;
        }

        boolean perTickFx = b.flag("per_tick_fx", false) || pierce;
        for (int i = 0; i < count; i++) {
            double angle = BehaviorMath.spreadAngleRad(i, count, spread);
            Vec3 ray = angle == 0 ? dir : dir.yRot((float) angle);
            Vec3 end = ctx.clip(a, a.add(ray.scale(m.range())));
            int fxTicks = durationTicks > 0 ? durationTicks
                    : Math.max(2, (int) Math.round(a.distanceTo(end) / speed));
            if (!perTickFx) ctx.fx("strike", a, end, fxTicks, 1);
            ctx.spawnShot(a, ray, speed, width, m.range(), null, 0, pierce, blastRadius > 0, blastRadius, dmg, shared);
        }
        return true;
    }
}
