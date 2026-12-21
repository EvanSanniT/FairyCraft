package com.arcaneguilds.magic;

import com.arcaneguilds.magic.kit.MoveDef;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/**
 * Phase 4 Part 5 (combat feel): mobs react to spell hits by their weight. Small mobs (chickens, slimes, bats) are
 * thrown back further, bosses and big quest foes barely move, and a big hit staggers anything that isn't heavy.
 * Players are left alone: PvP knockback stays exactly as each spell defines it.
 */
public final class MobWeight {
    private MobWeight() {}

    /** Narrower and shorter than this is a small mob. */
    public static final double SMALL_WIDTH = .8, SMALL_HEIGHT = 1.2;
    /** Bosses, and anything with this much real max health or more (big quest foes), count as heavy. */
    public static final float HEAVY_HEALTH = 100f;
    /** A spell listing this much damage or more staggers its target. */
    public static final double STAGGER_DAMAGE = 14;
    public static final int STAGGER_TICKS = 8;
    /** Extra push for small mobs, and how much of the hit's push a heavy mob keeps. */
    public static final double SMALL_PUSH = .35, SMALL_LIFT = .15, HEAVY_KEEP = .25;

    public static boolean heavy(LivingEntity e) {
        return e.getType().is(Power.BOSSES) || e.getMaxHealth() >= HEAVY_HEALTH;
    }

    public static boolean small(LivingEntity e) {
        return !heavy(e) && e.getBbWidth() < SMALL_WIDTH && e.getBbHeight() < SMALL_HEIGHT;
    }

    /** Called once a spell hit has landed on {@code e}. */
    public static void react(ServerPlayer caster, MoveDef m, LivingEntity e) {
        if (e instanceof Player || e == caster || !e.isAlive()) return;
        if (heavy(e)) {
            var v = e.getDeltaMovement();
            e.setDeltaMovement(v.x * HEAVY_KEEP, Math.min(v.y, .05), v.z * HEAVY_KEEP);
            e.hurtMarked = true;
            return;
        }
        if (small(e)) {
            double dx = e.getX() - caster.getX(), dz = e.getZ() - caster.getZ();
            double len = Math.sqrt(dx * dx + dz * dz);
            if (len < 1e-3) {
                var look = caster.getLookAngle();
                dx = look.x;
                dz = look.z;
                len = Math.max(1e-3, Math.sqrt(dx * dx + dz * dz));
            }
            e.push(dx / len * SMALL_PUSH, SMALL_LIFT, dz / len * SMALL_PUSH);
            e.hurtMarked = true;
        }
        if (m.damage() >= STAGGER_DAMAGE)
            e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, STAGGER_TICKS, 2, false, false));
    }
}
