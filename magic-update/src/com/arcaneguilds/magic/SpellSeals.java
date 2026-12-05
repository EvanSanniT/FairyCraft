package com.arcaneguilds.magic;

import com.arcaneguilds.guild.GuildData;
import com.arcaneguilds.registry.ModRegistry;
import java.util.Comparator;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** One short-lived world-space seal per mage. Its position stays where the first opponent was hit. */
final class SpellSeals {
    private record Seal(ServerLevel level, Element element, MagicType type, Vec3 center, long started) {}
    private static final Map<ServerPlayer, Seal> SEALS = new WeakHashMap<>();
    private static final int WINDOW = 100;

    private SpellSeals() {}

    static void mark(ServerPlayer mage, Vec3 point) {
        var data = mage.getData(ModRegistry.MAGIC);
        long now = Spells.clock(mage);
        var last = SEALS.get(mage);
        if (last != null && last.started() == now) return;
        var seal = new Seal(mage.serverLevel(), data.element(), data.type(), point, now);
        SEALS.put(mage, seal);
        glyph(seal);
    }

    static void tick(ServerPlayer mage) {
        var seal = SEALS.get(mage);
        if (seal == null) return;
        var data = mage.getData(ModRegistry.MAGIC);
        long age = Spells.clock(mage) - seal.started();
        if (age >= WINDOW || mage.serverLevel() != seal.level() || data.type() != seal.type()
            || data.element() != seal.element() || !mage.isAlive() || mage.isSpectator()) {
            clear(mage);
        } else if (age > 0 && age % 15 == 0) glyph(seal);
    }

    static void clear(ServerPlayer mage) { SEALS.remove(mage); }

    private static void glyph(Seal seal) {
        Vec3 p = seal.center();
        seal.level().sendParticles(CastCircles.of(seal.element()), p.x, p.y, p.z, 0, 0, 1, 0, CastCircles.SEAL);
    }

    static boolean discharge(ServerPlayer mage, int tier) {
        Seal seal = SEALS.remove(mage);
        if (seal == null || seal.level() != mage.serverLevel() || Spells.clock(mage) - seal.started() >= WINDOW) return false;
        var data = mage.getData(ModRegistry.MAGIC);
        if (data.element() != seal.element() || data.type() != seal.type()) return false;
        Vec3 center = seal.center();
        if (mage.distanceToSqr(center) > 32 * 32 || !visible(seal.level(), mage.getEyePosition(), center, mage)) return false;
        double radius = (seal.type() == MagicType.HOLDER ? 3.75 : 2.75) + 0.5 * tier;
        ServerLevel level = seal.level();
        level.sendParticles(CastCircles.of(seal.element()), center.x, center.y + 0.1, center.z, 0, 0, 1, 0, CastCircles.FIELD);
        level.playSound(null, center.x, center.y, center.z, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.8f, 0.85f);
        mage.displayClientMessage(Component.translatable(seal.element().translationKey() + ".seal").withStyle(seal.element().chatColor), true);
        boolean water = seal.element() == Element.WATER;
        var guilds = GuildData.get(mage.server);
        var targets = level.getEntitiesOfClass(LivingEntity.class, new AABB(center, center).inflate(radius + 1), target ->
            target.isAlive() && target.distanceToSqr(center) <= radius * radius && visible(level, center, target.getEyePosition(), mage)
            && (water ? target instanceof ServerPlayer ally && !ally.isSpectator() &&
                (ally == mage || guilds.sameGuild(mage.getUUID(), ally.getUUID())) : Spells.isEnemy(level, mage, target)))
            .stream().sorted(Comparator.comparingDouble(target -> target.distanceToSqr(center))).limit(4 + tier).toList();
        boolean effective = false;
        for (var target : targets) {
            switch (seal.element()) {
                case FIRE -> {
                    target.igniteForSeconds(3 + tier);
                    Spells.hurt(mage, target, 3 + tier);
                    level.sendParticles(ParticleTypes.FLAME, target.getX(), target.getY(0.5), target.getZ(), 26, 0.35, 0.6, 0.35, 0.05);
                }
                case WATER -> {
                    if (target.getHealth() >= target.getMaxHealth() && !target.isOnFire()) continue;
                    target.clearFire();
                    target.heal(3 + tier);
                    level.sendParticles(ParticleTypes.SPLASH, target.getX(), target.getY(0.5), target.getZ(), 18, 0.4, 0.35, 0.4, 0.04);
                }
                case WIND -> {
                    target.push(0, 0.48 + tier * 0.1, 0);
                    target.hurtMarked = true;
                    level.sendParticles(ParticleTypes.CLOUD, target.getX(), target.getY(), target.getZ(), 12, 0.3, 0.2, 0.3, 0.04);
                }
                case EARTH -> target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 50 + 15 * tier, 2));
                case LIGHTNING -> {
                    CastCircles.trail(mage, center.add(0, 3, 0), target.getEyePosition());
                    Spells.hurt(mage, target, 4 + tier);
                }
                case ICE -> {
                    target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40 + 10 * tier, 1));
                    level.sendParticles(ParticleTypes.SNOWFLAKE, target.getX(), target.getY(0.35), target.getZ(), 16, 0.3, 0.3, 0.3, 0.04);
                }
                default -> { continue; }
            }
            effective = true;
        }
        return effective;
    }

    private static boolean visible(ServerLevel level, Vec3 from, Vec3 to, ServerPlayer mage) {
        return level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, mage)).getType() == HitResult.Type.MISS;
    }
}
