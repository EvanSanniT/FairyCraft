package com.arcaneguilds.quest;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LeapAtTargetGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ServerLevelAccessor;
import org.jetbrains.annotations.Nullable;

/** A Vulcan, one of the great apes of the forests and of Mt. Hakobe: leaps at whoever comes near and swats them away. Its coat suits where it lives. */
public class WildVulcan extends Monster {
    public static final String[] COATS = {"forest", "snow", "ash"};
    private static final EntityDataAccessor<Integer> COAT = SynchedEntityData.defineId(WildVulcan.class, EntityDataSerializers.INT);

    public WildVulcan(EntityType<? extends WildVulcan> type, Level level) {
        super(type, level);
        xpReward = 16;
    }

    static final double HEALTH = 60;

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, HEALTH).add(Attributes.ATTACK_DAMAGE, 8).add(Attributes.ATTACK_KNOCKBACK, 1.6).add(Attributes.ARMOR, 4)
                .add(Attributes.MOVEMENT_SPEED, .3).add(Attributes.KNOCKBACK_RESISTANCE, .7).add(Attributes.FOLLOW_RANGE, 24).add(Attributes.SAFE_FALL_DISTANCE, 12).add(Attributes.STEP_HEIGHT, 1);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        super.defineSynchedData(data);
        data.define(COAT, 0);
    }

    public String coat() {
        return COATS[Mth.clamp(entityData.get(COAT), 0, COATS.length - 1)];
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType why, @Nullable SpawnGroupData group) {
        var biome = level.getBiome(blockPosition());
        entityData.set(COAT, biome.value().coldEnoughToSnow(blockPosition()) ? 1 : biome.is(com.arcaneguilds.core.ArcaneGuilds.id("ashen_wastes")) ? 2 : 0);
        WildSize.set(this, WildSize.fit(this, level, WildSize.beast(level.getRandom())));
        WildMobs.arrived(this, why);
        return super.finalizeSpawn(level, difficulty, why, group);
    }

    @Override
    protected int getBaseExperienceReward() {
        return WildDanger.xp(this, super.getBaseExperienceReward() * WildSize.worth(this));
    }

    @Override
    protected void dropFromLootTable(DamageSource source, boolean byPlayer) {
        for (int i = WildSize.worth(this); i > 0; i--) super.dropFromLootTable(source, byPlayer);
    }

    /** At home in daylight: other monsters can't appear where it is bright. */
    @Override
    public float getWalkTargetValue(BlockPos at, LevelReader level) {
        return 0;
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new LeapAtTargetGoal(this, .5f));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.15, false));
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, .8));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 12));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("coat", entityData.get(COAT));
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        entityData.set(COAT, tag.getInt("coat"));
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.HOGLIN_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.HOGLIN_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.HOGLIN_DEATH;
    }

    @Override
    public float getVoicePitch() {
        return super.getVoicePitch() * .8f;
    }
}
