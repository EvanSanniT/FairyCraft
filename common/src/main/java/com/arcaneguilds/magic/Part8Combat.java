package com.arcaneguilds.magic;

import com.arcaneguilds.magic.behavior.BehaviorContext;
import com.arcaneguilds.magic.kit.MoveDef;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Secondary jobs for pool spells. Cast benefits run once, contact benefits only on accepted hits. */
final class Part8Combat {
    private Part8Combat() {}

    /** Evening Wish: a star waiting on an ally until they fall below half health, or it fades. */
    private record Wish(long until, String moveId) {}
    private static final java.util.Map<java.util.UUID, Wish> WISHES = new java.util.HashMap<>();
    static final float WISH_HEAL = 6;

    /** Runs each tick for every living player. */
    static void tick(ServerPlayer p, long time) {
        SpellLingers.tick(p, time);
        var wish = WISHES.get(p.getUUID());
        if (wish == null) return;
        if (time >= wish.until()) WISHES.remove(p.getUUID());
        else if (p.getHealth() < p.getMaxHealth() / 2) {
            WISHES.remove(p.getUUID());
            p.heal(WISH_HEAL);
            MotionSickness.healingSpell(p, wish.moveId());
        }
    }

    static void clear(ServerPlayer p) {
        WISHES.remove(p.getUUID());
        SpellLingers.clear(p);
    }

    /** Straight Flush: each card that lands on the same foe hits harder than the one before. */
    static float flush(MoveDef m, int landedBefore) {
        return m.behavior().text("technique", "").equals("flush") ? 1 + .1f * Math.clamp(landedBefore, 0, 4) : 1;
    }

    static java.util.List<ServerPlayer> allies(ServerPlayer p, double distance) {
        var list = p.serverLevel().getEntitiesOfClass(ServerPlayer.class, p.getBoundingBox().inflate(distance),
                e -> e != p && e.isAlive() && !e.isSpectator() && p.distanceTo(e) <= distance
                        && Casting.sameSide(p, e) && p.hasLineOfSight(e));
        list.sort(java.util.Comparator.comparingDouble(e -> e.getHealth() / e.getMaxHealth()));
        return list;
    }

    /** Deliveries with target selection that a normal fan or projectile cannot represent. */
    static boolean direct(BehaviorContext ctx) {
        var move = ctx.move();
        String key = ctx.params().text("technique", "");
        var p = ctx.caster();
        if (key.equals("bottom")) {
            var end = ctx.lane(ctx.eye(), ctx.eye().add(ctx.look().scale(ctx.range())));
            var last = ctx.targets(ctx.eye(), end, .7).stream().max(java.util.Comparator.comparingDouble((LivingEntity foe) -> p.distanceTo(foe)));
            ctx.fx("strike", ctx.eye(), end, 8, .7);
            last.ifPresent(e -> {
                if (ctx.hit(e, move.damage())) push(p, e, 0, 0, .35);
            });
            return true;
        }
        if (key.equals("switch")) return SpellLingers.joker(ctx);
        if (key.equals("orbit")) return SpellLingers.orbit(ctx);
        if (key.equals("chart")) return SpellLingers.chart(ctx);
        if (key.equals("outer_edge")) {
            ctx.fx("strike", p.position(), p.position().add(ctx.flatDir()), 15, move.radius());
            for (var e : ctx.areaTargets(p.position(), move.radius(), java.util.List.of()))
                if (p.distanceTo(e) > 2.1 && ctx.hit(e, move.damage())) push(p, e, .55, .2, .1);
            return true;
        }
        if (key.equals("mice") || key.equals("sundown")) {
            int limit = key.equals("mice") ? 4 : 6;
            var targets = p.serverLevel().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(ctx.range()),
                    e -> Casting.enemy(p, e) && p.distanceTo(e) <= ctx.range() && p.hasLineOfSight(e)
                            && ctx.look().dot(e.getBoundingBox().getCenter().subtract(ctx.eye()).normalize()) > .7);
            if (targets.isEmpty()) return false;
            targets.sort(java.util.Comparator.comparingDouble((LivingEntity foe) -> p.distanceTo(foe)));
            for (LivingEntity e : targets.stream().limit(limit).toList()) {
                var center = e.getBoundingBox().getCenter();
                var ray = center.subtract(ctx.eye()).normalize();
                int duration = Math.max(3, (int) (ctx.eye().distanceTo(center) / (limit == 4 ? 1.35 : 3)));
                ctx.fx("strike", ctx.eye(), center, duration, .45);
                ctx.spawnShot(ctx.eye(), ray, 2, .3, ctx.range(), e, duration, false, false, 0,
                        ctx.effectiveDamage(move.damage()), null);
            }
            return true;
        }
        return false;
    }

    static void cast(BehaviorContext ctx) {
        var p = ctx.caster();
        String key = ctx.params().text("technique", "");
        switch (key) {
            case "well" -> {
                var patients = allies(p, 5);
                patients.add(p);
                patients.removeIf(e -> e.getHealth() >= e.getMaxHealth());
                for (var patient : patients) ctx.heal(patient, 8.0 / patients.size());
            }
            case "hearts" -> {
                var patients = allies(p, 10);
                if (patients.isEmpty()) ctx.heal(p, 4);
                else {
                    var ally = patients.getFirst();
                    boolean hurt = p.getHealth() / p.getMaxHealth() < ally.getHealth() / ally.getMaxHealth();
                    ctx.heal(p, hurt ? 5 : 3);
                    ctx.heal(ally, hurt ? 3 : 5);
                }
            }
            case "wish" -> {
                var patients = allies(p, 8);
                var patient = patients.isEmpty() ? p : patients.getFirst();
                WISHES.put(patient.getUUID(), new Wish(ctx.now() + ctx.params().integer("duration_ticks", 64), ctx.move().id()));
            }
            case "dawn" -> {
                p.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
                for (var ally : allies(p, 5)) ally.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
            }
            case "shelter" -> allies(p, 4).stream().findFirst().ifPresent(e -> Casting.applyEffects(e, "absorption:36:0"));
            case "returning" -> {
                var end = ctx.clip(ctx.eye(), ctx.eye().add(ctx.look().scale(ctx.range())));
                ctx.queueShot(end, ctx.look().scale(-1), .5, ctx.effectiveDamage(ctx.move().damage() * .5), ctx.now() + 14);
            }
            case "intercept" -> {
                var end = ctx.clip(ctx.eye(), ctx.eye().add(ctx.look().scale(ctx.range())));
                for (var arrow : p.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.projectile.AbstractArrow.class,
                        new net.minecraft.world.phys.AABB(ctx.eye(), end).inflate(1))) {
                    if (!(arrow.getOwner() instanceof LivingEntity shooter) || !Casting.enemy(p, shooter)
                            || !p.hasLineOfSight(arrow) || arrow.getDeltaMovement().dot(ctx.look()) >= 0
                            || arrow.position().subtract(ctx.eye()).cross(ctx.look()).lengthSqr() > 1) continue;
                    arrow.discard();
                    ctx.blast(arrow.position(), 2, ctx.move().damage() * .5, java.util.List.of());
                    break;
                }
            }
            case "float" -> Casting.applyEffects(p, "slow_falling:55:0");
            case "slip" -> Casting.applyEffects(p, "speed:22:1");
            case "soothe" -> ctx.heal(p, 2);
            case "stream" -> Casting.applyEffects(p, "dolphins_grace:100:0,speed:20:0");
            case "douse" -> {
                for (var ally : allies(p, 6)) ally.clearFire();
                p.clearFire();
                Casting.applyEffects(p, "fire_resistance:50:0");
            }
            case "veil" -> Casting.applyEffects(p, "invisibility:28:0");
            case "rally" -> ctx.buffAllies(6, "strength:35:0");
            case "relay" -> ctx.buffAllies(7, "speed:50:1");
            case "cleanse" -> p.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
            case "night" -> Casting.applyEffects(p, "night_vision:240:0");
            case "foresight" -> {
                for (var e : ctx.areaTargets(p.position(), 7, java.util.List.of()))
                    Casting.applyEffects(e, "glowing:40:0");
            }
            case "brace" -> Casting.applyEffects(p, "resistance:24:0");
            case "shed" -> {
                p.removeEffect(MobEffects.POISON);
                p.removeEffect(MobEffects.WEAKNESS);
            }
            case "snack" -> Casting.applyEffects(p, "regeneration:60:0");
            case "glide" -> Casting.applyEffects(p, "slow_falling:36:0,speed:36:0");
            case "sanctuary" -> ctx.buffAllies(4, "regeneration:55:0");
            case "fortify" -> Casting.applyEffects(p, "absorption:38:0");
            case "guard" -> ctx.buffAllies(5, "resistance:35:0");
            case "repel" -> {
                for (var e : ctx.areaTargets(p.position(), 3, java.util.List.of()))
                    push(p, e, .5, 0, .12);
            }
            case "decoy" -> SpellLingers.decoy(ctx);
            case "split_shot" -> SpellLingers.diamond(ctx);
            case "recall" -> SpellLingers.dagger(ctx);
            case "jump" -> ctx.liftCaster(.45);
            case "vault" -> ctx.liftCaster(.32);
            case "spring" -> Casting.applyEffects(p, "jump_boost:55:1");
            case "surf" -> Casting.applyEffects(p, "dolphins_grace:80:0,water_breathing:120:0");
            case "surge" -> Casting.applyEffects(p, "strength:30:0");
            case "rush" -> Casting.applyEffects(p, "speed:44:0");
            case "feint" -> Casting.applyEffects(p, "invisibility:12:0,speed:16:0");
            case "recoil" -> {
                Vec3 back = ctx.flatDir().scale(-.44);
                p.push(back.x, .12, back.z);
                p.hurtMarked = true;
            }
            case "trail" -> ctx.buffAllies(4, "speed:26:0,slow_falling:40:0");
        }
    }

    static float damage(ServerPlayer p, LivingEntity e, MoveDef m, float damage) {
        boolean bonus = switch (m.behavior().text("technique", "")) {
            case "airborne" -> !e.onGround();
            case "counter" -> e.getDeltaMovement().dot(p.position().subtract(e.position())) > .1;
            case "unison" -> !allies(p, 8).isEmpty();
            case "finish" -> e.getHealth() < .35f * e.getMaxHealth();
            case "hunt" -> e.hasEffect(MobEffects.GLOWING) || e.getHealth() < e.getMaxHealth() * .5;
            case "chase" -> e.getDeltaMovement().dot(e.position().subtract(p.position())) > .1;
            case "pounce" -> p.isSprinting();
            case "dive" -> !p.onGround() && p.getDeltaMovement().y < 0;
            case "flank" -> e.getLookAngle().dot(p.position().subtract(e.position()).normalize()) < .15;
            case "pierce" -> e.getArmorValue() >= 8;
            case "breach" -> e.isBlocking() || e.getAbsorptionAmount() > 0;
            case "crush" -> MobWeight.heavy(e);
            case "echo" -> e.hasEffect(MobEffects.WEAKNESS);
            case "repeat" -> e.hasEffect(MobEffects.GLOWING);
            case "burn" -> e.isOnFire();
            case "split" -> !p.level().getEntitiesOfClass(LivingEntity.class, e.getBoundingBox().inflate(2.5),
                    other -> other != e && Casting.enemy(p, other)).isEmpty();
            case "tip" -> p.distanceTo(e) >= m.range() * .78;
            case "last_light" -> p.getHealth() < p.getMaxHealth() * .5;
            case "sundown" -> !p.level().isDay();
            case "stride" -> p.distanceTo(e) > 6;
            case "flashover" -> e.isOnFire();
            case "steady" -> p.getDeltaMovement().horizontalDistanceSqr() < .0025;
            default -> false;
        };
        return bonus ? damage * 1.15f : damage;
    }

    static void contact(ServerPlayer p, LivingEntity e, MoveDef m) {
        if (!e.isAlive()) return;
        switch (m.behavior().text("technique", "")) {
            case "recall" -> SpellLingers.stick(p, e, m);
            case "grapnel" -> {
                Vec3 pull = e.position().subtract(p.position());
                if (pull.length() > 3 && p.hasLineOfSight(e)) {
                    Vec3 impulse = pull.normalize().scale(Math.min(1.3, (pull.length() - 3) * .16));
                    p.push(impulse.x, Math.clamp(impulse.y, -.25, .25), impulse.z);
                    p.hurtMarked = true;
                }
            }
            case "cover" -> {
                if (e.getDeltaMovement().dot(p.position().subtract(e.position())) > 0) push(p, e, .36, 0, 0);
            }
            case "converge" -> {
                Vec3 aim = p.getLookAngle();
                Vec3 delta = e.position().subtract(p.position());
                Vec3 push = aim.scale(aim.dot(delta)).subtract(delta).normalize().scale(.32);
                if (!MobWeight.heavy(e)) {
                    e.push(push.x, .08, push.z);
                    e.hurtMarked = true;
                }
            }
            case "tidal_star" -> { if (p.distanceTo(e) < 2) push(p, e, 0, 0, .42); }
            case "wild" -> {
                if (e.getDeltaMovement().horizontalDistanceSqr() > .01) Casting.applyEffects(e, "slowness:16:1");
                else e.igniteForTicks(30);
            }
            case "splinters" -> {
                Vec3 ray = e.position().subtract(p.position()).normalize();
                for (var other : p.serverLevel().getEntitiesOfClass(LivingEntity.class, e.getBoundingBox().inflate(3),
                        other -> other != e && Casting.enemy(p, other) && e.hasLineOfSight(other)
                                && other.position().subtract(e.position()).normalize().dot(ray) > .7))
                    push(p, other, .6, 0, .15);
            }
            case "lift" -> push(p, e, .08, 0, .32);
            case "launch" -> push(p, e, .25, 0, .42);
            case "pull" -> push(p, e, -.46, 0, .08);
            case "reel" -> { if (p.distanceTo(e) > 3) push(p, e, -.74, 0, .13); }
            case "shove" -> push(p, e, .62, 0, .1);
            case "bash" -> push(p, e, .36, 0, .23);
            case "turn" -> push(p, e, 0, -.5, .08);
            case "sweep" -> push(p, e, .2, .42, .1);
            case "vortex" -> push(p, e, -.32, .36, .12);
            case "slam" -> { if (!e.onGround()) push(p, e, .1, 0, -.52); }
            case "ground" -> push(p, e, 0, 0, -.24);
            case "mark" -> Casting.applyEffects(e, "glowing:72:0");
            case "weaken" -> Casting.applyEffects(e, "weakness:50:0");
            case "fracture" -> Casting.applyEffects(e, "weakness:26:1");
            case "prime" -> Casting.applyEffects(e, "glowing:40:0,weakness:40:0");
            case "blind" -> Casting.applyEffects(e, "blindness:18:0");
            case "dazzle" -> Casting.applyEffects(e, "glowing:36:0,blindness:10:0");
            case "fright" -> {
                push(p, e, .36, 0, .04);
                Casting.applyEffects(e, "weakness:32:0");
            }
            case "poison" -> Casting.applyEffects(e, "poison:35:0");
            case "bleed" -> Casting.applyEffects(e, "wither:42:0");
            case "frost" -> { e.clearFire(); Casting.applyEffects(e, "weakness:34:0"); }
            case "scorch" -> e.igniteForTicks(28);
            case "flashover" -> {
                if (e.isOnFire()) {
                    e.clearFire();
                    for (var other : p.serverLevel().getEntitiesOfClass(LivingEntity.class,
                            e.getBoundingBox().inflate(2.5), other -> other != e && Casting.enemy(p, other)
                                    && e.hasLineOfSight(other))) other.igniteForTicks(40);
                }
            }
        }
    }

    private static void push(ServerPlayer p, LivingEntity e, double forward, double side, double y) {
        if (MobWeight.heavy(e)) return;
        Vec3 d = e.position().subtract(p.position()).multiply(1, 0, 1).normalize();
        e.push(d.x * forward - d.z * side, y, d.z * forward + d.x * side);
        e.hurtMarked = true;
    }
}
