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

    static void cast(BehaviorContext ctx) {
        var p = ctx.caster();
        String key = ctx.params().text("technique", "");
        switch (key) {
            case "float" -> Casting.applyEffects(p, "slow_falling:55:0");
            case "slip" -> Casting.applyEffects(p, "speed:22:1");
            case "soothe" -> ctx.heal(p, 2);
            case "stream" -> Casting.applyEffects(p, "dolphins_grace:100:0,speed:20:0");
            case "douse" -> {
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
            case "frost_trail" -> ctx.addDelayed(ctx.eye().add(0, -.7, 0), 2.5, 4, ctx.now() + 10);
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
