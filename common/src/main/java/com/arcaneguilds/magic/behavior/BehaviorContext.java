package com.arcaneguilds.magic.behavior;

import com.arcaneguilds.magic.MagicData;
import com.arcaneguilds.magic.kit.BehaviorDef;
import com.arcaneguilds.magic.kit.MoveDef;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.Collection;
import java.util.List;
import java.util.Map;

/**
 * Server execution context passed to {@link SpellBehavior#execute(BehaviorContext)}.
 */
public interface BehaviorContext {
    ServerPlayer caster();

    MagicData data();

    MoveDef move();

    default double range() { return move().range(); }

    BehaviorDef params();

    long now();

    Vec3 eye();

    Vec3 look();

    Vec3 flatDir();

    LivingEntity tellTarget();

    Vec3 tellFloor();

    long tellElapsedTicks();

    Vec3 clip(Vec3 a, Vec3 b);

    Vec3 lane(Vec3 a, Vec3 b);

    LivingEntity lock(double range);

    LivingEntity firstIn(Vec3 a, Vec3 b, double width);

    /** First valid ally entity in front of caster within {@code range}, never a hostile/practice dummy. */
    LivingEntity firstAllyIn(Vec3 a, Vec3 b, double width);

    Vec3 aimedSpot(double width);

    Vec3 aimedFloorBelow(Vec3 at);

    List<LivingEntity> areaTargets(Vec3 at, double radius, Collection<LivingEntity> skip);

    List<LivingEntity> targets(Vec3 a, Vec3 b, double width);

    List<LivingEntity> nearest(Collection<? extends LivingEntity> found);

    double netRadius();

    float effectiveDamage(double raw);

    boolean hit(LivingEntity target, double damage);

    List<LivingEntity> blast(Vec3 at, double radius, double damage, Collection<LivingEntity> skip);

    void applyLandedEffects(LivingEntity target, MoveDef sourceMove);

    void spawnShot(Vec3 origin, Vec3 dir, double speed, double width, double maxDist, LivingEntity target,
                   int homingDuration, boolean pierce, boolean domeOnEnd, double domeRadius,
                   double damage, Map<LivingEntity, Integer> sharedHits);

    default void queueShot(Vec3 origin, Vec3 dir, double width, double damage, long dueTick) {
        queueShot(origin, dir, width, damage, dueTick, null);
    }

    void queueShot(Vec3 origin, Vec3 dir, double width, double damage, long dueTick,
                   Map<LivingEntity, Integer> sharedHits);

    void addSweep(Vec3 a, Vec3 b, double width, double damage, int ticks);

    void addDelayed(Vec3 at, double radius, double damage, long dueTick);

    void addRain(Vec3 spot, double radius, double damagePerWave, int waves, int intervalTicks, long startTick);

    void addHold(LivingEntity target, int intervalTicks, int durationTicks, boolean pin, boolean resetImmunity,
                 boolean slowPlayer, int slowAmp, boolean linkShare);

    void addComboLanding(LivingEntity target, double damage, long dueTick, boolean resetImmunity);

    void pin(LivingEntity target, long untilTick, boolean heavyGravity);

    void dashCaster(Vec3 flatDir, double reach);

    default void grantDodgePass(int ticks) {}

    default String dodgeDirection() { return ""; }

    default void liftCaster(double vy) {}

    /**
     * Step 2.18: High Speed runs the path instead of blinking it. The caster travels {@code perTick} blocks a tick
     * until {@code reach}, a wall or (without {@code pierce}) the first enemy, hitting what the body passes. Each
     * hit adds a step of Speed (momentum) for {@code momentumTicks}, up to Speed III.
     */
    default void rushCaster(Vec3 flatDir, double reach, double perTick, double width, boolean pierce,
                            double stopOffset, double knockback, double launchY, int momentumTicks) {
        dashCaster(flatDir, reach);
    }

    boolean teleportEntitySafe(LivingEntity entity, Vec3 dest);

    void clearPins(LivingEntity entity);

    void addAura(int durationTicks);

    void heal(LivingEntity target, double amount);

    void buffAllies(double radius, String effects);

    void queueRoar();

    String activeFormId();

    boolean isFormSpent();

    void markFormSpent();

    void enterForm(long untilTick);

    boolean placeAimedShield(int size);

    /** A floating wall the Ice-Make: Shield size (small, medium or large, see IceGuard.size) that lasts until a tick. */
    boolean placeShieldWall(int size, int hits, long untilTick, boolean reflect);

    /** A wall the Ice-Make: Shield size standing on the floor (Iron Rock Wall, Solid Script: Guard). */
    boolean placeGroundWall(int size, int lifeTicks);

    boolean placePillarRing(int count, int size);

    void shatterNearbyGuards(Vec3 center, double radius);

    void restoreRecentHealth();

    void slowFor(LivingEntity target, double fraction, int ticks);

    void grantSecondOrigin(int ticks, double radius);

    void fx(String phase, Vec3 a, Vec3 b, int ticks, double size);

    void hint(String message);
}
