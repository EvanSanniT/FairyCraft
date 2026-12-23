package com.arcaneguilds.quest;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RangedBowAttackGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.RangedAttackMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ServerLevelAccessor;
import org.jetbrains.annotations.Nullable;

/** A bandit of the wilds: a raider with a sword, an archer, or a brute with an axe who hits hard and is slow to fall. They call on each other for help. */
public class WildBandit extends Monster implements RangedAttackMob {
    public enum Role {
        RAIDER(24, 4, .3), ARCHER(20, 3, .29), BRUTE(48, 7, .25);

        final double health, damage, speed;

        Role(double health, double damage, double speed) {
            this.health = health;
            this.damage = damage;
            this.speed = speed;
        }
    }

    private static final EntityDataAccessor<Integer> ROLE = SynchedEntityData.defineId(WildBandit.class, EntityDataSerializers.INT);
    private @Nullable Goal attack;

    public WildBandit(EntityType<? extends WildBandit> type, Level level) {
        super(type, level);
        xpReward = 8;
        arm();
    }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 24).add(Attributes.ATTACK_DAMAGE, 4).add(Attributes.ARMOR, 2)
                .add(Attributes.MOVEMENT_SPEED, .3).add(Attributes.FOLLOW_RANGE, 28);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        super.defineSynchedData(data);
        data.define(ROLE, 0);
    }

    public Role role() {
        return Role.values()[Mth.clamp(entityData.get(ROLE), 0, 2)];
    }

    /** Makes it this kind of bandit, with the weapon and the strength for it. */
    public void become(Role role) {
        entityData.set(ROLE, role.ordinal());
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(role.health);
        getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(role.damage);
        getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(role.speed);
        getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(role == Role.BRUTE ? .6 : 0);
        setHealth(getMaxHealth());
        setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(role == Role.ARCHER ? Items.BOW : role == Role.BRUTE ? Items.IRON_AXE : Items.IRON_SWORD));
        setDropChance(EquipmentSlot.MAINHAND, .04f);
        arm();
    }

    private void arm() {
        if (level() == null || level().isClientSide) return;
        if (attack != null) goalSelector.removeGoal(attack);
        attack = role() == Role.ARCHER ? new RangedBowAttackGoal<>(this, 1, 30, 15) : new MeleeAttackGoal(this, 1.1, false);
        goalSelector.addGoal(2, attack);
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType why, @Nullable SpawnGroupData group) {
        RandomSource r = level.getRandom();
        int n = r.nextInt(10);
        become(n < 5 ? Role.RAIDER : n < 8 ? Role.ARCHER : Role.BRUTE);
        WildSize.set(this, WildSize.person(r));
        WildMobs.arrived(this, why);
        return super.finalizeSpawn(level, difficulty, why, group);
    }

    /** At home in daylight: other monsters can't appear where it is bright. */
    @Override
    public float getWalkTargetValue(BlockPos at, LevelReader level) {
        return 0;
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(4, new MoveTowardsRestrictionGoal(this, 1));
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, .8));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 12));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this, WildBandit.class, WildMage.class).setAlertOthers());
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    public void performRangedAttack(LivingEntity target, float power) {
        var bow = getMainHandItem();
        AbstractArrow arrow = ProjectileUtil.getMobArrow(this, new ItemStack(Items.ARROW), power, bow);
        double dx = target.getX() - getX(), dy = target.getY(1 / 3.0) - arrow.getY(), dz = target.getZ() - getZ();
        arrow.shoot(dx, dy + Math.sqrt(dx * dx + dz * dz) * .2, dz, 1.6f, 14 - level().getDifficulty().getId() * 4);
        playSound(SoundEvents.ARROW_SHOOT, 1, 1 / (getRandom().nextFloat() * .4f + .8f));
        level().addFreshEntity(arrow);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("role", role().ordinal());
        camp(this, tag);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        entityData.set(ROLE, tag.getInt("role"));
        arm();
        home(this, tag);
    }

    /** Someone who belongs to a camp remembers it. */
    static void camp(Monster m, CompoundTag tag) {
        if (m.hasRestriction()) {
            tag.putLong("camp", m.getRestrictCenter().asLong());
            tag.putFloat("camp_reach", m.getRestrictRadius());
        }
    }

    static void home(Monster m, CompoundTag tag) {
        if (tag.contains("camp")) m.restrictTo(BlockPos.of(tag.getLong("camp")), (int) tag.getFloat("camp_reach"));
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.PILLAGER_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.PLAYER_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.PLAYER_DEATH;
    }

    @Override
    public float getVoicePitch() {
        return super.getVoicePitch() * (role() == Role.BRUTE ? .75f : 1);
    }
}
