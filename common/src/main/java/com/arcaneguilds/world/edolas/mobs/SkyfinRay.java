package com.arcaneguilds.world.edolas.mobs;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * E3.4: a Skyfin Ray, a gentle flat flyer that circles slowly under the floating islands. The air it beats lifts:
 * players in the column above it (3 blocks across, up to {@link #UPDRAFT_HEIGHT} up) are carried upward, then
 * drift down softly. It never attacks.
 */
public class SkyfinRay extends PathfinderMob {
    public static final double UPDRAFT_RADIUS = 3, UPDRAFT_HEIGHT = 10, CIRCLE = 9;
    private @Nullable BlockPos home;
    private float angle;

    public SkyfinRay(EntityType<? extends SkyfinRay> type, Level level) {
        super(type, level);
        setNoGravity(true);
    }

    public static AttributeSupplier.Builder attributes() {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 20)
                .add(Attributes.MOVEMENT_SPEED, 0.2)
                .add(Attributes.FLYING_SPEED, 0.2);
    }

    public void home(BlockPos at) {
        home = at;
    }

    @Override
    protected void registerGoals() {}

    @Override
    public void travel(Vec3 input) {
        if (!isEffectiveAi()) {
            super.travel(input);
            return;
        }
        if (home == null) home = blockPosition();
        // Circle the home point, bobbing gently; turned to face the way it swims.
        angle += 0.012f;
        double tx = home.getX() + 0.5 + Math.cos(angle) * CIRCLE, tz = home.getZ() + 0.5 + Math.sin(angle) * CIRCLE;
        double ty = home.getY() + Math.sin(angle * 3) * 1.2;
        Vec3 want = new Vec3(tx - getX(), ty - getY(), tz - getZ()).scale(0.05);
        if (want.length() > 0.25) want = want.normalize().scale(0.25);
        setDeltaMovement(getDeltaMovement().lerp(want, 0.2));
        move(MoverType.SELF, getDeltaMovement());
        var dm = getDeltaMovement();
        if (dm.horizontalDistanceSqr() > 1e-4) {
            setYRot((float) (Mth.atan2(dm.z, dm.x) * Mth.RAD_TO_DEG) - 90);
            yBodyRot = yHeadRot = getYRot();
        }
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!level().isClientSide && tickCount % 10 == 0) updraft((ServerLevel) level());
    }

    /** Lifts players in the column above. */
    public void updraft(ServerLevel level) {
        var box = new AABB(getX() - UPDRAFT_RADIUS, getY(), getZ() - UPDRAFT_RADIUS,
                getX() + UPDRAFT_RADIUS, getY() + UPDRAFT_HEIGHT, getZ() + UPDRAFT_RADIUS);
        for (ServerPlayer p : level.getEntitiesOfClass(ServerPlayer.class, box, p -> !p.isSpectator() && !p.getAbilities().flying)) {
            p.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 25, 3, true, false));
            p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 100, 0, true, false));
        }
        if (random.nextInt(3) == 0)
            level.sendParticles(net.minecraft.core.particles.ParticleTypes.CLOUD, getX(), getY() + 1, getZ(), 3, 1.2, .5, 1.2, .02);
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, net.minecraft.world.damagesource.DamageSource source) {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return distance > 128 * 128;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (home != null) tag.put("home", NbtUtils.writeBlockPos(home));
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        home = NbtUtils.readBlockPos(tag, "home").orElse(null);
    }
}
