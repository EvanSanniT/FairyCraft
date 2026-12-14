package com.arcaneguilds.world.edolas.counterpart;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;
import java.util.UUID;

/**
 * E3.6: a player's Edolas counterpart. Drawn with its owner's own skin, colours turned around (done on each
 * client from the skin it already has). Only its owner can talk to it or hurt it. It exists only while a player is
 * within {@link CounterpartRules#PRESENCE} blocks, and is never saved with the world.
 */
public class Counterpart extends PathfinderMob {
    private static final EntityDataAccessor<Optional<UUID>> OWNER = SynchedEntityData.defineId(Counterpart.class, EntityDataSerializers.OPTIONAL_UUID);
    private static final EntityDataAccessor<Boolean> HOSTILE = SynchedEntityData.defineId(Counterpart.class, EntityDataSerializers.BOOLEAN);

    public Counterpart(EntityType<? extends Counterpart> type, Level level) {
        super(type, level);
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder attributes() {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 40)
                .add(Attributes.ATTACK_DAMAGE, 5)
                .add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.FOLLOW_RANGE, 32);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(OWNER, Optional.empty());
        b.define(HOSTILE, false);
    }

    public @Nullable UUID owner() {
        return entityData.get(OWNER).orElse(null);
    }

    public void setOwner(UUID owner, String title) {
        entityData.set(OWNER, Optional.of(owner));
        setCustomName(Component.literal(title));
        setCustomNameVisible(true);
    }

    public boolean hostile() {
        return entityData.get(HOSTILE);
    }

    /** Turns to fight its owner. */
    public void fight(ServerPlayer owner) {
        entityData.set(HOSTILE, true);
        setTarget(owner);
        setAggressive(true);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.2, true) {
            @Override
            public boolean canUse() {
                return hostile() && super.canUse();
            }
        });
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.6) {
            @Override
            public boolean canUse() {
                return !hostile() && super.canUse();
            }
        });
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 10));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide || tickCount % 20 != 0) return;
        // Nobody near: gone until someone comes back (its record keeps the story).
        if (level().getNearestPlayer(this, CounterpartRules.PRESENCE) == null) discard();
        // A fight with someone who left or died ends quietly.
        if (hostile() && (getTarget() == null || !getTarget().isAlive())) {
            entityData.set(HOSTILE, false);
            setAggressive(false);
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        // Only its owner can hurt it; striking it first starts the fight.
        if (level().isClientSide) return super.hurt(source, amount);
        if (!(source.getEntity() instanceof ServerPlayer p) || !p.getUUID().equals(owner())) return false;
        if (!hostile()) CounterpartQuest.fight(p, this);
        return super.hurt(source, amount);
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (!level().isClientSide && source.getEntity() instanceof ServerPlayer p && p.getUUID().equals(owner()))
            CounterpartQuest.defeated(p, this);
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (player instanceof ServerPlayer sp) CounterpartQuest.talk(sp, this);
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    /** Never written to the world: a counterpart is spawned fresh for each visit. */
    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (owner() != null) tag.putUUID("owner", owner());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.hasUUID("owner")) entityData.set(OWNER, Optional.of(tag.getUUID("owner")));
    }
}
