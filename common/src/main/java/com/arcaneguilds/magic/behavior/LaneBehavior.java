package com.arcaneguilds.magic.behavior;

import com.arcaneguilds.magic.SpellGeometry;
import com.arcaneguilds.magic.kit.BehaviorDef;
import com.arcaneguilds.magic.kit.KnownBehaviors;
import com.arcaneguilds.magic.kit.MoveDef;

import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

/** Forward piercing lane shots, sequential lane sweeps, or full-lane melee blitzes. */
public final class LaneBehavior implements SpellBehavior {
    private static final double MIN_LANE_SHOT_SPEED = 2.0;

    @Override
    public String id() {
        return KnownBehaviors.LANE;
    }

    @Override
    public boolean execute(BehaviorContext ctx) {
        MoveDef m = ctx.move();
        BehaviorDef b = ctx.params();
        Vec3 a = ctx.eye(), dir = ctx.look();
        String kind = b.text("kind", "shot");
        double width = b.num("width", Math.max(0.45, m.radius()));

        if ("blitz".equals(kind)) {
            Vec3 flat = new Vec3(dir.x, 0, dir.z);
            if (flat.lengthSqr() < 1e-4) flat = ctx.flatDir();
            flat = flat.normalize();
            var p = ctx.caster();
            Vec3 from = p.position(), to = from;
            Vec3 start = p.getEyePosition().add(0, -0.45, 0);
            int steps = (int) Math.round(ctx.range() / 0.25);
            for (int i = 1; i <= steps; i++) {
                Vec3 step = flat.scale(i * 0.25);
                if (!p.level().noCollision(p, p.getBoundingBox().move(step))
                        || !p.level().getWorldBorder().isWithinBounds(BlockPos.containing(from.add(step))))
                    break;
                to = from.add(step);
            }
            if (b.flag("weapon_art", false)) ctx.dashCaster(flat, ctx.range());
            else p.teleportTo(to.x, to.y, to.z);
            Vec3 hand = p.getEyePosition().add(0, -0.45, 0);
            double overshoot = b.num("overshoot", 2.2);
            int blitzTicks = b.integer("blitz_ticks", 4);
            ctx.addSweep(start, hand.add(flat.scale(overshoot)), width, m.damage(), blitzTicks);
            return true;
        }

        if ("sweep".equals(kind)) {
            Vec3 end = ctx.lane(a, a.add(dir.scale(ctx.range())));
            int ticks = b.integer("sweep_ticks", -1);
            ctx.addSweep(a, end, width, m.damage(), ticks);
            return true;
        }

        Vec3 end = ctx.clip(a, a.add(dir.scale(ctx.range())));
        int ticks = SpellGeometry.sweepTicks(a.distanceTo(end));
        double speed = Math.max(MIN_LANE_SHOT_SPEED, ctx.range() / Math.max(1, ticks));
        double dmg = ctx.effectiveDamage(m.damage());
        int delay = b.integer("follow_up_delay", 0);
        double followDmg = b.num("follow_up_damage", 0);
        java.util.Map<net.minecraft.world.entity.LivingEntity, Integer> castHits =
                delay > 0 && followDmg > 0 ? new java.util.IdentityHashMap<>() : null;
        ctx.fx("strike", a, end, ticks, width);
        ctx.spawnShot(a, dir, speed, width, ctx.range(), null, 0, b.flag("pierce", true), false, 0, dmg, castHits);

        if (delay > 0 && followDmg > 0)
            ctx.queueShot(a, dir, width, ctx.effectiveDamage(followDmg), ctx.now() + delay, castHits);
        return true;
    }
}
