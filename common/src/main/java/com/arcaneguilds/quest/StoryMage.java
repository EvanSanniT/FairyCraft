package com.arcaneguilds.quest;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/**
 * Show-look enemy entity on the player model (like {@link QuestNpc}), with a shaded 64x64 texture in
 * {@code textures/entity/quest/<look>.png} and optional extra 3D layers (cape, hat, hood, weapon, armour, horns, wings).
 * Keeps full compatibility with {@link QuestFoeAi}, {@link Quests#scale}, tint, fx, kill credit and party rules.
 */
public class StoryMage extends Monster {
    private static final EntityDataAccessor<String> LOOK = SynchedEntityData.defineId(StoryMage.class,
            EntityDataSerializers.STRING);
    private static final EntityDataAccessor<String> EXTRA = SynchedEntityData.defineId(StoryMage.class,
            EntityDataSerializers.STRING);

    public StoryMage(EntityType<? extends StoryMage> type, Level level) {
        super(type, level);
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 24.0)
                .add(Attributes.MOVEMENT_SPEED, 0.30)
                .add(Attributes.ATTACK_DAMAGE, 4.0)
                .add(Attributes.FOLLOW_RANGE, 32.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.15);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(LOOK, "guild_mage");
        b.define(EXTRA, "");
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.15, false));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.9));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 16.0f));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    public String look() {
        return entityData.get(LOOK);
    }

    public String extra() {
        return entityData.get(EXTRA);
    }

    public void setLook(String look, String extra) {
        if (look != null && !look.isBlank()) entityData.set(LOOK, look);
        entityData.set(EXTRA, extra == null ? "" : extra);
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("look", look());
        tag.putString("extra", extra());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (!tag.getString("look").isBlank()) entityData.set(LOOK, tag.getString("look"));
        if (tag.contains("extra")) entityData.set(EXTRA, tag.getString("extra"));
    }
}
