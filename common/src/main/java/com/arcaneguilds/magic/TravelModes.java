package com.arcaneguilds.magic;

import com.arcaneguilds.core.network.ModNetwork;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Step 2.18 movement forms (Evan + Brad playtest, Dec 10: speed magics need a felt way to travel). They work from
 * Level 1 (Evan, Dec 10 05:37 UTC: "do what's recommended"), unlike full transformations. A school with no full
 * transformation takes its movement form with V:
 * <ul>
 *   <li>held forms (High Speed run, Wind ride, Animal Soul bird wings, Titan Giant) stay up while Mana lasts and
 *       drain it each second; V again lets go;</li>
 *   <li>taps (Teleport blink, Lightning travel) move the mage at once for a Mana cost and a short cooldown.</li>
 * </ul>
 * Movement forms never take a spell slot, never change the loadout, never hurt anyone and never touch terrain.
 * Casting stays allowed in a held form, so High Speed can chain its rushes while running.
 */
public final class TravelModes {
    private TravelModes() {}

    public enum Kind {
        RUN, BLINK, BOLT, RIDE, GLIDE, GIANT;

        public boolean held() {
            return this != BLINK && this != BOLT;
        }
    }

    /**
     * @param cost          Mana to enter a held form, or per tap
     * @param drainPerSec   Mana a second while a held form is up
     * @param cooldownTicks wait after a tap, or after letting go of a held form
     * @param distance      blocks a tap moves the mage
     */
    public record Mode(Kind kind, String title, float cost, float drainPerSec, int cooldownTicks, double distance) {}

    /** High Speed runs twice as fast. */
    public static final double RUN_BONUS = 1.0;
    /** Wind Ride: faster on foot, a high jump and a slow fall. */
    public static final double RIDE_BONUS = 0.4;
    /** Titan Giant: 2.5x size, longer stride, steps over walls a giant would. */
    public static final double GIANT_SCALE = 2.5, GIANT_SPEED = 0.25, GIANT_STEP = 1.0;

    public static final Map<String, Mode> MODES = Map.of(
            "arcaneguilds:high_speed", new Mode(Kind.RUN, "High Speed: Run", 4, 3, 20, 0),
            "arcaneguilds:teleport", new Mode(Kind.BLINK, "Teleport: Blink", 4, 0, 10, 8),
            "arcaneguilds:lightning", new Mode(Kind.BOLT, "Lightning Travel", 7, 0, 30, 14),
            "arcaneguilds:wind", new Mode(Kind.RIDE, "Wind Ride", 4, 2.5f, 20, 0),
            "arcaneguilds:animal_soul", new Mode(Kind.GLIDE, "Animal Soul: Bird", 4, 3, 20, 0),
            "arcaneguilds:titan", new Mode(Kind.GIANT, "Giant", 6, 4, 20, 0));

    private static final ResourceLocation SPEED_ID = com.arcaneguilds.core.ArcaneGuilds.id("travel_speed");
    private static final ResourceLocation SCALE_ID = com.arcaneguilds.core.ArcaneGuilds.id("travel_scale");
    private static final ResourceLocation STEP_ID = com.arcaneguilds.core.ArcaneGuilds.id("travel_step");

    private static final Map<UUID, Mode> active = new HashMap<>();
    private static final Map<UUID, Long> ready = new HashMap<>();

    /** This school's movement form (by namespaced school id, e.g. {@code arcaneguilds:teleport}), or null. */
    public static Mode modeFor(String schoolId) {
        return schoolId == null ? null : MODES.get(schoolId);
    }

    /** Movement forms open at this prestige: 0, so every mage has theirs from Level 1 (Evan, Dec 10). */
    public static final int UNLOCK_PRESTIGE = 0;

    /** Whether this mage may use their movement form yet (by the saved prestige, also during a try-out). */
    public static boolean unlocked(ServerPlayer p) {
        return com.arcaneguilds.core.platform.PlayerStore.INSTANCE.magic(p).prestige() >= UNLOCK_PRESTIGE;
    }

    /** The held movement form this player is in now, or null. */
    public static Mode activeMode(ServerPlayer p) {
        return p == null ? null : active.get(p.getUUID());
    }

    public static boolean isActive(ServerPlayer p, Kind kind) {
        Mode m = activeMode(p);
        return m != null && m.kind() == kind;
    }

    /** Ticks until this player may use their movement form again. */
    public static int cooldown(ServerPlayer p) {
        return (int) Math.clamp(ready.getOrDefault(p.getUUID(), 0L) - now(p), 0L, 200L);
    }

    /** V with no full form: a held form toggles, a tap moves the mage. Returns true when something happened. */
    public static boolean use(ServerPlayer p, MagicData d) {
        Mode m = modeFor(d.schoolId());
        if (m == null) return false;
        if (!unlocked(p)) {
            Casting.hintPublic(p, m.title() + " opens at Prestige I.");
            return true;
        }
        if (m.kind().held() && active.containsKey(p.getUUID())) {
            end(p, true);
            return true;
        }
        long time = now(p);
        if (time < ready.getOrDefault(p.getUUID(), 0L)) return true;
        if (Casting.isPinned(p)) {
            Casting.hintPublic(p, "You can't move while held.");
            return true;
        }
        if (d.mana() < m.cost()) {
            Casting.hintPublic(p, "Not enough Mana for " + m.title() + ".");
            return true;
        }
        if (!m.kind().held()) {
            Vec3 from = p.position();
            double moved = tap(p, m);
            if (moved < 0.5) {
                Casting.hintPublic(p, "No room to move there.");
                return true;
            }
            d.drain(m.cost(), time);
            ready.put(p.getUUID(), time + m.cooldownTicks());
            Casting.travelFx(p, m, from, p.position());
            ModNetwork.sync(p);
            return true;
        }
        d.drain(m.cost(), time);
        active.put(p.getUUID(), m);
        apply(p, m);
        Casting.travelFx(p, m, p.position(), p.position());
        ModNetwork.sync(p);
        return true;
    }

    /** Each server tick: drain held forms and keep their effects up. */
    public static void tick(ServerPlayer p) {
        Mode m = active.get(p.getUUID());
        if (m == null) return;
        long time = now(p);
        MagicData d = Casting.state(p);
        if (!d.hasChosen() || !m.equals(modeFor(d.schoolId())) || !d.drain(m.drainPerSec() / 20f, time)) {
            end(p, true);
            if (d.hasChosen()) Casting.hintPublic(p, "Out of Mana: " + m.title() + " ends.");
            return;
        }
        if (m.kind() == Kind.RIDE && time % 20 == 0) {
            p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 30, 0, false, false, true));
            p.addEffect(new MobEffectInstance(MobEffects.JUMP, 30, 1, false, false, true));
        }
        if (time % 10 == 0) ModNetwork.sync(p);
    }

    /** Lets go of a held form (V again, out of Mana, death, or leaving the magic). */
    public static void end(ServerPlayer p, boolean cooldown) {
        Mode m = active.remove(p.getUUID());
        if (m == null) return;
        clearModifiers(p);
        if (m.kind() == Kind.RIDE) {
            p.removeEffect(MobEffects.SLOW_FALLING);
            p.removeEffect(MobEffects.JUMP);
        }
        if (m.kind() == Kind.GLIDE && p.isFallFlying()) p.stopFallFlying();
        if (cooldown) ready.put(p.getUUID(), now(p) + m.cooldownTicks());
        ModNetwork.sync(p);
    }

    public static void clear(ServerPlayer p) {
        end(p, false);
        ready.remove(p.getUUID());
    }

    private static void apply(ServerPlayer p, Mode m) {
        clearModifiers(p);
        switch (m.kind()) {
            case RUN -> addSpeed(p, RUN_BONUS);
            case RIDE -> {
                addSpeed(p, RIDE_BONUS);
                p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 30, 0, false, false, true));
                p.addEffect(new MobEffectInstance(MobEffects.JUMP, 30, 1, false, false, true));
            }
            case GIANT -> {
                addSpeed(p, GIANT_SPEED);
                var scale = p.getAttribute(Attributes.SCALE);
                if (scale != null) scale.addTransientModifier(new AttributeModifier(SCALE_ID, GIANT_SCALE - 1.0,
                        AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
                var step = p.getAttribute(Attributes.STEP_HEIGHT);
                if (step != null) step.addTransientModifier(new AttributeModifier(STEP_ID, GIANT_STEP,
                        AttributeModifier.Operation.ADD_VALUE));
            }
            default -> {}
        }
    }

    private static void addSpeed(ServerPlayer p, double bonus) {
        var speed = p.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null) speed.addTransientModifier(new AttributeModifier(SPEED_ID, bonus,
                AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
    }

    private static void clearModifiers(ServerPlayer p) {
        var speed = p.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null) speed.removeModifier(SPEED_ID);
        var scale = p.getAttribute(Attributes.SCALE);
        if (scale != null) scale.removeModifier(SCALE_ID);
        var step = p.getAttribute(Attributes.STEP_HEIGHT);
        if (step != null) step.removeModifier(STEP_ID);
    }

    /**
     * Teleport blink goes where you look (up and down too); Lightning travel goes level along the ground but
     * farther. Both stop short of blocks, walls and the world border, and land on a free spot.
     */
    private static double tap(ServerPlayer p, Mode m) {
        Vec3 look = p.getLookAngle();
        Vec3 dir = m.kind() == Kind.BOLT ? new Vec3(look.x, 0, look.z) : look;
        if (dir.lengthSqr() < 1e-6) dir = Vec3.directionFromRotation(0, p.getYRot());
        dir = dir.normalize();
        Vec3 from = p.position();
        Vec3 to = from;
        int steps = (int) Math.round(m.distance() / 0.25);
        for (int i = 1; i <= steps; i++) {
            Vec3 step = dir.scale(i * 0.25);
            if (!p.level().noCollision(p, p.getBoundingBox().move(step))
                    || !p.level().getWorldBorder().isWithinBounds(net.minecraft.core.BlockPos.containing(from.add(step)))
                    || Casting.wallBetween(p, p.getEyePosition(), p.getEyePosition().add(step))) break;
            to = from.add(step);
        }
        double moved = to.distanceTo(from);
        if (moved < 0.5) return moved;
        p.teleportTo(to.x, to.y, to.z);
        p.resetFallDistance();
        return moved;
    }

    private static long now(ServerPlayer p) {
        return p.server.overworld().getGameTime();
    }
}
