package com.arcaneguilds.magic;

import com.arcaneguilds.magic.balance.FairFights;
import com.arcaneguilds.magic.kit.MagicRole;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * Slows follow the same rule as holds (Evan, Dec 22): once a slow ends, that player can't be slowed again for 1.5 s,
 * and a second slow never replaces or extends one that is still running. Only players get the break; quest foes and
 * bosses are slowed as before. Self-slows (exhaustion, a rookie Direct Line) and boss attacks don't pass through here.
 */
public final class SlowBreak {
    private SlowBreak() {}

    private record Slow(long since, long until) {}

    private static final Map<LivingEntity, Slow> slows = new WeakHashMap<>();

    /** Slows {@code target} with vanilla Slowness if the rule allows it. */
    public static boolean slow(LivingEntity target, int ticks, int amplifier, Entity source) {
        return slow(target, new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, ticks, amplifier), source);
    }

    public static boolean slow(LivingEntity target, MobEffectInstance slowness, Entity source) {
        if (!start(target, slowness.getDuration()) || !target.addEffect(slowness, source)) return false;
        if (target != source && target.getServer() != null)
            Openings.slowed(source, slowness.getDuration(), target.getServer().overworld().getGameTime());
        return true;
    }

    /**
     * True when a slow of this length may start now, and notes it. The half-second drag of Control magics is too short
     * to use up the break, so it never shields a player from a real slow, but it can't land during the break either.
     */
    static boolean start(LivingEntity target, int ticks) {
        if (!(target instanceof ServerPlayer player)) return true;
        long now = player.server.overworld().getGameTime();
        Slow last = slows.get(player);
        // One hit can slow in two ways at once: the longer one counts.
        boolean sameHit = last != null && last.since == now;
        if (last != null && !sameHit && now < last.until + FairFights.FREE_WINDOW_TICKS) return false;
        if (ticks > MagicRole.CONTROL_SLOW_TICKS)
            slows.put(player, new Slow(now, Math.max(now + ticks, sameHit ? last.until : 0)));
        return true;
    }
}
