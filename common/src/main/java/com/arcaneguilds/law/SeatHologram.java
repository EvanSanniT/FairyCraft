package com.arcaneguilds.law;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

import org.jetbrains.annotations.Nullable;

import java.util.Optional;
import java.util.UUID;

/**
 * The hologram over one of the Council's nine seats: a blue picture of whoever owns it, sitting there, or an empty light.
 * The Council's members in the show attend that way. It steps aside while its owner is in the hall themselves, and it is
 * put there again by {@link CouncilSeats} whenever the hall is loaded, so nothing of it is saved.
 */
public class SeatHologram extends Entity {
    private static final EntityDataAccessor<Integer> SEAT = SynchedEntityData.defineId(SeatHologram.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<String> NAME = SynchedEntityData.defineId(SeatHologram.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Optional<UUID>> OWNER = SynchedEntityData.defineId(SeatHologram.class, EntityDataSerializers.OPTIONAL_UUID);
    private static final EntityDataAccessor<Boolean> HERE = SynchedEntityData.defineId(SeatHologram.class, EntityDataSerializers.BOOLEAN);
    /** This close, the owner sits down themselves. */
    private static final double NEAR = 4;

    public SeatHologram(EntityType<? extends SeatHologram> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        b.define(SEAT, -1);
        b.define(NAME, "");
        b.define(OWNER, Optional.empty());
        b.define(HERE, false);
    }

    void show(int seat, @Nullable CouncilSeats.Holder h) {
        entityData.set(SEAT, seat);
        entityData.set(NAME, h == null ? "" : h.name());
        entityData.set(OWNER, h == null ? Optional.empty() : Optional.of(h.id()));
        var owner = h == null || level().getServer() == null ? null : level().getServer().getPlayerList().getPlayer(h.id());
        entityData.set(HERE, owner != null && owner.level() == level() && owner.distanceToSqr(this) < NEAR * NEAR);
        setCustomName(Component.literal(h == null ? "Free seat" : CouncilSeats.title(seat) + " " + h.name()).withStyle(s -> s.withColor(0x9FD8FF)));
        setCustomNameVisible(true);
    }

    public int seat() {
        return entityData.get(SEAT);
    }

    public String holder() {
        return entityData.get(NAME);
    }

    public @Nullable UUID owner() {
        return entityData.get(OWNER).orElse(null);
    }

    /** Whether the owner is in the hall in person. */
    public boolean here() {
        return entityData.get(HERE);
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (here() || hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (player instanceof ServerPlayer p) p.sendSystemMessage(CouncilSeats.about(p, seat()));
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    /** Out of the way when its owner wants to sit down. */
    @Override
    public boolean isPickable() {
        return !here();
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
