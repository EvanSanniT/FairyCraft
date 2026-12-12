package com.arcaneguilds.magic.behavior;

import com.arcaneguilds.magic.kit.BehaviorDef;
import com.arcaneguilds.magic.kit.KnownBehaviors;

import net.minecraft.world.phys.Vec3;

import java.util.List;

/** Celestial spirit summon strikes (single-target gate bolt or aimed wave knockback). */
public final class SummonBehavior implements SpellBehavior {
    private static final double MIN_SPEED = 2.0;

    @Override
    public String id() {
        return KnownBehaviors.SUMMON;
    }

    /** Pure rule: a wave with {@code self_damage} splashes its caster until the move is mastered (Level 5). */
    public static boolean splashesCaster(double selfDamage, int moveLevel) {
        return selfDamage > 0 && moveLevel < com.arcaneguilds.magic.progress.Mastery.MAX_LEVEL;
    }

    @Override
    public boolean execute(BehaviorContext ctx) {
        BehaviorDef b = ctx.params();
        Vec3 a = ctx.eye(), dir = ctx.look();
        if ("wave".equals(b.text("kind", "single_shot"))) {
            Vec3 spot = ctx.aimedSpot(1.0), flat = ctx.flatDir();
            double radius = ctx.netRadius();
            int duration = b.integer("duration_ticks", 22);
            double kb = b.num("knockback", 0.65);
            double vp = b.num("vertical_push", 0.25);
            double selfDmg = b.num("self_damage", 0.0);
            ctx.fx("strike", spot, spot.add(flat), duration, radius);
            for (var e : ctx.blast(spot.add(0, 0.9, 0), radius, ctx.move().damage(), List.of())) {
                Vec3 away = e.position().subtract(ctx.caster().position());
                Vec3 push = away.lengthSqr() < 1e-4 ? flat : away.normalize();
                e.push(push.x * kb, vp, push.z * kb);
            }
            // Aquarius's temper (Evan, Dec 10: "that's funny, leave it in"): the wave splashes its caster
            // too, until the move reaches Level 5.
            int level = com.arcaneguilds.magic.progress.Mastery.level(
                    com.arcaneguilds.core.platform.PlayerStore.INSTANCE.magic(ctx.caster()), ctx.move());
            if (splashesCaster(selfDmg, level))
                ctx.caster().hurt(ctx.caster().damageSources().magic(), (float) selfDmg);
            return true;
        }

        if ("sentinel".equals(b.text("kind", ""))) {
            Vec3 spot = ctx.aimedSpot(1.0);
            int duration = b.integer("duration_ticks", 160);
            int interval = Math.max(1, b.integer("pulse_ticks", 40));
            int pulses = Math.max(1, duration / interval);
            ctx.fx("strike", spot, spot.add(ctx.flatDir()), duration, ctx.netRadius());
            ctx.addRain(spot.add(0, .9, 0), ctx.netRadius(), ctx.move().damage() / pulses,
                    pulses, interval, ctx.now());
            return true;
        }
        double speed = b.num("speed", MIN_SPEED);
        double width = b.num("width", 0.45);
        double range = ctx.move().range();
        Vec3 end = ctx.clip(a, a.add(dir.scale(range)));
        int ticks = Math.max(2, (int) Math.round(a.distanceTo(end) / speed));
        ctx.fx("strike", a, end, ticks, 1);
        ctx.spawnShot(a, dir, speed, width, range, null, 0, false, false, 0,
                ctx.effectiveDamage(ctx.move().damage()), null);
        return true;
    }
}
