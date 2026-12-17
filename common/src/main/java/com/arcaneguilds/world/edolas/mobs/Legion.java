package com.arcaneguilds.world.edolas.mobs;

import com.arcaneguilds.world.edolas.lacrima.EdolasRegistry;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * E3.4: a Legion, the winged beast of the Sky Isles. Feed it Refined Lacrima Cores to tame it (a third of cores
 * win it over); its owner can then ride it. It needs no fuel: the no-engine way to fly. Ridden, it flies where
 * the rider looks while they hold forward, and glides down gently otherwise. It never takes fall damage.
 */
public class Legion extends PathfinderMob {
    public static final int TAME_CHANCE_IN = 3;
    public static final double FLY_SPEED = 0.9, CLIMB = 0.6, GLIDE_SINK = 0.06;
    private static final EntityDataAccessor<Boolean> TAMED = SynchedEntityData.defineId(Legion.class, EntityDataSerializers.BOOLEAN);

    private @Nullable UUID owner;

    public Legion(EntityType<? extends Legion> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder attributes() {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 40)
                .add(Attributes.MOVEMENT_SPEED, 0.25)
                .add(Attributes.ARMOR, 4)
                .add(Attributes.SAFE_FALL_DISTANCE, 1024);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(TAMED, false);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new PanicGoal(this, 1.4));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    /** E4.1: makes this the Fairy Hunter's mount: no will of its own (its rider steers it), no falling, no taming. */
    public void harness() {
        addTag(com.arcaneguilds.world.edolas.boss.HunterRules.MOUNT_TAG);
        unharnessGoals();
        setNoGravity(true);
        setPersistenceRequired();
    }

    public boolean harnessed() {
        return getTags().contains(com.arcaneguilds.world.edolas.boss.HunterRules.MOUNT_TAG);
    }

    private void unharnessGoals() {
        goalSelector.removeAllGoals(g -> true);
        targetSelector.removeAllGoals(g -> true);
    }

    public boolean tamed() {
        return entityData.get(TAMED);
    }

    public @Nullable UUID owner() {
        return owner;
    }

    public void tameBy(Player p) {
        owner = p.getUUID();
        entityData.set(TAMED, true);
        setPersistenceRequired();
        if (p instanceof net.minecraft.server.level.ServerPlayer sp) com.arcaneguilds.world.edolas.journey.Journey.tamed(sp);  // E3.8
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        var held = player.getItemInHand(hand);
        if (harnessed()) return InteractionResult.PASS;  // the Fairy Hunter's Legion won't take a core from you
        if (held.is(EdolasRegistry.REFINED_CORE.get())) {
            if (level().isClientSide) return InteractionResult.SUCCESS;
            if (tamed()) {
                heal(10);
                held.consume(1, player);
                return InteractionResult.CONSUME;
            }
            held.consume(1, player);
            var server = (ServerLevel) level();
            if (random.nextInt(TAME_CHANCE_IN) == 0) {
                tameBy(player);
                server.sendParticles(ParticleTypes.HEART, getX(), getY() + 1.6, getZ(), 7, .6, .4, .6, 0);
                player.displayClientMessage(Component.literal("The Legion lowers its head to you. Right-click to ride."), true);
            } else {
                server.sendParticles(ParticleTypes.SMOKE, getX(), getY() + 1.6, getZ(), 7, .6, .4, .6, 0);
            }
            playSound(SoundEvents.PARROT_EAT, 1f, .7f);
            return InteractionResult.CONSUME;
        }
        if (held.isEmpty() && tamed() && !isVehicle() && !player.isShiftKeyDown()) {
            if (!player.getUUID().equals(owner)) {
                if (!level().isClientSide) player.displayClientMessage(Component.literal("This Legion answers only to its rider."), true);
                return InteractionResult.sidedSuccess(level().isClientSide);
            }
            if (!level().isClientSide) player.startRiding(this);
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        return super.mobInteract(player, hand);
    }

    @Override
    public @Nullable LivingEntity getControllingPassenger() {
        return getFirstPassenger() instanceof Player p ? p : null;
    }

    @Override
    protected Vec3 getPassengerAttachmentPoint(Entity passenger, net.minecraft.world.entity.EntityDimensions dims, float scale) {
        return new Vec3(0, dims.height() * 0.85, -0.2);
    }

    /** Ridden flight: forward flies along the rider's look, back slows, no input glides down. */
    @Override
    public void travel(Vec3 input) {
        if (!(getControllingPassenger() instanceof Player rider) || !isAlive()) {
            super.travel(input);
            return;
        }
        setYRot(rider.getYRot());
        yRotO = getYRot();
        setXRot(rider.getXRot() * 0.5f);
        yBodyRot = yHeadRot = getYRot();
        fallDistance = 0;
        Vec3 look = rider.getLookAngle();
        Vec3 want;
        if (rider.zza > 0) want = new Vec3(look.x * FLY_SPEED, look.y * FLY_SPEED + (look.y > 0 ? CLIMB * look.y : 0), look.z * FLY_SPEED);
        else if (rider.zza < 0) want = new Vec3(0, -GLIDE_SINK, 0);
        else want = getDeltaMovement().multiply(0.9, 0, 0.9).add(0, -GLIDE_SINK, 0);
        Vec3 dm = getDeltaMovement().lerp(want, 0.15);
        setDeltaMovement(dm);
        move(MoverType.SELF, dm);
        calculateEntityAnimation(true);
    }

    @Override
    public boolean isControlledByLocalInstance() {
        return getControllingPassenger() instanceof Player p ? p.isLocalPlayer() : isEffectiveAi();
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    /** Whether it's in the air (wings spread): the model flaps harder. */
    public boolean flying() {
        return !onGround() && !isInWater();
    }

    @Override
    public void tick() {
        super.tick();
        // Unridden in the air, it glides rather than drops.
        // A Fairy Hunter's Legion with no hunter aboard leaves.
        if (harnessed() && !isVehicle() && !level().isClientSide && tickCount % 100 == 0) {
            discard();
            return;
        }
        if (!isVehicle() && !onGround() && getDeltaMovement().y < -0.12) setDeltaMovement(getDeltaMovement().multiply(1, 0.6, 1));
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return !tamed() && super.removeWhenFarAway(distance);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (owner != null) tag.putUUID("owner", owner);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        owner = tag.hasUUID("owner") ? tag.getUUID("owner") : null;
        entityData.set(TAMED, owner != null);
        if (harnessed()) unharnessGoals();
    }
}
