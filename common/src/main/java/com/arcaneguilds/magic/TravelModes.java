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
 *       drain it every second they are up, moving or not (Evan, Dec 11); V again lets go;</li>
 *   <li>taps (Teleport blink, Lightning travel, Fire thrust) move the mage at once for a Mana cost and a short
 *       cooldown.</li>
 * </ul>
 * Movement forms never take a spell slot, never change the loadout, never hurt anyone and never touch terrain.
 * Casting stays allowed in a held form, so High Speed can chain its rushes while running.
 */
public final class TravelModes {
    private TravelModes() {}

    public enum Kind {
        RUN, BLINK, BOLT, RIDE, GLIDE, GIANT, SURF, THRUST;

        public boolean held() {
            return this != BLINK && this != BOLT && this != THRUST;
        }
    }

    /**
     * @param cost          Mana to enter a held form, or per tap
     * @param drainPerSec   Mana a second while a held form is up, at Level 100 (more at lower levels)
     * @param cooldownTicks wait after a tap, or after letting go of a held form
     * @param startDistance Level 1 power: blocks for a tap, the speed bonus for a run (RUN, SURF)
     * @param fullDistance  Level 100 power, the same way
     */
    public record Mode(Kind kind, String title, float cost, float drainPerSec, int cooldownTicks,
                       double startDistance, double fullDistance, String look) {
        /** A mode drawn by its kind's own look (run, blink, bolt, ...). */
        public Mode(Kind kind, String title, float cost, float drainPerSec, int cooldownTicks,
                    double startDistance, double fullDistance) {
            this(kind, title, cost, drainPerSec, cooldownTicks, startDistance, fullDistance, null);
        }

        /** Blocks a tap moves a mage at this growth (0 at Level 1, 1 at Level 100). */
        public double distance(double growth) {
            return lerp(startDistance, fullDistance, growth);
        }

        /** Mana a second at this growth: half as much again at Level 1, falling to {@link #drainPerSec} at 100. */
        public float drain(double growth) {
            return (float) (drainPerSec * lerp(DRAIN_START, 1.0, growth));
        }
    }

    /*
     * Step 2.18 (Evan, Dec 10 05:37 UTC): movement forms start somewhat low and grow as the mage levels. Each
     * number below goes from its Level 1 value to its Level 100 value in a straight line.
     */
    /** Held forms cost this much more Mana a second at Level 1. */
    public static final double DRAIN_START = 1.5;
    /** High Speed: Run, +30% at Level 1 up to twice as fast at Level 100 (its mode's power). */
    public static final double RUN_START = 0.3, RUN_FULL = 1.0;
    /** Wind Ride: faster on foot (+15% to +40%), Jump Boost I then II from halfway, and a slow fall. */
    public static final double RIDE_START = 0.15, RIDE_FULL = 0.4;
    /** Titan Giant: 1.5x size at Level 1 up to 2.5x, a longer stride, and steps over what a giant would. */
    public static final double GIANT_START = 1.5, GIANT_FULL = 2.5, GIANT_STEP_START = 0.5, GIANT_STEP_FULL = 1.0;
    /**
     * Evan (Dec 11): a Giant should be a bit faster from the start and stronger, being that big. Run speed +10% at
     * Level 1 up to +25%; spells and fists hit 10% harder at Level 1 up to 25%; knockback resistance 30% up to 60%.
     */
    public static final double GIANT_SPEED_START = 0.10, GIANT_SPEED = 0.25, GIANT_POWER_START = 0.10,
            GIANT_POWER_FULL = 0.25, GIANT_STEADY_START = 0.3, GIANT_STEADY_FULL = 0.6;
    /** Giant strides (same beat as the client's ground shock): enemies within 1.1 blocks per unit of size are shoved. */
    public static final int GIANT_STRIDE_TICKS = 12;
    public static final double GIANT_STOMP_RADIUS = 1.1, GIANT_STOMP_START = 0.35, GIANT_STOMP_FULL = 0.7;

    /*
     * Evan (Dec 11): "the movement forms aren't taking mana away when they move". They did, but 2.5-4 Mana a
     * second was lost in the noise (and practice refills fast once you stop), so held forms now drain twice as
     * much: 5-8 a second at Level 100, half as much again at Level 1.
     */
    public static final Map<String, Mode> MODES = Map.ofEntries(
            // Evan (Dec 11): Fire's movement form is a small thrust, a burst of flame at the feet that pushes the
            // mage forward and a little up (3 blocks at Level 1 up to 6), not a teleport.
            Map.entry("arcaneguilds:fire", new Mode(Kind.THRUST, "Fire Thrust", 6, 0, 30, 3, 6)),
            Map.entry("arcaneguilds:high_speed", new Mode(Kind.RUN, "High Speed: Run", 4, 6, 20, RUN_START, RUN_FULL)),
            // Evan (Dec 11, power balance): Blink was too strong at 4 Mana every half second; now 12 Mana and 2 s.
            Map.entry("arcaneguilds:teleport", new Mode(Kind.BLINK, "Teleport: Blink", 12, 0, 40, 4, 8)),
            Map.entry("arcaneguilds:lightning", new Mode(Kind.BOLT, "Lightning Travel", 7, 0, 30, 6, 14)),
            Map.entry("arcaneguilds:wind", new Mode(Kind.RIDE, "Wind Ride", 4, 5, 20, 0, 0)),
            Map.entry("arcaneguilds:animal_soul", new Mode(Kind.GLIDE, "Animal Soul: Bird", 4, 6, 20, 0, 0)),
            Map.entry("arcaneguilds:titan", new Mode(Kind.GIANT, "Giant", 6, 8, 20, 0, 0)),
            // Evan (Dec 10 05:41 UTC): other magics' movement forms beat running but stay well below High Speed and
            // Teleport. Ice-Make: Floor skates on a sheet of ice drawn under the feet (step 2.19 TravelFx; visual
            // only, never terrain).
            Map.entry("arcaneguilds:ice_make", new Mode(Kind.RUN, "Ice-Make: Floor", 4, 5, 20, 0.15, 0.45, "ice")),
            // Water Ride: faster on foot, and swims like a dolphin.
            Map.entry("arcaneguilds:water", new Mode(Kind.SURF, "Water Ride", 4, 5, 20, 0.15, 0.4)),
            // Evan (Dec 11, 19:06 UTC): every school gets a movement form; he approved these 13. Held forms beat
            // walking but stay below High Speed: Run; taps push the mage (no teleport) except Star Step.
            Map.entry("arcaneguilds:earth", new Mode(Kind.RUN, "Earth Slide", 4, 5, 20, 0.15, 0.4, "earth_slide")),
            Map.entry("arcaneguilds:sword_magic", new Mode(Kind.RUN, "Flight Armor", 4, 6, 20, 0.25, 0.6, "flight_armor")),
            Map.entry("arcaneguilds:guns_magic", new Mode(Kind.THRUST, "Recoil Jump", 6, 0, 30, 3, 5, "recoil")),
            Map.entry("arcaneguilds:card_magic", new Mode(Kind.RIDE, "Card Glide", 4, 5, 20, 0, 0, "card")),
            Map.entry("arcaneguilds:celestial_spirit", new Mode(Kind.BLINK, "Star Step", 8, 0, 30, 3, 5, "star")),
            Map.entry("arcaneguilds:edolas_staves", new Mode(Kind.THRUST, "Staff Vault", 6, 0, 30, 3, 6, "vault")),
            Map.entry("arcaneguilds:gravity_sword", new Mode(Kind.RIDE, "Low Gravity", 4, 5, 20, 0, 0, "low_gravity")),
            Map.entry("arcaneguilds:heavenly_body", new Mode(Kind.RUN, "Meteor", 5, 7, 20, 0.5, 0.9, "meteor")),
            // Dark Écriture's written wings glide only (Evan, Dec 11: no flying outside full transformations).
            Map.entry("arcaneguilds:script_magic", new Mode(Kind.GLIDE, "Dark Écriture: Wings", 4, 6, 20, 0, 0, "ecriture_wings")),
            Map.entry("arcaneguilds:seith_magic", new Mode(Kind.RIDE, "Doll Ride", 4, 5, 20, 0, 0, "dolls")),
            Map.entry("arcaneguilds:sensory_link", new Mode(Kind.THRUST, "Link Dash", 6, 0, 30, 3, 6, "link")),
            Map.entry("arcaneguilds:solid_script", new Mode(Kind.THRUST, "Solid Script: Dash", 6, 0, 30, 3, 6, "script_dash")),
            // Beast's V holds Beast Soul, so Beast Leap is on the movement-form key (B).
            Map.entry("arcaneguilds:beast", new Mode(Kind.THRUST, "Beast Leap", 6, 0, 30, 3, 6, "leap")));

    static double lerp(double start, double full, double growth) {
        return start + (full - start) * Math.clamp(growth, 0.0, 1.0);
    }

    /** How far a mage's movement form has grown: 0 at Level 1, 1 at the top level (by the saved level). */
    public static double growth(ServerPlayer p) {
        int max = Math.max(2, MagicKits.progression().maxLevel());
        int level = com.arcaneguilds.core.platform.PlayerStore.INSTANCE.magic(p).level();
        return (Math.clamp(level, 1, max) - 1) / (double) (max - 1);
    }

    private static final ResourceLocation SPEED_ID = com.arcaneguilds.core.ArcaneGuilds.id("travel_speed");
    private static final ResourceLocation SCALE_ID = com.arcaneguilds.core.ArcaneGuilds.id("travel_scale");
    private static final ResourceLocation STEP_ID = com.arcaneguilds.core.ArcaneGuilds.id("travel_step");
    private static final ResourceLocation STEADY_ID = com.arcaneguilds.core.ArcaneGuilds.id("travel_steady");

    private static final Map<UUID, Mode> active = new HashMap<>();
    private static final Map<UUID, Long> ready = new HashMap<>();
    /**
     * Where each mage in a held form stood last tick (Giant strides only stomp while moving). Evan (Dec 11):
     * held forms drain Mana the whole time they are up, standing still too, so a mage must choose when to
     * use one rather than keep it on all the time (this replaces "only while moving", Dec 10).
     */
    private static final Map<UUID, Vec3> lastPos = new HashMap<>();
    /** Moving means more than this many blocks a tick (about a slow walk is 0.1). */
    public static final double MOVE_EPSILON = 0.02;

    /** This school's movement form (by namespaced school id, e.g. {@code arcaneguilds:teleport}), or null. */
    public static Mode modeFor(String schoolId) {
        return schoolId == null ? null : MODES.get(schoolId);
    }

    /**
     * Movement forms open at this prestige. Evan (Dec 11, 19:08 UTC): "movement forms should be a prestige 2
     * unlock" (was 0, every mage from Level 1, Dec 10).
     */
    public static final int UNLOCK_PRESTIGE = 2;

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
            Casting.hintPublic(p, m.title() + " opens at Prestige II.");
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
            Vec3 to = tap(p, m);
            if (to.distanceTo(from) < 0.5) {
                Casting.hintPublic(p, "No room to move there.");
                return true;
            }
            d.drain(m.cost(), time);
            ready.put(p.getUUID(), time + m.cooldownTicks());
            ModNetwork.broadcastTravelTap(p, look(d.schoolId(), m), from, to);
            ModNetwork.sync(p);
            return true;
        }
        d.drain(m.cost(), time);
        active.put(p.getUUID(), m);
        lastPos.put(p.getUUID(), p.position());
        apply(p, m);
        ModNetwork.broadcastTravel(p, look(d.schoolId(), m));
        ModNetwork.sync(p);
        return true;
    }

    /** Each server tick: drain held forms and keep their effects up. */
    public static void tick(ServerPlayer p) {
        Mode m = active.get(p.getUUID());
        if (m == null) return;
        long time = now(p);
        MagicData d = Casting.state(p);
        Vec3 last = lastPos.put(p.getUUID(), p.position());
        boolean moving = last != null && p.position().distanceToSqr(last) > MOVE_EPSILON * MOVE_EPSILON;
        if (!d.hasChosen() || !m.equals(modeFor(d.schoolId()))
                || !d.drain(m.drain(growth(p)) / 20f, time)) {
            end(p, true);
            if (d.hasChosen()) Casting.hintPublic(p, "Out of Mana: " + m.title() + " ends.");
            return;
        }
        if (m.kind() == Kind.SURF && time % 20 == 0)
            p.addEffect(new MobEffectInstance(MobEffects.DOLPHINS_GRACE, 30, 0, false, false, true));
        if (m.kind() == Kind.RIDE && time % 20 == 0) {
            p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 30, 0, false, false, true));
            p.addEffect(new MobEffectInstance(MobEffects.JUMP, 30, rideJump(p), false, false, true));
        }
        if (m.kind() == Kind.GIANT && moving && p.onGround() && time % GIANT_STRIDE_TICKS == 0) stomp(p);
        if (time % 10 == 0) ModNetwork.sync(p);
        // Players who come near later still see the form's look (the bird's wings, the ice floor, ...).
        if (time % 100 == 0) ModNetwork.broadcastTravel(p, look(d.schoolId(), m));
    }

    /**
     * Step 2.19: the look a movement form draws on everyone's screen: its kind (run, blink, bolt, ride, glide,
     * giant, surf), except Ice-Make: Floor, which runs like High Speed but draws a sheet of ice ("ice").
     */
    public static String look(String schoolId, Mode m) {
        if (m.look() != null) return m.look();
        return m.kind().name().toLowerCase(java.util.Locale.ROOT);
    }

    /** Lets go of a held form (V again, out of Mana, death, or leaving the magic). */
    public static void end(ServerPlayer p, boolean cooldown) {
        Mode m = active.remove(p.getUUID());
        lastPos.remove(p.getUUID());
        if (m == null) return;
        ModNetwork.broadcastTravel(p, "");
        clearModifiers(p);
        if (m.kind() == Kind.RIDE) {
            p.removeEffect(MobEffects.SLOW_FALLING);
            p.removeEffect(MobEffects.JUMP);
        }
        if (m.kind() == Kind.GLIDE && p.isFallFlying()) p.stopFallFlying();
        if (m.kind() == Kind.SURF) p.removeEffect(MobEffects.DOLPHINS_GRACE);
        if (cooldown) ready.put(p.getUUID(), now(p) + m.cooldownTicks());
        ModNetwork.sync(p);
    }

    public static void clear(ServerPlayer p) {
        end(p, false);
        ready.remove(p.getUUID());
    }

    /**
     * Wind Ride's Jump Boost: II until halfway to Level 100, then III. Evan (Dec 11): the wind carries you, so it
     * jumps a bit higher than before (was I, then II): about 2.3 blocks, then 2.9.
     */
    static int rideJump(ServerPlayer p) {
        return growth(p) >= 0.5 ? 2 : 1;
    }

    private static void apply(ServerPlayer p, Mode m) {
        clearModifiers(p);
        double g = growth(p);
        switch (m.kind()) {
            case RUN -> addSpeed(p, m.distance(g));
            case SURF -> {
                addSpeed(p, m.distance(g));
                p.addEffect(new MobEffectInstance(MobEffects.DOLPHINS_GRACE, 30, 0, false, false, true));
            }
            case RIDE -> {
                addSpeed(p, lerp(RIDE_START, RIDE_FULL, g));
                p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 30, 0, false, false, true));
                p.addEffect(new MobEffectInstance(MobEffects.JUMP, 30, rideJump(p), false, false, true));
            }
            case GIANT -> {
                addSpeed(p, lerp(GIANT_SPEED_START, GIANT_SPEED, g));
                var steady = p.getAttribute(Attributes.KNOCKBACK_RESISTANCE);
                if (steady != null) steady.addTransientModifier(new AttributeModifier(STEADY_ID,
                        lerp(GIANT_STEADY_START, GIANT_STEADY_FULL, g), AttributeModifier.Operation.ADD_VALUE));
                var scale = p.getAttribute(Attributes.SCALE);
                if (scale != null) scale.addTransientModifier(new AttributeModifier(SCALE_ID,
                        lerp(GIANT_START, GIANT_FULL, g) - 1.0, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
                var step = p.getAttribute(Attributes.STEP_HEIGHT);
                if (step != null) step.addTransientModifier(new AttributeModifier(STEP_ID,
                        lerp(GIANT_STEP_START, GIANT_STEP_FULL, g), AttributeModifier.Operation.ADD_VALUE));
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
        var steady = p.getAttribute(Attributes.KNOCKBACK_RESISTANCE);
        if (steady != null) steady.removeModifier(STEADY_ID);
    }

    /**
     * Each Giant stride shoves nearby enemies a little away (Evan, Dec 11: being huge pushes people around). No
     * damage and never terrain: only the same enemies a spell may hit ({@link Casting#enemy}).
     */
    public static void stomp(ServerPlayer p) {
        double g = growth(p);
        double radius = GIANT_STOMP_RADIUS * lerp(GIANT_START, GIANT_FULL, g);
        double push = lerp(GIANT_STOMP_START, GIANT_STOMP_FULL, g);
        var box = p.getBoundingBox().inflate(radius, 1.0, radius);
        for (var e : p.level().getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class, box,
                e -> e != p && e.isAlive() && Casting.enemy(p, e))) {
            double dx = p.getX() - e.getX(), dz = p.getZ() - e.getZ();
            if (dx * dx + dz * dz > radius * radius) continue;
            if (dx * dx + dz * dz < 1e-4) dx = 0.01;
            e.knockback(push, dx, dz);
            e.hurtMarked = true;
        }
    }

    /** Damage multiplier for this mage's spells and fists: above 1 only while they are a Giant. */
    public static float giantPower(ServerPlayer p) {
        return isActive(p, Kind.GIANT) ? (float) (1 + lerp(GIANT_POWER_START, GIANT_POWER_FULL, growth(p))) : 1f;
    }

    /**
     * Teleport blink goes where you look (up and down too); Lightning travel goes level along the ground but
     * farther. Both stop short of blocks, walls and the world border, and land on a free spot.
     */
    private static Vec3 tap(ServerPlayer p, Mode m) {
        Vec3 look = p.getLookAngle();
        Vec3 dir = m.kind() != Kind.BLINK ? new Vec3(look.x, 0, look.z) : look;
        if (dir.lengthSqr() < 1e-6) dir = Vec3.directionFromRotation(0, p.getYRot());
        if (backwards(m)) dir = dir.scale(-1);
        dir = dir.normalize();
        Vec3 from = p.position();
        Vec3 to = from;
        int steps = (int) Math.round(m.distance(growth(p)) / 0.25);
        for (int i = 1; i <= steps; i++) {
            Vec3 step = dir.scale(i * 0.25);
            if (!p.level().noCollision(p, p.getBoundingBox().move(step))
                    || !p.level().getWorldBorder().isWithinBounds(net.minecraft.core.BlockPos.containing(from.add(step)))
                    || Casting.wallBetween(p, p.getEyePosition(), p.getEyePosition().add(step))) break;
            to = from.add(step);
        }
        double moved = to.distanceTo(from);
        if (moved < 0.5) return to;
        if (m.kind() == Kind.THRUST) {
            thrust(p, m, dir, moved);
            return to;
        }
        p.teleportTo(to.x, to.y, to.z);
        p.resetFallDistance();
        return to;
    }

    /** Fire Thrust's push: about {@code blocks} forward through the air, with a small hop. */
    public static final double THRUST_PER_BLOCK = 0.16, THRUST_LIFT = 0.3;

    /**
     * The hop each push-style tap adds: Recoil Jump kicks back and up, Staff Vault goes high, Beast Leap pounces,
     * Link Dash and Solid Script: Dash stay low and quick.
     */
    public static double lift(Mode m) {
        return switch (m.look() == null ? "" : m.look()) {
            case "recoil", "leap" -> 0.45;
            case "vault" -> 0.55;
            case "link" -> 0.12;
            case "script_dash" -> 0.18;
            default -> THRUST_LIFT;
        };
    }

    /** Recoil Jump pushes away from where the mage looks (the shot goes the other way). */
    public static boolean backwards(Mode m) {
        return "recoil".equals(m.look());
    }

    /** Push-style taps: the mage really flies (no teleport), so walls and enemies still stop them. */
    private static void thrust(ServerPlayer p, Mode m, Vec3 dir, double blocks) {
        Vec3 v = dir.scale(blocks * THRUST_PER_BLOCK);
        p.setDeltaMovement(v.x, Math.max(p.getDeltaMovement().y, 0) + lift(m), v.z);
        p.hurtMarked = true;
        p.resetFallDistance();
    }

    private static long now(ServerPlayer p) {
        return p.server.overworld().getGameTime();
    }
}
