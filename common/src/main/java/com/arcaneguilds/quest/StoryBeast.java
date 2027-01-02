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
 * A beast, demon or dragon of the story, with its own model chosen by {@link #look()}:
 * {@code snow_vulcan}, {@code white_fur_alpha}, {@code hakobe_ape_king}, {@code lullaby_demon},
 * {@code ice_demon}, {@code giant_temple_rat}, {@code eclipse_dragon}, {@code black_dragon}, {@code dorma_anim}. {@code jupiter_core} is a lacrima core of the {@link JupiterCannon}.
 */
public class StoryBeast extends Monster {
    private static final EntityDataAccessor<String> LOOK = SynchedEntityData.defineId(StoryBeast.class,
            EntityDataSerializers.STRING);

    public StoryBeast(EntityType<? extends StoryBeast> type, Level level) {
        super(type, level);
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 20.0)
                .add(Attributes.MOVEMENT_SPEED, 0.28)
                .add(Attributes.ATTACK_DAMAGE, 6.0)
                .add(Attributes.FOLLOW_RANGE, 36.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.5);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(LOOK, "snow_vulcan");
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.15, false));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.9));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 20.0f));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    public String look() {
        return entityData.get(LOOK);
    }

    public void setLook(String look) {
        if (look == null || look.isBlank()) return;
        entityData.set(LOOK, look);
        double baseHp = switch (look) {
            case "hakobe_ape_king", "lullaby_demon", "ice_demon", "eclipse_dragon", "black_dragon", "dorma_anim" -> 100.0;
            default -> 20.0;
        };
        var hp = getAttribute(Attributes.MAX_HEALTH);
        if (hp != null) {
            hp.setBaseValue(baseHp);
            setHealth(getMaxHealth());
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide && JupiterCannon.core(this) && !JupiterCannon.live(getUUID())) discard();
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("look", look());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (!tag.getString("look").isBlank()) entityData.set(LOOK, tag.getString("look"));
    }
}
