package com.arcaneguilds.magic;

import com.arcaneguilds.core.ArcaneGuilds;
import com.arcaneguilds.magic.kit.MoveDef;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Step 4.6 (Evan, Dec 19): Iced Shell, Ice-Make's last move on the Prestige V rung. The caster gives their life to
 * seal the target in ice, and the fight counts as nobody's win: the caster dies with no killer (nobody gets the
 * kill, the bounty or the quest credit), and the target is frozen solid, untouchable and unable to act for
 * {@link #SEAL_TICKS}, then thaws with full health, so nobody can finish it off while it is sealed either.
 */
public final class IcedShell {
    private IcedShell() {}

    /** How long the seal holds: 60 seconds. */
    public static final int SEAL_TICKS = 1200;

    public static final ResourceKey<DamageType> DAMAGE =
            ResourceKey.create(Registries.DAMAGE_TYPE, ArcaneGuilds.id("iced_shell"));

    private record Seal(long until, boolean hadNoAi) {}

    private static final Map<LivingEntity, Seal> SEALS = new WeakHashMap<>();

    /** True for a move that runs this rule ({@code behavior.iced_shell}). */
    public static boolean is(MoveDef m) {
        return m != null && m.behavior().flag("iced_shell", false);
    }

    /** True while {@code e} is sealed in Iced Shell. */
    public static boolean sealed(LivingEntity e) {
        var s = SEALS.get(e);
        if (s == null) return false;
        if (!e.isAlive() || e.getServer() == null || now(e.getServer()) >= s.until) {
            thaw(e, s);
            SEALS.remove(e);
            return false;
        }
        return true;
    }

    /** A hit that must not land: on a sealed target, or dealt by a sealed one. Only a true kill (/kill) gets through. */
    public static boolean blocks(LivingEntity victim, DamageSource source) {
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return false;
        if (sealed(victim)) return true;
        return source.getEntity() instanceof LivingEntity by && sealed(by);
    }

    /** The spell reached {@code target}: seal it and spend the caster. True when the seal landed. */
    public static boolean seal(ServerPlayer caster, MoveDef m, LivingEntity target) {
        if (target == null || target == caster || !target.isAlive() || !caster.isAlive() || sealed(target)) return false;
        long until = now(caster.server) + SEAL_TICKS;
        boolean hadNoAi = target instanceof Mob mob && mob.isNoAi();
        SEALS.put(target, new Seal(until, hadNoAi));
        if (target instanceof Mob mob) {
            mob.setNoAi(true);
            mob.setTarget(null);
        }
        target.clearFire();
        target.setDeltaMovement(Vec3.ZERO);
        target.setTicksFrozen(target.getTicksRequiredToFreeze() + 40);
        Casting.pin(target, until, false, m, true);
        if (caster.level() instanceof ServerLevel level) {
            level.playSound(null, target.getX(), target.getY(), target.getZ(), SoundEvents.GLASS_BREAK,
                    SoundSource.PLAYERS, 1.2f, 0.6f);
            level.playSound(null, target.getX(), target.getY(), target.getZ(), SoundEvents.POWDER_SNOW_PLACE,
                    SoundSource.PLAYERS, 1.5f, 0.8f);
            var line = Component.translatable("magic.arcaneguilds.iced_shell", caster.getDisplayName(),
                    target.getDisplayName());
            for (var other : level.players())
                if (other.distanceToSqr(target) < 64 * 64) other.sendSystemMessage(line);
        }
        // A duel (Brad's /duel) ends as a draw before the caster falls, so it is not a forfeit win.
        com.arcaneguilds.land.Duels.callOff(caster);
        if (target instanceof ServerPlayer sealedPlayer) com.arcaneguilds.land.Duels.callOff(sealedPlayer);
        spend(caster);
        return true;
    }

    /** The caster dies with no killer, so nobody is credited with the fight. */
    static void spend(ServerPlayer p) {
        p.setLastHurtByMob(null);
        p.setLastHurtByPlayer(null);
        var source = new DamageSource(p.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(DAMAGE));
        p.hurt(source, Float.MAX_VALUE);
        if (p.isAlive()) {
            p.setHealth(0);
            p.die(source);
        }
    }

    /** Every server tick: hold the sealed still and frosted; thaw the ones whose time is up. */
    public static void tick(MinecraftServer server) {
        if (SEALS.isEmpty()) return;
        long time = now(server);
        for (var e : new ArrayList<>(SEALS.keySet())) {
            var s = SEALS.get(e);
            if (s == null) continue;
            if (!e.isAlive() || e.isRemoved() || time >= s.until) {
                SEALS.remove(e);
                thaw(e, s);
                continue;
            }
            e.setDeltaMovement(Vec3.ZERO);
            e.setTicksFrozen(e.getTicksRequiredToFreeze() + 40);
            e.clearFire();
            if (e instanceof Mob mob) mob.setTarget(null);
        }
    }

    private static void thaw(LivingEntity e, Seal s) {
        if (e instanceof Mob mob) mob.setNoAi(s.hadNoAi);
        e.setTicksFrozen(0);
        if (e.isAlive()) e.setHealth(e.getMaxHealth());
    }

    private static long now(MinecraftServer server) {
        return server.overworld().getGameTime();
    }
}
