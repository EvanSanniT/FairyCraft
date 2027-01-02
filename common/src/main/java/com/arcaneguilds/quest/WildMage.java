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
import net.minecraft.util.Mth;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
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
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

import java.util.EnumSet;

/**
 * A mage of no lawful guild. Gathers light in one hand (dark, or of fire, ice or lightning), then looses it in a straight line at where its target was a
 * moment before, so stepping aside dodges it. The bolt stops at the first wall and never harms the land.
 */
public class WildMage extends Monster implements com.arcaneguilds.magic.Casting.LastMoment {
    /** Ticks until the spell it gathers flies. */
    private int loosesIn = Integer.MAX_VALUE;

    @Override public boolean hitsWithin(net.minecraft.server.level.ServerPlayer p, int ticks) {
        return getTarget() == p && loosesIn <= ticks;
    }

    /** What it casts: darkness; fire that burns; ice that slows; or lightning, quicker and weaker. */
    public enum Element {
        SHADOW(.84f, .24f, .75f, .2f, .1f, .32f, 24, 1), FLAME(1, .55f, .15f, .75f, .12f, .05f, 26, .9f), FROST(.75f, .93f, 1, .3f, .55f, .95f, 24, .85f), STORM(1, .95f, .45f, .55f, .6f, .85f, 17, .75f);

        final DustParticleOptions glow, dark;
        final int windUp;
        final float power;

        Element(float r, float g, float b, float r2, float g2, float b2, int windUp, float power) {
            glow = new DustParticleOptions(new Vector3f(r, g, b), 1.1f);
            dark = new DustParticleOptions(new Vector3f(r2, g2, b2), 1.5f);
            this.windUp = windUp;
            this.power = power;
        }
    }

    private static final EntityDataAccessor<Integer> ELEMENT = SynchedEntityData.defineId(WildMage.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> CASTING = SynchedEntityData.defineId(WildMage.class, EntityDataSerializers.BOOLEAN);
    private static final int AIMED = 7, REST = 34;
    private static final double RANGE = 20;

    public WildMage(EntityType<? extends WildMage> type, Level level) {
        super(type, level);
        xpReward = 12;
    }

    static final double HEALTH = 26;

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, HEALTH).add(Attributes.ATTACK_DAMAGE, 6).add(Attributes.MOVEMENT_SPEED, .27).add(Attributes.FOLLOW_RANGE, 30);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        super.defineSynchedData(data);
        data.define(CASTING, false);
        data.define(ELEMENT, 0);
    }

    public Element element() {
        return Element.values()[Mth.clamp(entityData.get(ELEMENT), 0, 3)];
    }

    public void element(Element e) {
        entityData.set(ELEMENT, e.ordinal());
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType why, @Nullable SpawnGroupData group) {
        var r = level.getRandom();
        var biome = level.getBiome(blockPosition()).value();
        int n = r.nextInt(10);                                              // half of them as suits the place, the rest anything
        element(n < 3 ? Element.SHADOW : n < 5 ? biome.coldEnoughToSnow(blockPosition()) ? Element.FROST : !biome.hasPrecipitation() ? Element.FLAME : Element.STORM : Element.values()[r.nextInt(4)]);
        WildSize.set(this, WildSize.person(r));
        WildMobs.arrived(this, why);
        return super.finalizeSpawn(level, difficulty, why, group);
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
            loosesIn = Integer.MAX_VALUE;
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
            loosesIn = element().windUp - clock;
            if (clock == element().windUp - AIMED) aim = target.getEyePosition().subtract(0, .4, 0);
            if (level() instanceof ServerLevel s) gather(s);
            if (clock < element().windUp) return;
            loose(aim);
            loosesIn = Integer.MAX_VALUE;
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
        level.sendParticles(element().glow, h.x, h.y, h.z, 3, .14, .14, .14, 0);
        level.sendParticles(element().dark, h.x, h.y, h.z, 1, .25, .25, .25, 0);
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
            level.sendParticles(d % .6 < .3 ? element().glow : element().dark, p.x, p.y, p.z, 1, .05, .05, .05, 0);
        }
        level.sendParticles(switch (element()) {
            case SHADOW -> ParticleTypes.WITCH;
            case FLAME -> ParticleTypes.FLAME;
            case FROST -> ParticleTypes.SNOWFLAKE;
            case STORM -> ParticleTypes.ELECTRIC_SPARK;
        }, to.x, to.y, to.z, 12, .2, .2, .2, .1);
        playSound(SoundEvents.ILLUSIONER_CAST_SPELL, 1, 1.4f);
        if (hit != null && hit.hurt(damageSources().indirectMagic(this, this), (float) getAttributeValue(Attributes.ATTACK_DAMAGE) * element().power)) {
            if (element() == Element.FLAME) hit.igniteForSeconds(3);
            if (element() == Element.FROST) hit.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 1), this);
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        WildBandit.camp(this, tag);
        tag.putInt("element", entityData.get(ELEMENT));
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        WildBandit.home(this, tag);
        entityData.set(ELEMENT, tag.getInt("element"));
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
