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
            return this != BLINK && this != THRUST;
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
    /** Lightning Travel after its bolt: +25% at Level 1 up to +75%, below High Speed: Run. */
    public static final double BOLT_RUN_START = 0.25, BOLT_RUN_FULL = 0.75;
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
            // Evan (Dec 11): Blink stays at 12 Mana and 2 s; Lightning Travel raised from 7/1.5 s to 14/2.5 s (3.13).
            Map.entry("arcaneguilds:teleport", new Mode(Kind.BLINK, "Teleport: Blink", 12, 0, 40, 4, 8)),
            // Evan (Dec 26, playtest 0.9.7): a single bolt didn't feel like a movement form. Now the bolt starts it, and
            // the mage stays lightning (fast, crackling, shocking whoever they pass) until H again.
            Map.entry("arcaneguilds:lightning", new Mode(Kind.BOLT, "Lightning Travel", 14, 6, 50, 6, 12)),
            Map.entry("arcaneguilds:wind", new Mode(Kind.RIDE, "Wind Ride", 4, 5, 20, 0, 0)),
            Map.entry("arcaneguilds:animal_soul", new Mode(Kind.GLIDE, "Animal Soul: Bird", 4, 6, 20, 0, 0)),
            Map.entry("arcaneguilds:titan", new Mode(Kind.GIANT, "Giant", 6, 8, 20, 0, 0)),
            // Evan (Dec 10 05:41 UTC): other magics' movement forms beat running but stay well below High Speed and
            // Teleport. Ice-Make: Floor skates on a sheet of ice drawn under the feet (step 2.19 TravelFx; visual
            // only, never terrain).
            Map.entry("arcaneguilds:ice_make", new Mode(Kind.RUN, "Ice-Make: Floor", 4, 5, 20, 0.15, 0.45, "ice")),
            // Evan (Dec 29): Ice Devil Slayer uses the same ice-sheet movement form as Ice-Make: Floor (unique look id).
            Map.entry("arcaneguilds:ice_devil_slayer", new Mode(Kind.RUN, "Frostforge Slide", 4, 5, 20, 0.15, 0.45, "devil_ice")),
            // Water Ride: faster on foot, and swims like a dolphin.
            Map.entry("arcaneguilds:water", new Mode(Kind.SURF, "Water Ride", 4, 5, 20, 0.15, 0.4)),
            // Evan (Dec 11, 19:06 UTC): every school gets a movement form; he approved these 13. Held forms beat
            // walking but stay below High Speed: Run; taps push the mage (no teleport) except Star Step.
            Map.entry("arcaneguilds:earth", new Mode(Kind.RUN, "Earth Slide", 4, 5, 20, 0.15, 0.4, "earth_slide")),
            Map.entry("arcaneguilds:sword_magic", new Mode(Kind.RUN, "Flight Armor", 4, 6, 20, 0.2, 0.55, "flight_armor")),
            Map.entry("arcaneguilds:guns_magic", new Mode(Kind.THRUST, "Recoil Jump", 6, 0, 30, 3, 5, "recoil")),
            Map.entry("arcaneguilds:card_magic", new Mode(Kind.RIDE, "Card Glide", 4, 5, 20, 0, 0, "card")),
            Map.entry("arcaneguilds:celestial_spirit", new Mode(Kind.BLINK, "Star Step", 10, 0, 40, 3, 5, "star")),
            Map.entry("arcaneguilds:edolas_staves", new Mode(Kind.THRUST, "Staff Vault", 6, 0, 30, 3, 6, "vault")),
            Map.entry("arcaneguilds:gravity_sword", new Mode(Kind.RIDE, "Low Gravity", 4, 5, 20, 0, 0, "low_gravity")),
            Map.entry("arcaneguilds:heavenly_body", new Mode(Kind.RUN, "Meteor", 5, 7, 20, 0.25, 0.75, "meteor")),
            // Dark Écriture's written wings glide only (Evan, Dec 11: no flying outside full transformations).
            Map.entry("arcaneguilds:script_magic", new Mode(Kind.GLIDE, "Dark Écriture: Wings", 4, 6, 20, 0, 0, "ecriture_wings")),
            Map.entry("arcaneguilds:seith_magic", new Mode(Kind.RIDE, "Doll Ride", 4, 5, 20, 0, 0, "dolls")),
            Map.entry("arcaneguilds:sensory_link", new Mode(Kind.THRUST, "Link Dash", 6, 0, 30, 3, 6, "link")),
            Map.entry("arcaneguilds:solid_script", new Mode(Kind.THRUST, "Solid Script: Dash", 6, 0, 30, 3, 6, "script_dash")),
            // Beast's V holds Beast Soul, so Beast Leap is on the movement-form key (B).
            Map.entry("arcaneguilds:beast", new Mode(Kind.THRUST, "Beast Leap", 6, 0, 30, 3, 6, "leap")),
            // Dec 26: the one school that is neither Lost Magic (Evan, Dec 18: those need none) nor a Dragon Slayer
            // and still had no form. Satan Soul already flies, so this is one hard beat of the wings.
            Map.entry("arcaneguilds:demon", new Mode(Kind.THRUST, "Demon Wing Burst", 6, 0, 30, 3, 6, "demon_burst")));

    /*
     * Step 2.20 (Evan, Dec 12: "heavenly body should not just be walking you should be slightly levitating above
     * the ground and move over 1 block height easily like riding a horse, and card and doll magic if you're riding
     * something you should also not be on the ground but levitating above it"). These forms hover: the mage's own
     * game holds them this far above the ground and lifts them over ledges up to {@link #HOVER_STEP} high
     * (client.HoverMotion). Earth Slide does NOT hover (Evan picked "heavy, grounded steps that leave small
     * cracks" for Earth, Dec 12): it grinds along the ground instead, hard to knock back.
     *
     * Every height stays at or under {@link #HOVER_MAX}: vanilla servers kick a player who floats more than about
     * 0.6 blocks off the ground for 4 s without flight allowed, so a hover must never reach that.
     */
    public static final double HOVER_MAX = 0.5, HOVER_STEP = 1.0;
    private static final Map<String, Double> HOVER = Map.of(
            "meteor", 0.45, "card", 0.5, "dolls", 0.5);
    /** Earth Slide's weight (step 2.20): knockback resistance while it grinds along. */
    public static final double EARTH_STEADY = 0.4;

    /**
     * Looks that skate on top of water instead of sinking into it (client.HoverMotion): Water Ride (step 2.20) and,
     * Evan (Dec 13: "highspeed should run on water"), High Speed: Run, which is fast enough to run across it.
     * Sneak to drop in and swim.
     */
    public static boolean skatesOnWater(String look) {
        return "surf".equals(look) || "run".equals(look);
    }

    /** How high this look hovers above the ground in blocks, or 0 when it walks. */
    public static double hover(String look) {
        return look == null ? 0 : HOVER.getOrDefault(look, 0.0);
    }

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
        // Edolas E2.5: no movement forms on a parkour run.
        if (com.arcaneguilds.world.edolas.parkour.Parkour.blocksTravel(p)) return true;
        // Edolas E1.3: movement forms are suppressed like casts (a held one can still be ended).
        if (!(m.kind().held() && active.containsKey(p.getUUID()))
                && com.arcaneguilds.world.edolas.EdolasMagic.blocks(p)) return true;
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
            tapEffect(p, m, from, to);
            ModNetwork.broadcastTravelTap(p, look(d.schoolId(), m), from, to);
            LostTeacher.echoTap(p, m);
            ModNetwork.sync(p);
            return true;
        }
        d.drain(m.cost(), time);
        if (m.kind() == Kind.BOLT) {
            Vec3 from = p.position(), to = tap(p, m);
            if (to.distanceTo(from) >= 0.5) {
                ModNetwork.broadcastTravelTap(p, look(d.schoolId(), m), from, to);
                LostTeacher.echoTap(p, m);
            }
        }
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
        if (m.kind() == Kind.BOLT && moving) ram(p, time, 1.6, BOLT_SHOCK, 0);
        if (m.look() != null) heldEffect(p, m, time, moving);
        // Hovering is not falling: no fall damage, and no free critical hits from floating.
        // Water Ride and High Speed: Run skate on the water and Wind Ride's air jump lifts: none is a fall either.
        if (hover(m.look()) > 0 || skatesOnWater(look(d.schoolId(), m)) || m.kind() == Kind.RIDE) p.resetFallDistance();
        if (time % 10 == 0) ModNetwork.syncMana(p);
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
        Armour.syncAttributes(p);
        if (m.kind() == Kind.RIDE) {
            p.removeEffect(MobEffects.SLOW_FALLING);
            p.removeEffect(MobEffects.JUMP);
        }
        if (m.kind() == Kind.GLIDE && p.isFallFlying()) p.stopFallFlying();
        if (m.kind() == Kind.SURF) p.removeEffect(MobEffects.DOLPHINS_GRACE);
        if ("earth_slide".equals(m.look())) p.removeEffect(MobEffects.DAMAGE_RESISTANCE);
        if ("flight_armor".equals(m.look())) p.removeEffect(MobEffects.JUMP);
        if (cooldown) ready.put(p.getUUID(), now(p) + m.cooldownTicks());
        ModNetwork.sync(p);
    }

    public static void clear(ServerPlayer p) {
        end(p, false);
        rammed.remove(p.getUUID());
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
            case RUN -> {
                addSpeed(p, m.distance(g));
                if ("earth_slide".equals(m.look())) {
                    var steady = p.getAttribute(Attributes.KNOCKBACK_RESISTANCE);
                    if (steady != null) steady.addTransientModifier(new AttributeModifier(STEADY_ID, EARTH_STEADY,
                            AttributeModifier.Operation.ADD_VALUE));
                }
            }
            case BOLT -> addSpeed(p, lerp(BOLT_RUN_START, BOLT_RUN_FULL, g));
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
        Armour.syncAttributes(p);
    }

    static double speedMultiplier(ServerPlayer p) {
        var speed = p.getAttribute(Attributes.MOVEMENT_SPEED);
        var modifier = speed == null ? null : speed.getModifier(SPEED_ID);
        return modifier == null ? 1 : 1 + modifier.amount();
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

    // ---- Evan (Dec 11): every movement form has its own special effect, like Wind's slow fall and Titan's quake.
    // Not all of them hurt. Only enemies a spell may hit are touched ({@link Casting#enemy}); never terrain.

    static java.util.List<net.minecraft.world.entity.LivingEntity> enemiesNear(ServerPlayer p, Vec3 at,
                                                                                    double radius) {
        var box = new net.minecraft.world.phys.AABB(at, at).inflate(radius, 1.5, radius);
        return p.level().getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class, box,
                e -> e != p && e.isAlive() && Casting.enemy(p, e) && e.position().distanceToSqr(at) <= radius * radius + 2);
    }

    static void hurt(ServerPlayer p, net.minecraft.world.entity.LivingEntity e, float amount) {
        e.hurt(p.damageSources().playerAttack(p), amount);
    }

    static void effect(net.minecraft.world.entity.LivingEntity e, net.minecraft.core.Holder<net.minecraft.world.effect.MobEffect> type,
                       int ticks, int amp, ServerPlayer source) {
        var given = new MobEffectInstance(type, ticks, amp, false, true, true);
        if (type.equals(MobEffects.MOVEMENT_SLOWDOWN)) SlowBreak.slow(e, given, source);
        else e.addEffect(given, source);
    }

    /** Meteor rams each enemy at most once a second. */
    private static final Map<UUID, Map<Integer, Long>> rammed = new HashMap<>();
    /** Lightning Travel's shock for whoever the mage runs past. */
    public static final float BOLT_SHOCK = 2f;
    /** Meteor's ram: 3 damage and a shove. Doll Ride's dolls: a 2-damage shot every 2 s. */
    public static final float METEOR_RAM = 3f, DOLL_SHOT = 2f;
    public static final int DOLL_EVERY = 40;

    /**
     * Held forms, each tick:
     * Earth Slide - stone skin (Resistance I); Flight Armor - light armour (Jump Boost II, no fall damage);
     * Card Glide - a card barrier (Absorption I, renewed every 10 s); Low Gravity - you float, foes within 4 blocks
     * feel heavier (Slowness I); Meteor - ram foes you run into (3 damage and a shove, once a second each);
     * Dark Écriture: Wings - a written curse weakens foes within 3 blocks (Weakness I); Doll Ride - the dolls
     * shoot the nearest foe within 8 blocks for 2 damage every 2 s.
     */
    private static void heldEffect(ServerPlayer p, Mode m, long time, boolean moving) {
        switch (m.look()) {
            case "earth_slide" -> {
                if (time % 20 == 0) p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 30, 0, false, false, true));
            }
            case "flight_armor" -> {
                p.resetFallDistance();
                if (time % 20 == 0) p.addEffect(new MobEffectInstance(MobEffects.JUMP, 30, 1, false, false, true));
            }
            case "card" -> {
                if (time % 200 == 0 || !p.hasEffect(MobEffects.ABSORPTION) && time % 20 == 0)
                    p.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 200, 0, false, false, true));
            }
            case "low_gravity" -> {
                if (time % 20 == 0) for (var e : enemiesNear(p, p.position(), 4)) effect(e, MobEffects.MOVEMENT_SLOWDOWN, 30, 0, p);
            }
            case "meteor" -> {
                if (moving) ram(p, time, 1.4, METEOR_RAM, 0.6);
            }
            case "ecriture_wings" -> {
                if (time % 20 == 0) for (var e : enemiesNear(p, p.position(), 3)) effect(e, MobEffects.WEAKNESS, 30, 0, p);
            }
            case "dolls" -> {
                if (time % DOLL_EVERY != 0) return;
                net.minecraft.world.entity.LivingEntity best = null;
                for (var e : enemiesNear(p, p.position(), 8))
                    if (p.hasLineOfSight(e) && (best == null || e.distanceToSqr(p) < best.distanceToSqr(p))) best = e;
                if (best != null) hurt(p, best, DOLL_SHOT);
            }
            default -> {}
        }
    }

    /** Hurts foes within {@code radius} of a running mage, each at most once a second, and shoves them away. */
    private static void ram(ServerPlayer p, long time, double radius, float damage, double shove) {
        var hits = rammed.computeIfAbsent(p.getUUID(), k -> new HashMap<>());
        for (var e : enemiesNear(p, p.position(), radius)) {
            Long last = hits.get(e.getId());
            if (last != null && time - last < 20) continue;
            hits.put(e.getId(), time);
            hurt(p, e, damage);
            if (shove > 0) e.knockback(shove, p.getX() - e.getX(), p.getZ() - e.getZ());
        }
    }

    /**
     * Taps, once:
     * Fire Thrust - the flame jet sets foes where you pushed off alight (2 s); Recoil Jump - the shot blasts foes
     * in front back; Star Step - foes near where you land glow for 3 s; Staff Vault - the staff knocks foes where
     * you vaulted up into the air; Link Dash - foes along the path are linked and slowed (Slowness II, 2 s);
     * Solid Script: Dash - the word keeps going: Speed I for 3 s; Beast Leap - the pounce hits foes where you land
     * (3 damage and a shove); Demon Wing Burst - the wingbeat throws foes where you took off back.
     */
    private static void tapEffect(ServerPlayer p, Mode m, Vec3 from, Vec3 to) {
        String look = m.look() == null ? (m.kind() == Kind.THRUST ? "thrust" : "") : m.look();
        switch (look) {
            case "thrust" -> {
                for (var e : enemiesNear(p, from, 2.0)) e.igniteForSeconds(2);
            }
            case "recoil" -> {
                Vec3 front = from.add(from.subtract(to).normalize().scale(2));
                for (var e : enemiesNear(p, front, 2.0)) e.knockback(0.8, from.x - e.getX(), from.z - e.getZ());
            }
            case "star" -> {
                for (var e : enemiesNear(p, to, 4.0)) effect(e, MobEffects.GLOWING, 60, 0, p);
            }
            case "vault" -> {
                for (var e : enemiesNear(p, from, 1.8)) {
                    e.push(0, 0.45, 0);
                    e.hurtMarked = true;
                }
            }
            case "link" -> {
                Vec3 d = to.subtract(from);
                for (var e : enemiesNear(p, from.add(d.scale(.5)), d.length() / 2 + 1.5)) {
                    Vec3 rel = e.position().subtract(from);
                    double t = Math.clamp(rel.dot(d) / Math.max(1e-6, d.lengthSqr()), 0, 1);
                    if (e.position().distanceTo(from.add(d.scale(t))) <= 1.5) effect(e, MobEffects.MOVEMENT_SLOWDOWN, 40, 1, p);
                }
            }
            case "demon_burst" -> {
                for (var e : enemiesNear(p, from, 2.5)) {
                    e.knockback(0.9, from.x - e.getX(), from.z - e.getZ());
                    e.hurtMarked = true;
                }
            }
            case "script_dash" -> p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 60, 0, false, false, true));
            case "leap" -> {
                for (var e : enemiesNear(p, to, 2.0)) {
                    hurt(p, e, METEOR_RAM);
                    e.knockback(0.5, to.x - e.getX(), to.z - e.getZ());
                }
            }
            default -> {}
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
        Vec3 step = Vec3.ZERO;
        for (int i = 1; i <= steps; i++) {
            Vec3 next = step.add(dir.scale(0.25));
            // Looking a little down while standing would end a blink in the floor at once: slide along it instead.
            if (dir.y < 0 && !p.level().noCollision(p, p.getBoundingBox().move(next)))
                next = step.add(dir.x * 0.25, 0, dir.z * 0.25);
            step = next;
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
            case "recoil", "leap", "demon_burst" -> 0.45;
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
