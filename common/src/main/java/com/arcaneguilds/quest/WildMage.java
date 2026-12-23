package com.arcaneguilds.quest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.EnumSet;

/**
 * A mage of no lawful guild. Gathers dark light in one hand, then looses it in a straight line at where its target was a
 * moment before, so stepping aside dodges it. The bolt stops at the first wall and never harms the land.
 */
public class WildMage extends Monster {
    private static final EntityDataAccessor<Boolean> CASTING = SynchedEntityData.defineId(WildMage.class, EntityDataSerializers.BOOLEAN);
    private static final DustParticleOptions GLOW = new DustParticleOptions(new Vector3f(.84f, .24f, .75f), 1.1f), DARK = new DustParticleOptions(new Vector3f(.2f, .1f, .32f), 1.5f);
    private static final int WIND_UP = 24, AIMED = 7, REST = 34;
    private static final double RANGE = 20;

    public WildMage(EntityType<? extends WildMage> type, Level level) {
        super(type, level);
        xpReward = 12;
    }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 26).add(Attributes.ATTACK_DAMAGE, 6).add(Attributes.MOVEMENT_SPEED, .27).add(Attributes.FOLLOW_RANGE, 30);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        super.defineSynchedData(data);
        data.define(CASTING, false);
    }

    public boolean casting() {
        return entityData.get(CASTING);
    }

    /** At home in daylight: other monsters can't appear where it is bright. */
    @Override
    public float getWalkTargetValue(BlockPos at, LevelReader level) {
        return 0;
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new Cast());
        goalSelector.addGoal(4, new MoveTowardsRestrictionGoal(this, 1));
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, .8));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 12));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this, WildBandit.class, WildMage.class).setAlertOthers());
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    private final class Cast extends Goal {
        private int clock;
        private Vec3 aim = Vec3.ZERO;

        Cast() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return getTarget() != null && getTarget().isAlive();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            clock = -10;
        }

        @Override
        public void stop() {
            entityData.set(CASTING, false);
            getNavigation().stop();
        }

        @Override
        public void tick() {
            var target = getTarget();
            if (target == null) return;
            getLookControl().setLookAt(target, 30, 30);
            double far = distanceTo(target);
            boolean clear = far < RANGE && hasLineOfSight(target);
            if (clock < 0) {                                                // catching breath: closes in, or backs away when crowded
                clock++;
                if (!clear) getNavigation().moveTo(target, 1);
                else if (far < 6) {
                    var away = position().add(position().subtract(target.position()).multiply(1, 0, 1).normalize().scale(5));
                    getNavigation().moveTo(away.x, getY(), away.z, 1.1);
                } else getNavigation().stop();
                return;
            }
            if (clock == 0) {
                if (!clear) {
                    getNavigation().moveTo(target, 1);
                    return;
                }
                getNavigation().stop();
                entityData.set(CASTING, true);
                playSound(SoundEvents.EVOKER_PREPARE_ATTACK, .7f, 1.5f);
            }
            clock++;
            if (clock == WIND_UP - AIMED) aim = target.getEyePosition().subtract(0, .4, 0);
            if (level() instanceof ServerLevel s) gather(s);
            if (clock < WIND_UP) return;
            loose(aim);
            entityData.set(CASTING, false);
            clock = -REST;
        }
    }

    private Vec3 hand() {
        double a = Math.toRadians(yBodyRot);
        return position().add(-Math.sin(a) * .8 - Math.cos(a) * .35, 1.5, Math.cos(a) * .8 - Math.sin(a) * .35);
    }

    private void gather(ServerLevel level) {
        var h = hand();
        level.sendParticles(GLOW, h.x, h.y, h.z, 3, .14, .14, .14, 0);
        level.sendParticles(DARK, h.x, h.y, h.z, 1, .25, .25, .25, 0);
    }

    private void loose(Vec3 aim) {
        if (!(level() instanceof ServerLevel level)) return;
        var from = hand();
        var to = from.add(aim.subtract(from).normalize().scale(RANGE + 4));
        to = level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getLocation();
        LivingEntity hit = null;
        double near = Double.MAX_VALUE;
        for (var e : level.getEntitiesOfClass(LivingEntity.class, new AABB(from, to).inflate(1), e -> e.isAlive() && (e instanceof Player p ? !p.isCreative() && !p.isSpectator() : e == getTarget()))) {
            var at = e.getBoundingBox().inflate(.25).clip(from, to);
            if (at.isPresent() && at.get().distanceToSqr(from) < near) {
                near = at.get().distanceToSqr(from);
                hit = e;
            }
        }
        if (hit != null) to = from.add(to.subtract(from).normalize().scale(Math.sqrt(near)));
        double far = to.distanceTo(from);
        for (double d = 0; d < far; d += .3) {
            var p = from.lerp(to, d / far);
            level.sendParticles(d % .6 < .3 ? GLOW : DARK, p.x, p.y, p.z, 1, .05, .05, .05, 0);
        }
        level.sendParticles(ParticleTypes.WITCH, to.x, to.y, to.z, 12, .2, .2, .2, .1);
        playSound(SoundEvents.ILLUSIONER_CAST_SPELL, 1, 1.4f);
        if (hit != null) hit.hurt(damageSources().indirectMagic(this, this), (float) getAttributeValue(Attributes.ATTACK_DAMAGE));
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        WildBandit.camp(this, tag);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        WildBandit.home(this, tag);
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.EVOKER_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.EVOKER_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.EVOKER_DEATH;
    }
}
