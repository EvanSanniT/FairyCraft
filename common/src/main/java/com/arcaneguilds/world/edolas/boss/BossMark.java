package com.arcaneguilds.world.edolas.boss;

import com.arcaneguilds.world.edolas.arms.ArmsRegistry;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * E3.7: a boss's area attack, drawn on every client by {@code BossFx} with the shared VFX toolkit:
 * <ul>
 *   <li><b>Wave</b> (Rose Captain): a rose ring that spreads from where she stood. Anyone on the ground at its
 *   edge is Softened, slowed and weakened; jumping over it dodges.</li>
 *   <li><b>Slice</b> (Panther Captain): a blade wall along a line. It is drawn as a faint warning first, then cuts
 *   whoever stands in it every half second until it fades, closing off part of the arena.</li>
 * </ul>
 * Only players are hit, and never a block. Never saved: a mark lasts a few seconds.
 */
public class BossMark extends Entity {
    public enum Kind { WAVE, SLICE }

    private static final EntityDataAccessor<Byte> KIND = SynchedEntityData.defineId(BossMark.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Float> ANGLE = SynchedEntityData.defineId(BossMark.class, EntityDataSerializers.FLOAT);

    private @Nullable UUID owner;
    private final Set<UUID> struck = new HashSet<>();

    public BossMark(EntityType<? extends BossMark> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
    }

    public static BossMark wave(ServerLevel level, LivingEntity by) {
        return spawn(level, by, Kind.WAVE, 0);
    }

    /** A slice from {@code by}'s feet along {@code yawDegrees} (Minecraft yaw: 0 faces +z). */
    public static BossMark slice(ServerLevel level, LivingEntity by, float yawDegrees) {
        return spawn(level, by, Kind.SLICE, yawDegrees);
    }

    private static BossMark spawn(ServerLevel level, LivingEntity by, Kind kind, float angle) {
        var m = new BossMark(BossRegistry.MARK.get(), level);
        m.moveTo(by.getX(), by.getY(), by.getZ(), angle, 0);
        m.entityData.set(KIND, (byte) kind.ordinal());
        m.entityData.set(ANGLE, angle);
        m.owner = by.getUUID();
        level.addFreshEntity(m);
        return m;
    }

    public Kind kind() {
        return Kind.values()[Math.clamp(entityData.get(KIND), 0, Kind.values().length - 1)];
    }

    /** The slice's direction on the ground, as a unit vector. */
    public Vec3 direction() {
        return Vec3.directionFromRotation(0, entityData.get(ANGLE));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        b.define(KIND, (byte) 0);
        b.define(ANGLE, 0f);
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level)) return;
        int age = tickCount;
        switch (kind()) {
            case WAVE -> {
                if (age > BossRules.waveLife()) {
                    discard();
                    return;
                }
                double r = BossRules.waveRadius(age);
                for (ServerPlayer p : level.players()) {
                    if (!fair(p) || struck.contains(p.getUUID()) || Math.abs(p.getY() - getY()) > 3) continue;
                    double d = Math.sqrt(p.distanceToSqr(getX(), p.getY(), getZ()));
                    if (!BossRules.waveHits(d, r, p.onGround())) continue;
                    struck.add(p.getUUID());
                    p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, BossRules.SOFTEN_TICKS, 1), owner(level));
                    p.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, BossRules.SOFTEN_TICKS, 0), owner(level));
                    p.addEffect(new MobEffectInstance(ArmsRegistry.softened(), BossRules.SOFTEN_TICKS, 0), owner(level));
                }
            }
            case SLICE -> {
                if (age >= BossRules.SLICE_LIFE) {
                    discard();
                    return;
                }
                if (age < BossRules.SLICE_WARN || (age - BossRules.SLICE_WARN) % BossRules.SLICE_HIT_EVERY != 0) return;
                Vec3 dir = direction();
                for (ServerPlayer p : level.players()) {
                    if (!fair(p) || p.getY() < getY() - 1 || p.getY() > getY() + 3) continue;
                    if (!BossRules.inSlice(getX(), getZ(), dir.x, dir.z, p.getX(), p.getZ())) continue;
                    if (p.hurt(source(level), BossRules.SLICE_DAMAGE)) {
                        // Thrown clear of the blade, to whichever side they stood.
                        double side = Math.signum((p.getX() - getX()) * dir.z - (p.getZ() - getZ()) * dir.x);
                        p.knockback(0.6, side * dir.z, -side * dir.x);
                    }
                }
            }
        }
    }

    private static boolean fair(ServerPlayer p) {
        return p.isAlive() && !p.isCreative() && !p.isSpectator();
    }

    private @Nullable Entity owner(ServerLevel level) {
        return owner == null ? null : level.getEntity(owner);
    }

    private DamageSource source(ServerLevel level) {
        return owner(level) instanceof LivingEntity boss ? damageSources().mobAttack(boss) : damageSources().magic();
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}
}
