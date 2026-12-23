package com.arcaneguilds.magic;

import com.arcaneguilds.magic.behavior.BehaviorContext;
import com.arcaneguilds.magic.kit.MoveDef;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Pool spells that leave something behind after the cast: an ice decoy, a joker in the air, a dagger stuck in a foe,
 * stars circling a foe, or lines between foes. Some answer a second press of the cast key, which costs nothing.
 */
final class SpellLingers {
    private SpellLingers() {}

    static final int DECOY_TICKS = 60, LURE_TICKS = 20, JOKER_TICKS = 6, SPLIT_TICKS = 20, DAGGER_TICKS = 100;
    static final int ORBIT_TICKS = 70, CHART_TICKS = 60;
    static final double DECOY_BURST = 2.5, DECOY_DAMAGE = 4;
    static final double ORBIT_RADIUS = 2.4;
    /** Radians a tick. The client draws the stars from the same clock, so what you see is what hits. */
    static final double ORBIT_SPEED = .16;

    private static final Map<UUID, List<Linger>> ACTIVE = new HashMap<>();

    private abstract static class Linger {
        final BehaviorContext ctx;
        final ServerPlayer p;
        final net.minecraft.server.level.ServerLevel level;
        long until;

        Linger(BehaviorContext ctx, int ticks) {
            this.ctx = ctx;
            this.p = ctx.caster();
            this.level = p.serverLevel();
            this.until = ctx.now() + ticks;
        }

        /** One tick; false once it is over. */
        abstract boolean tick(long time);

        /** The cast key pressed again; true if this spell used the press. */
        boolean again() {
            return false;
        }

        void end() {
            ctx.fx("linger_end", p.position(), p.position(), 1, 1);
        }
    }

    private static void add(Linger linger) {
        var list = ACTIVE.computeIfAbsent(linger.p.getUUID(), k -> new ArrayList<>());
        // One of each spell at a time: a new cast replaces the old one.
        for (var old : List.copyOf(list))
            if (old.ctx.move().id().equals(linger.ctx.move().id())) {
                list.remove(old);
                old.end();
            }
        list.add(linger);
    }

    static void tick(ServerPlayer p, long time) {
        var list = ACTIVE.get(p.getUUID());
        if (list == null) return;
        // A hit can kill, and a death can clear these lists, so walk a copy.
        for (var linger : List.copyOf(list)) {
            if (!list.contains(linger)) continue;
            if (linger.p == p && p.serverLevel() == linger.level && time < linger.until && linger.tick(time)) continue;
            if (list.remove(linger)) linger.end();
        }
        if (list.isEmpty()) ACTIVE.remove(p.getUUID(), list);
    }

    static void clear(ServerPlayer p) {
        var list = ACTIVE.remove(p.getUUID());
        if (list == null) return;
        for (var linger : List.copyOf(list)) linger.end();
        list.clear();
    }

    /** A second press of {@code m}'s key while its first cast is still out. True if it was used. */
    static boolean again(ServerPlayer p, MoveDef m) {
        var list = ACTIVE.get(p.getUUID());
        if (list == null || !p.isAlive() || p.isSpectator() || Casting.isStunned(p)) return false;
        for (var linger : List.copyOf(list)) {
            if (linger.p != p || p.serverLevel() != linger.level || !linger.ctx.move().id().equals(m.id())
                    || !linger.again()) continue;
            if (list.remove(linger)) linger.end();
            return true;
        }
        return false;
    }

    /** Every foe within {@code radius} blocks of {@code at}, nearest first. */
    private static List<LivingEntity> foes(ServerPlayer p, Vec3 at, double radius) {
        var found = p.serverLevel().getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(radius + 1),
                e -> e.isAlive() && Casting.enemy(p, e) && center(e).distanceToSqr(at) <= radius * radius);
        found.sort(Comparator.comparingDouble(e -> center(e).distanceToSqr(at)));
        return found;
    }

    private static Vec3 center(LivingEntity e) {
        return e.getBoundingBox().getCenter();
    }

    // ---- Ice-Make: Clone ----

    static void decoy(BehaviorContext ctx) {
        add(new Decoy(ctx));
    }

    private static final class Decoy extends Linger {
        final Vec3 feet;
        final AABB box;

        Decoy(BehaviorContext ctx) {
            super(ctx, DECOY_TICKS);
            // The context remembers where the caster stood before the backstep.
            feet = ctx.eye().subtract(0, p.getEyeHeight(), 0);
            box = p.getDimensions(p.getPose()).makeBoundingBox(feet);
            ctx.fx("linger_decoy", feet, feet.add(ctx.flatDir()), DECOY_TICKS, 1);
        }

        @Override
        boolean tick(long time) {
            if (time < ctx.now() + LURE_TICKS && (time - ctx.now()) % 5 == 0) {
                for (var mob : level.getEntitiesOfClass(Mob.class, box.inflate(12),
                        e -> e.getTarget() == p && !MobWeight.heavy(e))) {
                    mob.setTarget(null);
                    mob.getNavigation().moveTo(feet.x, feet.y, feet.z, 1.1);
                }
            }
            if (!struck()) return true;
            Vec3 middle = box.getCenter();
            ctx.fx("shatter", middle, middle.add(ctx.flatDir()), 1, 1.2);
            for (var e : foes(p, middle, DECOY_BURST))
                if (ctx.hit(e, DECOY_DAMAGE)) Casting.applyEffects(e, "slowness:40:1");
            return false;
        }

        private boolean struck() {
            if (Casting.enemyShotThrough(p, box)) return true;
            for (var shot : level.getEntitiesOfClass(Projectile.class, box.inflate(4))) {
                if (!(shot.getOwner() instanceof LivingEntity shooter) || !Casting.enemy(p, shooter)) continue;
                var near = box.inflate(.2);
                Vec3 from = new Vec3(shot.xo, shot.yo, shot.zo);
                if (near.contains(shot.position()) || near.clip(from, shot.position()).isPresent()) {
                    shot.discard();
                    return true;
                }
            }
            for (var e : level.getEntitiesOfClass(LivingEntity.class, box.inflate(3.2), e -> Casting.enemy(p, e))) {
                if (e instanceof Mob && e.getBoundingBox().intersects(box.inflate(.25))) return true;
                Vec3 reach = e.getEyePosition().add(e.getLookAngle().scale(3.2));
                if (e.swinging && (box.contains(e.getEyePosition()) || box.clip(e.getEyePosition(), reach).isPresent()))
                    return true;
            }
            return false;
        }
    }

    // ---- Card Magic: Joker's Switch ----

    static boolean joker(BehaviorContext ctx) {
        var p = ctx.caster();
        Vec3 from = p.getEyePosition().add(0, -.45, 0);
        Vec3 dir = com.arcaneguilds.magic.behavior.DashBehavior.dodgeVector(ctx);
        Vec3 end = ctx.clip(from, from.add(dir.scale(ctx.range())));
        double reach = from.distanceTo(end) - .5;
        ctx.grantDodgePass(MovementSpells.DEFAULT_PASS_THROUGH_TICKS + JOKER_TICKS);
        Vec3 spot = from.add(dir.scale(Math.max(.4, reach)));
        ctx.fx("strike", from, spot, JOKER_TICKS, .8);
        add(new Joker(ctx, spot));
        return true;
    }

    private static final class Joker extends Linger {
        final Vec3 spot;

        Joker(BehaviorContext ctx, Vec3 spot) {
            super(ctx, JOKER_TICKS + 2);
            this.spot = spot;
        }

        @Override
        boolean tick(long time) {
            if (time < ctx.now() + JOKER_TICKS) return true;
            Vec3 from = p.getEyePosition().add(0, -.45, 0);
            // The joker only pulls you along an open path: no wall and no foe in the way.
            boolean open = !Casting.isStunned(p) && !p.isPassenger()
                    && ctx.clip(from, spot).distanceToSqr(spot) < .01 && ctx.targets(from, spot, .3).isEmpty();
            double drop = from.y - p.getY();
            if (open) for (double step : new double[] {0, .5, 1}) {
                if (!ctx.teleportEntitySafe(p, spot.add(0, step - drop, 0))) continue;
                ctx.liftCaster(ctx.params().num("lift", 0));
                ctx.fx("strike", spot, from, JOKER_TICKS, .8);
                return false;
            }
            ctx.hint("Something blocked the joker.");
            return false;
        }
    }

    // ---- Card Magic: Diamond Cut ----

    static void diamond(BehaviorContext ctx) {
        add(new Diamond(ctx));
    }

    private static final class Diamond extends Linger {
        Diamond(BehaviorContext ctx) {
            super(ctx, SPLIT_TICKS);
        }

        @Override
        boolean tick(long time) {
            return true;
        }

        @Override
        boolean again() {
            var shot = Casting.takeShot(p, ctx.move());
            if (shot == null) return false;
            for (int side = -1; side <= 1; side += 2) {
                // One cutter leaves up and to one side, the other down and to the other.
                Vec3 ray = shot.direction().yRot(side * .28f).add(0, side * .06, 0).normalize();
                ctx.spawnShot(shot.at(), ray, 1.9, .45, Math.max(7, shot.left()), null, 0, false, false, 0,
                        ctx.effectiveDamage(ctx.move().damage() * .6), null);
            }
            return true;
        }
    }

    // ---- Requip: Dagger Recall ----

    static void dagger(BehaviorContext ctx) {
        add(new Dagger(ctx));
    }

    /** The thrown dagger landed: it stays in the foe until it is recalled. */
    static void stick(ServerPlayer p, LivingEntity e, MoveDef m) {
        for (var linger : ACTIVE.getOrDefault(p.getUUID(), List.of()))
            if (linger instanceof Dagger dagger && dagger.foe == null && dagger.ctx.move().id().equals(m.id()))
                dagger.stuckIn(e);
    }

    private static final class Dagger extends Linger {
        LivingEntity foe;
        Vec3 at;

        Dagger(BehaviorContext ctx) {
            super(ctx, 20);
        }

        void stuckIn(LivingEntity e) {
            foe = e;
            at = center(e);
            until = p.serverLevel().getGameTime() + DAGGER_TICKS;
            ctx.fx("linger_dagger", at, at.add(ctx.flatDir()), DAGGER_TICKS, e.getId());
            ctx.hint("Cast again to recall the dagger.");
        }

        @Override
        boolean tick(long time) {
            if (foe != null && foe.isAlive() && foe.level() == level) at = center(foe);
            return at == null || at.distanceTo(p.position()) <= ctx.range() * 2;
        }

        @Override
        boolean again() {
            if (foe == null) return false;
            Vec3 hand = p.getEyePosition().add(0, -.3, 0);
            Vec3 end = ctx.clip(at, hand);
            ctx.fx("strike", at, end, Math.max(3, (int) (at.distanceTo(end) / 2.2)), 1);
            double damage = ctx.move().damage() * .5;
            if (foe.isAlive() && foe.level() == level && Casting.enemy(p, foe)) ctx.hit(foe, damage);
            var pursuers = ctx.targets(at, end, .5);
            pursuers.remove(foe);
            pursuers.stream().limit(3).forEach(e -> ctx.hit(e, damage));
            return true;
        }
    }

    // ---- Celestial Magic: Binary Orbit ----

    static boolean orbit(BehaviorContext ctx) {
        var foe = ctx.lock(ctx.range());
        Vec3 at;
        if (foe != null) at = center(foe);
        else {
            // No foe under the crosshair: the stars circle the spot you aimed at.
            Vec3 floor = ctx.aimedFloorBelow(ctx.clip(ctx.eye(), ctx.eye().add(ctx.look().scale(ctx.range()))));
            if (floor == null) return false;
            at = floor.add(0, .9, 0);
        }
        ctx.fx("strike", at, at.add(ctx.flatDir()), 10, 1);
        if (foe != null) ctx.hit(foe, ctx.move().damage() * .4);
        add(new Orbit(ctx, foe, at));
        return true;
    }

    private static final class Orbit extends Linger {
        final LivingEntity foe;
        final Set<LivingEntity> crossed = new HashSet<>();
        Vec3 at;

        Orbit(BehaviorContext ctx, LivingEntity foe, Vec3 at) {
            super(ctx, ORBIT_TICKS);
            this.foe = foe;
            this.at = at;
            ctx.fx("linger_orbit", at, at.add(ctx.flatDir()), ORBIT_TICKS, foe == null ? -1 : foe.getId());
        }

        @Override
        boolean tick(long time) {
            if (foe != null) {
                if (!foe.isAlive() || foe.level() != level) return false;
                at = center(foe);
            }
            double turn = level.getGameTime() * ORBIT_SPEED;
            Vec3 arm = new Vec3(Math.cos(turn) * ORBIT_RADIUS, 0, Math.sin(turn) * ORBIT_RADIUS);
            for (var e : foes(p, at, ORBIT_RADIUS + .6)) {
                if (e == foe || crossed.contains(e) || Math.abs(center(e).y - at.y) > 1.8
                        || flatDistance(center(e), at.subtract(arm), at.add(arm)) > .5 + e.getBbWidth() / 2) continue;
                crossed.add(e);
                ctx.fx("linger_line", at.subtract(arm), at.add(arm), 6, 2);
                ctx.hit(e, ctx.move().damage());
                if (foe != null && foe.isAlive()) {
                    foe.invulnerableTime = 0;       // its own earlier hit mustn't swallow this one
                    ctx.hit(foe, ctx.move().damage() * .4);
                }
                if (crossed.size() >= ctx.move().maxTargets()) return false;
            }
            return true;
        }
    }

    /** How far {@code point} is from the segment, seen from above. */
    static double flatDistance(Vec3 point, Vec3 a, Vec3 b) {
        double dx = b.x - a.x, dz = b.z - a.z, len = dx * dx + dz * dz;
        double t = len < 1e-9 ? 0 : Math.clamp(((point.x - a.x) * dx + (point.z - a.z) * dz) / len, 0, 1);
        return Math.hypot(point.x - a.x - dx * t, point.z - a.z - dz * t);
    }

    // ---- Celestial Magic: Star Chart ----

    static boolean chart(BehaviorContext ctx) {
        var p = ctx.caster();
        var stars = p.serverLevel().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(ctx.range()),
                e -> e.isAlive() && Casting.enemy(p, e) && p.distanceTo(e) <= ctx.range() && p.hasLineOfSight(e)
                        && ctx.look().dot(center(e).subtract(ctx.eye()).normalize()) > .6);
        if (stars.isEmpty()) return false;
        // The three closest to where you look.
        stars.sort(Comparator.comparingDouble(e -> -ctx.look().dot(center(e).subtract(ctx.eye()).normalize())));
        stars = new ArrayList<>(stars.subList(0, Math.min(3, stars.size())));
        for (var e : stars) ctx.fx("strike", ctx.eye(), center(e), 8, .5);
        if (stars.size() > 1) add(new Chart(ctx, stars));
        for (var e : stars) ctx.hit(e, ctx.move().damage() * (stars.size() == 1 ? 1 : .75));
        return true;
    }

    private static final class Chart extends Linger {
        final List<LivingEntity> stars;
        final Set<LivingEntity> crossed = new HashSet<>();

        Chart(BehaviorContext ctx, List<LivingEntity> stars) {
            super(ctx, CHART_TICKS);
            this.stars = new ArrayList<>(stars);
        }

        @Override
        boolean tick(long time) {
            stars.removeIf(e -> !e.isAlive() || e.level() != level);
            if (stars.size() < 2) return false;
            boolean draw = (time - ctx.now()) % 4 == 0;
            for (int i = 0; i < (stars.size() == 2 ? 1 : 3); i++) {
                Vec3 a = center(stars.get(i)), b = center(stars.get((i + 1) % stars.size()));
                if (a.distanceTo(b) > ctx.range() || ctx.clip(a, b).distanceToSqr(b) > .01) continue;
                if (draw) ctx.fx("linger_line", a, b, 5, 1);
                for (var e : ctx.targets(a, b, .25)) {
                    if (stars.contains(e) || !crossed.add(e)) continue;
                    ctx.hit(e, ctx.move().damage());
                }
            }
            return true;
        }
    }
}
