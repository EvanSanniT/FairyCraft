package com.arcaneguilds.world.edolas.boss;

import com.arcaneguilds.world.edolas.arms.ArmRules.Form;
import com.arcaneguilds.world.edolas.arms.Arms;
import com.arcaneguilds.world.edolas.boss.BossRules.Boss;
import com.arcaneguilds.world.edolas.mobs.Legion;
import com.arcaneguilds.world.edolas.mobs.MobsRegistry;
import com.arcaneguilds.world.edolas.wanted.Wanted;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * E4.1: the Fairy Hunter, a roaming boss on a Legion ({@link HunterRules} has the numbers).
 * <ul>
 *   <li>It rides a Legion it brings with it (tagged {@link HunterRules#MOUNT_TAG}, so it can't be tamed away). The
 *   hunter steers it: it patrols around its home in the sky band, circles its quarry, and swoops in to thrust.
 *   Kill the Legion and the hunter falls (unhurt) and fights on foot.</li>
 *   <li>It hunts the Wanted and whoever strikes it; it never picks a fight with an innocent player.</li>
 *   <li>Its spear's form follows its health: fire and ice breath in turn, then anti-magic (while it lasts, X-Balls
 *   don't work within {@link HunterRules#ANTI_MAGIC_RADIUS}: see {@link #suppresses}), then the ultimate form's
 *   blade walls.</li>
 * </ul>
 */
public class FairyHunterBoss extends EdolasBoss {
    /** Live anti-magic fields: hunter id to where it is. Server thread only; cleared on stop. */
    private static final Map<UUID, Vec3> FIELDS = new ConcurrentHashMap<>();

    private @Nullable UUID mount;
    private boolean unhorsed;
    private int uses, chase, thrustCooldown, patrolFor;
    private @Nullable Vec3 patrolTo;

    public FairyHunterBoss(EntityType<? extends EdolasBoss> type, Level level) {
        super(type, level);
    }

    // ---- anti-magic ----

    /** Whether a live Fairy Hunter in its anti-magic form stands near enough to smother {@code p}'s X-Ball. */
    public static boolean suppresses(ServerPlayer p) {
        if (FIELDS.isEmpty()) return false;
        for (Vec3 at : FIELDS.values())
            if (HunterRules.suppresses(1, p.distanceToSqr(at))) return true;
        return false;
    }

    public static void reset() {
        FIELDS.clear();
    }

    // ---- the mount ----

    public @Nullable Legion mount() {
        return getVehicle() instanceof Legion l ? l : null;
    }

    public boolean unhorsed() {
        return unhorsed;
    }

    /** Brings out its Legion and climbs on (once: a lost Legion isn't replaced). Public for tests and the bench. */
    public @Nullable Legion mountUp(ServerLevel level) {
        if (unhorsed) return null;
        if (mount() != null) return mount();
        var l = MobsRegistry.LEGION.get().create(level);
        if (l == null) return null;
        l.moveTo(getX(), getY(), getZ(), getYRot(), 0);
        l.finalizeSpawn(level, level.getCurrentDifficultyAt(blockPosition()), MobSpawnType.EVENT, null);
        var max = l.getAttribute(Attributes.MAX_HEALTH);
        if (max != null) max.setBaseValue(HunterRules.MOUNT_HEALTH);
        l.setHealth(l.getMaxHealth());
        l.harness();  // the hunter steers it
        level.addFreshEntity(l);
        startRiding(l, true);
        mount = l.getUUID();
        return l;
    }

    // ---- the fight ----

    @Override
    protected void customServerAiStep() {
        if (level() instanceof ServerLevel level && !isRemoved()) {
            if (mount() == null) {
                if (mount != null && !unhorsed) {
                    // Its Legion is gone: it falls and fights on foot.
                    unhorsed = true;
                    mount = null;
                    for (ServerPlayer p : level.players())
                        if (p.distanceToSqr(this) < 64 * 64)
                            p.displayClientMessage(Component.literal("The Crimson Huntress's Legion falls! She fights on foot.")
                                    .withStyle(ChatFormatting.GOLD), true);
                } else if (mount == null && !unhorsed && tickCount > 1) {
                    mountUp(level);
                }
            }
            if (tickCount % 20 == 0) answerTheWanted(level);
        }
        super.customServerAiStep();
        if (isRemoved() || !(level() instanceof ServerLevel level)) return;
        if (HunterRules.suppresses(phase(), 0) && isAlive()) FIELDS.put(getUUID(), position());
        else FIELDS.remove(getUUID());
        Legion l = mount();
        if (l != null) {
            fly(level, l);
            thrust();
        }
    }

    /** With nobody to fight, it turns on the most Wanted player within its patrol (stars of {@link HunterRules#ANSWERS_STARS}+). */
    private void answerTheWanted(ServerLevel level) {
        if (getTarget() != null && getTarget().isAlive()) return;
        ServerPlayer best = null;
        double bestD = (double) HunterRules.PATROL_RADIUS * HunterRules.PATROL_RADIUS * 4;
        for (ServerPlayer p : level.players()) {
            if (p.isCreative() || p.isSpectator() || Wanted.stars(p) < HunterRules.ANSWERS_STARS) continue;
            double d = p.distanceToSqr(this);
            if (d < bestD) {
                bestD = d;
                best = p;
            }
        }
        if (best != null) setTarget(best);
    }

    private void fly(ServerLevel level, Legion l) {
        LivingEntity t = getTarget();
        Vec3 goal;
        double speed;
        if (t != null && t.isAlive()) {
            chase++;
            if (HunterRules.swooping(chase)) {
                goal = t.position().add(0, 0.6, 0);
                speed = HunterRules.SWOOP_SPEED;
            } else {
                double a = chase * HunterRules.CIRCLE_TURN;
                goal = t.position().add(Math.cos(a) * HunterRules.CIRCLE_RADIUS, HunterRules.CIRCLE_HEIGHT,
                        Math.sin(a) * HunterRules.CIRCLE_RADIUS);
                speed = HunterRules.CRUISE;
            }
        } else {
            chase = 0;
            BlockPos home = home(level);
            if (patrolTo == null || --patrolFor <= 0 || l.position().distanceToSqr(patrolTo) < 16) {
                double a = random.nextDouble() * Math.PI * 2, r = random.nextDouble() * HunterRules.PATROL_RADIUS * 0.6;
                Vec3 base = home != null ? Vec3.atCenterOf(home) : position();
                patrolTo = base.add(Math.cos(a) * r, random.nextInt(17) - 8, Math.sin(a) * r);
                patrolFor = 20 * 30;
            }
            goal = patrolTo;
            speed = HunterRules.CRUISE * 0.7;
        }
        Vec3 to = goal.subtract(l.position());
        double dist = to.length();
        Vec3 want = dist > 0.5 ? to.scale(Math.min(speed, dist * 0.25) / dist) : Vec3.ZERO;
        Vec3 v = l.getDeltaMovement().lerp(want, 0.2);
        l.setDeltaMovement(v);
        if (v.horizontalDistanceSqr() > 1e-3) {
            float yaw = (float) Math.toDegrees(Math.atan2(-v.x, v.z));
            l.setYRot(yaw);
            l.yBodyRot = l.yHeadRot = yaw;
        }
        fallDistance = 0;
    }

    /** From the saddle the melee goal can't path, so it thrusts by itself whenever its quarry is in reach. */
    private void thrust() {
        if (thrustCooldown > 0) {
            thrustCooldown--;
            return;
        }
        LivingEntity t = getTarget();
        if (t == null || !t.isAlive() || !isWithinMeleeAttackRange(t) || !hasLineOfSight(t)) return;
        swing(InteractionHand.MAIN_HAND);
        doHurtTarget(t);
        thrustCooldown = HunterRules.THRUST_COOLDOWN;
    }

    @Override
    public boolean isWithinMeleeAttackRange(LivingEntity target) {
        double r = HunterRules.REACH + target.getBbWidth() / 2;
        return distanceToSqr(target) <= r * r;
    }

    private @Nullable BlockPos home(ServerLevel level) {
        return Bosses.anchor(level.getServer(), Boss.FAIRY_HUNTER);
    }

    @Override
    protected double watchRange() {
        return HunterRules.WATCH;
    }

    /** It ranges far from home, and never chases back to it mid-fight; lost far away with no quarry, it flies home. */
    @Override
    protected void leash() {
        if (tickCount % 20 != 0 || getTarget() != null || !(level() instanceof ServerLevel level)) return;
        BlockPos home = home(level);
        if (home == null) return;
        if (distanceToSqr(Vec3.atCenterOf(home)) > (double) HunterRules.PATROL_RADIUS * HunterRules.PATROL_RADIUS) {
            patrolTo = Vec3.atCenterOf(home);
            patrolFor = 20 * 60;
        }
    }

    /** Runs the spear's current form once (public for tests and staff). */
    @Override
    public void mechanic(ServerLevel level) {
        swing(InteractionHand.MAIN_HAND);
        Form form = HunterRules.form(phase(), uses++);
        Vec3 eye = getEyePosition();
        Vec3 look = getTarget() != null ? getTarget().getEyePosition().subtract(eye).normalize() : getLookAngle();
        switch (form) {
            case FIRE, ICE -> {
                int hit = 0;
                for (ServerPlayer p : victims(level, HunterRules.BREATH_RANGE)) {
                    Vec3 d = p.getEyePosition().subtract(eye);
                    if (!HunterRules.inCone(d.x, d.y, d.z, look.x, look.y, look.z, HunterRules.BREATH_RANGE, HunterRules.BREATH_HALF_ANGLE))
                        continue;
                    if (form == Form.FIRE) {
                        if (p.hurt(damageSources().mobAttack(this), HunterRules.FIRE_DAMAGE)) hit++;
                        p.igniteForSeconds(HunterRules.FIRE_SECONDS);
                    } else {
                        if (p.hurt(damageSources().mobAttack(this), HunterRules.ICE_DAMAGE)) hit++;
                        p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, HunterRules.ICE_SLOW_TICKS, 1), this);
                        p.setTicksFrozen(Math.max(p.getTicksFrozen(), p.getTicksRequiredToFreeze() + HunterRules.ICE_SLOW_TICKS));
                    }
                }
                level.playSound(null, getX(), getY(), getZ(), form == Form.FIRE ? SoundEvents.BLAZE_SHOOT : SoundEvents.GLASS_BREAK,
                        SoundSource.HOSTILE, 2f, form == Form.FIRE ? 0.7f : 0.6f);
                Arms.fxAt(level, this, form == Form.FIRE ? "flame_sweep" : "spear_ice", eye, look, hit);
            }
            case ANTI_MAGIC -> {
                int hit = 0;
                for (ServerPlayer p : victims(level, 10)) {
                    Vec3 d = p.getEyePosition().subtract(eye);
                    if (HunterRules.inCone(d.x, d.y, d.z, look.x, look.y, look.z, 10, 12)
                            && p.hurt(damageSources().mobAttack(this), HunterRules.ANTI_MAGIC_DAMAGE)) hit++;
                }
                level.playSound(null, getX(), getY(), getZ(), SoundEvents.BEACON_DEACTIVATE, SoundSource.HOSTILE, 2f, 0.5f);
                Arms.fxAt(level, this, "spear_anti_magic", eye, look, hit);
                Arms.fxAt(level, this, "countermand", position().add(0, 1, 0), look, (int) HunterRules.ANTI_MAGIC_RADIUS);
            }
            case ULTIMATE -> {
                float base = (float) Math.toDegrees(Math.atan2(-look.x, look.z));
                for (int i = 0; i < HunterRules.ULTIMATE_WALLS; i++)
                    BossMark.slice(level, this, (float) (base + (i - (HunterRules.ULTIMATE_WALLS - 1) / 2.0) * BossRules.SLICE_SPREAD));
                int hit = 0;
                for (ServerPlayer p : victims(level, 12)) {
                    Vec3 d = p.getEyePosition().subtract(eye);
                    if (HunterRules.inCone(d.x, d.y, d.z, look.x, look.y, look.z, 12, 10)
                            && p.hurt(damageSources().mobAttack(this), HunterRules.ULTIMATE_DAMAGE)) hit++;
                }
                level.playSound(null, getX(), getY(), getZ(), SoundEvents.TRIDENT_THUNDER.value(), SoundSource.HOSTILE, 2f, 0.8f);
                Arms.fxAt(level, this, "spear_ultimate", eye, look, hit);
            }
        }
    }

    private List<ServerPlayer> victims(ServerLevel level, double range) {
        var out = new ArrayList<ServerPlayer>();
        for (ServerPlayer p : level.players())
            if (!p.isCreative() && !p.isSpectator() && p.isAlive() && p.distanceToSqr(this) <= range * range) out.add(p);
        return out;
    }

    @Override
    protected void enterPhase(ServerLevel level, int now) {
        super.enterPhase(level, now);
        Arms.fxAt(level, this, now == 1 ? "spear_anti_magic" : "spear_ultimate", position().add(0, 1.4, 0), getLookAngle(), now * 3);
    }

    // ---- staying in one piece ----

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        // Its own blade walls and its Legion's wings don't hurt it.
        if (source.getEntity() == this || source.getEntity() instanceof Legion l && l.getTags().contains(HunterRules.MOUNT_TAG)) return false;
        return super.hurt(source, amount);
    }

    @Override
    public void die(DamageSource source) {
        FIELDS.remove(getUUID());
        Legion l = mount();
        super.die(source);
        if (l != null && !level().isClientSide) l.discard();  // the Legion flies off with its rider gone
    }

    @Override
    public void remove(RemovalReason reason) {
        FIELDS.remove(getUUID());
        if (reason.shouldDestroy() && mount() instanceof Legion l) l.discard();
        super.remove(reason);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("unhorsed", unhorsed);
        if (mount != null) tag.putUUID("mount", mount);
        tag.putInt("uses", uses);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        unhorsed = tag.getBoolean("unhorsed");
        mount = tag.hasUUID("mount") ? tag.getUUID("mount") : null;
        uses = tag.getInt("uses");
    }
}
