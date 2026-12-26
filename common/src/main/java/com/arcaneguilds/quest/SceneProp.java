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
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import org.jetbrains.annotations.Nullable;

/** A thing in a quest scene ({@link QuestScenes}): a clue, stolen papers, a crate, a banned relic. It floats, glows and answers a right-click. Never saved. */
public class SceneProp extends Entity {
    private static final EntityDataAccessor<ItemStack> ITEM = SynchedEntityData.defineId(SceneProp.class, EntityDataSerializers.ITEM_STACK);
    private static final EntityDataAccessor<Float> SIZE = SynchedEntityData.defineId(SceneProp.class, EntityDataSerializers.FLOAT);

    @Nullable QuestScenes.Scene scene;
    /** Which of the scene's things this is. */
    int part;

    public SceneProp(EntityType<? extends SceneProp> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
        setInvulnerable(true);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(ITEM, ItemStack.EMPTY);
        builder.define(SIZE, 1f);
    }

    public ItemStack item() {
        return entityData.get(ITEM);
    }

    public float size() {
        return entityData.get(SIZE);
    }

    void show(ItemStack item, float size) {
        entityData.set(ITEM, item);
        entityData.set(SIZE, size);
    }

    @Override
    public boolean isPickable() {
        return true;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!level().isClientSide && scene != null && source.getDirectEntity() instanceof ServerPlayer p) scene.touch(p, this);
        return false;
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (player instanceof ServerPlayer p && scene != null) scene.touch(p, this);
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide && (scene == null || scene.over)) discard();
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}
}
