package com.arcaneguilds.world.edolas.raid;

import com.arcaneguilds.world.edolas.arms.Arms;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * E4.2: a hangar turret. Sit in it and it fires on its own every {@link RaidRules#TURRET_COOLDOWN} ticks: at the
 * Dorma Anim while its shield is up (each shot wears the shield down, {@link DormaAnim#turretHit}), otherwise at the
 * nearest Royal add. Its shots never touch a block. It is part of the raid and goes with it.
 */
public class RaidTurret extends Entity {
    private int cooldown;

    public RaidTurret(EntityType<? extends RaidTurret> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {}

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (isVehicle() || player.isShiftKeyDown()) return InteractionResult.PASS;
        if (!level().isClientSide) player.startRiding(this);
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override
    protected Vec3 getPassengerAttachmentPoint(Entity passenger, EntityDimensions dims, float scale) {
        return new Vec3(0, dims.height() * 0.55, 0);
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level) || !(getFirstPassenger() instanceof Player gunner)) return;
        if (cooldown > 0) {
            cooldown--;
            return;
        }
        LivingEntity target = target(level);
        if (target == null) return;
        fireAt(level, target);
        cooldown = RaidRules.TURRET_COOLDOWN;
        Vec3 to = target.position().subtract(position());
        setYRot((float) Math.toDegrees(Math.atan2(-to.x, to.z)));
    }

    /** The shielded Dorma Anim first, else the nearest add in range. */
    @Nullable LivingEntity target(ServerLevel level) {
        DormaAnim boss = Raid.boss(level);
        if (boss == null) return null;
        double r2 = RaidRules.TURRET_RANGE * RaidRules.TURRET_RANGE;
        if (boss.shielded() && boss.distanceToSqr(this) <= r2) return boss;
        LivingEntity best = null;
        double bestD = r2;
        for (var id : boss.adds()) {
            if (!(level.getEntity(id) instanceof LivingEntity add) || !add.isAlive()) continue;
            double d = add.distanceToSqr(this);
            if (d < bestD) {
                bestD = d;
                best = add;
            }
        }
        return best;
    }

    /** One shot. Public for tests. */
    public void fireAt(ServerLevel level, LivingEntity target) {
        Vec3 from = position().add(0, 1.4, 0);
        Vec3 dir = target.position().add(0, target.getBbHeight() / 2, 0).subtract(from).normalize();
        if (target instanceof DormaAnim boss) boss.turretHit();
        else target.hurt(damageSources().indirectMagic(this, getFirstPassenger()), RaidRules.TURRET_ADD_DAMAGE);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.FIREWORK_ROCKET_BLAST, SoundSource.PLAYERS, 2f, 0.6f);
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, from.x + dir.x, from.y + dir.y, from.z + dir.z, 6, 0.1, 0.1, 0.1, 0.05);
        Arms.fxAt(level, this, "air_blast", from, dir, 1);
    }

    @Override
    public boolean isPickable() {
        return !isRemoved();
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return false;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}
}
