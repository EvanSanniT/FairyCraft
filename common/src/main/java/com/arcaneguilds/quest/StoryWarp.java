package com.arcaneguilds.quest;

import net.minecraft.nbt.CompoundTag;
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

/**
 * Part 1: invisible-by-default portal entity standing at a story quest place that has an arena file.
 * Only players whose live step is that fight (or who finished a boss/miniboss there, for rematches) see it on their
 * client via {@code ClientPayloads.storyWarpMode(placeId)}. Never places or modifies blocks.
 */
public class StoryWarp extends Entity {
    private static final EntityDataAccessor<String> PLACE = SynchedEntityData.defineId(StoryWarp.class,
            EntityDataSerializers.STRING);

    public StoryWarp(EntityType<? extends StoryWarp> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        setNoGravity(true);
        setInvulnerable(true);
        setSilent(true);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(PLACE, "");
    }

    public String placeId() {
        return entityData.get(PLACE);
    }

    public void setPlaceId(String placeId) {
        entityData.set(PLACE, placeId == null ? "" : placeId);
    }

    private long openUntil;

    /** Makes this a warp that closes by itself unless it is asked for again within half a minute. */
    void keepOpen() {
        openUntil = level().getGameTime() + 600;
    }

    @Override
    public boolean isPickable() {
        return true;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return false;
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (player instanceof ServerPlayer sp) {
            return StoryBattles.onWarpClick(sp, placeId())
                    ? InteractionResult.CONSUME
                    : InteractionResult.PASS;
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public void tick() {
        super.tick();
        if (openUntil > 0) {
            if (level().getGameTime() > openUntil) discard();
        } else if (!level().isClientSide && tickCount % 100 == 0) {
            var place = QuestPlaces.of(getServer()).get(placeId());
            if (place == null || !StoryArenas.active().has(placeId()) || level().dimension() != place.dimension()
                    || !place.pos().closerToCenterThan(position(), 6)) {
                discard();
            }
        }
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        setPlaceId(tag.getString("place"));
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putString("place", placeId());
    }
}
