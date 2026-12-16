package com.arcaneguilds.magic.client;

import com.arcaneguilds.magic.client.fx.FxBudget;
import com.arcaneguilds.magic.client.fx.FxCanvas;
import com.arcaneguilds.magic.client.fx.FxMesh;
import com.arcaneguilds.magic.client.fx.FxPose;
import com.arcaneguilds.magic.client.fx.Impacts;
import com.arcaneguilds.magic.client.fx.Materials;
import com.arcaneguilds.magic.client.fx.Materials.Material;
import com.arcaneguilds.magic.client.fx.MeshFx;
import com.arcaneguilds.magic.client.fx.MoveShapes;
import com.arcaneguilds.magic.client.fx.Primitives;
import com.arcaneguilds.magic.client.fx.Seals;
import com.arcaneguilds.magic.client.fx.Step218Shapes;

import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * Step 2.19 (Evan, Dec 10 06:38 UTC, 0.8.8 rec 1): every movement form gets its own look instead of a puff of
 * its school's first spell.
 * <ul>
 *   <li>High Speed: Run: green speed lines stream off the body and kick up at the heels;</li>
 *   <li>Ice-Make: Floor: a hexagonal sheet of ice under the feet, leaving fading ice patches behind
 *       (drawn only: it never places a block);</li>
 *   <li>Wind Ride: three wind strands spiral up around the body over a turning ring;</li>
 *   <li>Water Ride: a ring of water at the ankles with a V of droplets as a wake;</li>
 *   <li>Giant: an amber rune band round the waist and a ground shock with every stride;</li>
 *   <li>Teleport: Blink: a column folds away where the mage stood and pops open where they land;</li>
 *   <li>Lightning Travel: a jagged bolt from where the mage was to where they are, with scorch rings.</li>
 * </ul>
 * Animal Soul: Bird keeps its feathered wings ({@link com.arcaneguilds.magic.client.fx.Step218Shapes}).
 * <p>Look pass 2 (Evan, Dec 10: "Water Ride needs to look more like waves... make them all more fluid and
 * actually resemble their elements"): Water Ride rides a curling wave with a foam lip, spray and a foam wake;
 * Run leaves green afterimages and wavy wind streaks; Wind Ride stands on a turning whirlwind funnel with
 * motes caught in it; Ice-Make: Floor carves skate lines and breathes frost mist; Giant cracks the ground
 * (drawn only) with dust and pebbles at every stride; Blink pulls motes in and throws ripples out; Lightning
 * Travel crackles over the body where it lands; Bird sheds drifting feathers.
 * Everything is drawn in the world around the mage, so other players see it and the mage sees their own floor and
 * rings in first person. Visual only: no packets beyond the start, refresh and end the server already sends.
 * <p>Sounds (Evan, Dec 10 15:08 UTC): each form has its own start, its own sound while the mage moves (never
 * standing still), and an end; taps sound where the mage leaves and where they land.
 */
final class TravelFx {
    private TravelFx() {}

    /** One mage in a held movement form. */
    private static final class Look {
        final String kind;
        final long since;
        double lastX = Double.NaN, lastZ, speed;
        double patchX = Double.NaN, patchZ;
        long lastStride, lastStep;
        /** Step 2.20: rise per tick (Wind Ride's lift), facing (High Speed's turns), and when each last fired. */
        double lastY = Double.NaN, lastDy, lastYaw = Double.NaN;
        long burstAt = -100, turnAt = -100;
        final List<double[]> marks = new ArrayList<>(); // ice patches and giant strides: x, y, z, time, yaw
        /** Where the mage was over the last ticks (x, y, z, yaw), newest at {@code head - 1}: Run's afterimages. */
        final double[][] trail = new double[TRAIL][4];
        int trailHead, trailCount;

        Look(String kind, long since) {
            this.kind = kind;
            this.since = since;
        }
    }

    /** One tap: a blink or a lightning bolt. */
    private record Tap(String kind, Vec3 from, Vec3 to, long start, long seed, int owner) {}

    private static final Map<Integer, Look> looks = new HashMap<>();
    private static final List<Tap> taps = new ArrayList<>();
    /** Bench stand-ins never move: draw them as if running. */
    static boolean benchMoving;

    /** Lightning Travel keeps crackling over the body this long after the bolt. */
    static final int CRACKLE_TICKS = 10;
    static final int THRUST_TICKS = 14;
    static final int BLINK_TICKS = 10, BOLT_TICKS = 8, PATCH_TICKS = 40, STRIDE_TICKS = 12, MARKS = 12, TRAIL = 10;

    // ---- Sounds: start, while moving (every STEP_EVERY ticks; Giant on each stride), end ----

    private record Voice(List<SoundStacks.Layer> start, List<SoundStacks.Layer> step, int every,
                         List<SoundStacks.Layer> end) {
        Voice(String start, String step, int every, String end) {
            this(SoundStacks.parse(start), SoundStacks.parse(step), every, SoundStacks.parse(end));
        }
    }

    private static final Map<String, Voice> VOICES = Map.ofEntries(
            // Dec 11: the movement forms every other school got (Evan approved all 13).
            Map.entry("earth_slide", new Voice("block.stone.break@0.8*.5+block.gravel.place@0.9*.4",
                    "block.gravel.step@0.9*.35", 8, "block.stone.place@0.8*.4")),
            Map.entry("flight_armor", new Voice("item.armor.equip_iron@1.3*.6+entity.breeze.wind_burst@1.6*.3",
                    "entity.player.attack.sweep@1.9*.12", 7, "item.armor.equip_iron@1.0*.4")),
            Map.entry("card", new Voice("item.book.page_turn@0.8*.8+entity.breeze.inhale@1.5*.25",
                    "item.book.page_turn@1.4*.2", 12, "item.book.page_turn@0.6*.6")),
            Map.entry("low_gravity", new Voice("block.respawn_anchor.charge@1.6*.4+block.beacon.activate@1.8*.3",
                    "block.amethyst_block.chime@0.7*.25", 14, "block.respawn_anchor.deplete@1.6*.4")),
            Map.entry("meteor", new Voice("entity.firework_rocket.launch@0.8*.6+block.beacon.power_select@1.6*.4",
                    "entity.firework_rocket.blast_far@1.4*.12", 8, "block.beacon.deactivate@1.6*.4")),
            Map.entry("ecriture_wings", new Voice("block.enchantment_table.use@0.8*.6+entity.phantom.flap@1.1*.5",
                    "entity.phantom.flap@1.4*.25", 12, "block.enchantment_table.use@0.6*.4")),
            Map.entry("dolls", new Voice("entity.allay.ambient_with_item@0.7*.5+entity.vex.ambient@0.9*.3",
                    "entity.allay.item_thrown@0.8*.2", 14, "entity.vex.death@1.2*.3")),
            Map.entry("run", new Voice("entity.breeze.wind_burst@1.7*.45+entity.player.attack.sweep@1.8*.4",
                    "entity.player.attack.sweep@2.0*.12", 7, "entity.breeze.inhale@1.8*.3")),
            Map.entry("ice", new Voice("block.glass.place@1.4*.6+block.amethyst_cluster.place@1.3*.6",
                    "block.glass.step@1.5*.35+block.powder_snow.step@1.4*.2", 9, "block.glass.break@1.4*.35")),
            Map.entry("ride", new Voice("entity.breeze.wind_burst@1.2*.55+entity.breeze.inhale@1.3*.3",
                    "entity.phantom.flap@1.8*.15", 10, "entity.breeze.inhale@1.0*.3")),
            Map.entry("surf", new Voice("entity.player.splash@1.2*.6+ambient.underwater.exit@1.4*.4",
                    "entity.generic.swim@1.3*.3", 8, "entity.generic.splash@1.5*.3")),
            Map.entry("giant", new Voice("block.respawn_anchor.charge@0.7*.5+entity.ravager.roar@1.3*.35+block.anvil.land@0.6*.3",
                    "entity.ravager.step@0.8*.6+block.stone.break@0.6*.3", STRIDE_TICKS,
                    "block.respawn_anchor.deplete@0.9*.5")),
            Map.entry("glide", new Voice("entity.phantom.flap@1.2*.7+entity.breeze.wind_burst@1.6*.3",
                    "entity.phantom.flap@1.5*.3", 12, "entity.phantom.flap@0.9*.4")));
    private static final List<SoundStacks.Layer> BLINK_OUT = SoundStacks.parse("entity.enderman.teleport@1.6*.45"),
            BLINK_IN = SoundStacks.parse("entity.shulker.teleport@1.4*.5+block.amethyst_block.chime@1.5*.7"),
            BOLT_OUT = SoundStacks.parse("entity.creeper.primed@2.0*.25"),
            BOLT_IN = SoundStacks.parse("entity.lightning_bolt.impact@1.5*.55+block.respawn_anchor.deplete@2.0*.35"),
            THRUST_OUT = SoundStacks.parse("entity.blaze.shoot@1.1*.55+item.firecharge.use@1.3*.45"),
            THRUST_IN = SoundStacks.parse("block.fire.extinguish@1.8*.15");
    /** Dec 11: the push-style taps and Star Step, one sound each where they set off. */
    private static final Map<String, List<SoundStacks.Layer>> TAP_OUT = Map.of(
            "recoil", SoundStacks.parse("entity.generic.explode@1.8*.35+block.piston.extend@1.4*.4"),
            "star", SoundStacks.parse("block.amethyst_block.chime@1.6*.8+entity.illusioner.mirror_move@1.5*.4"),
            "vault", SoundStacks.parse("entity.player.attack.knockback@0.8*.5+block.bamboo.break@1.2*.4"),
            "link", SoundStacks.parse("block.chain.place@1.4*.6+entity.allay.item_thrown@1.3*.3"),
            "script_dash", SoundStacks.parse("item.book.page_turn@1.6*.8+entity.player.attack.sweep@1.6*.3"),
            "leap", SoundStacks.parse("entity.ravager.attack@1.4*.35+entity.goat.long_jump@1.0*.6"));

    private static void voice(List<SoundStacks.Layer> layers, Entity owner) {
        if (owner != null && !layers.isEmpty()) SoundStacks.play(layers, owner.position());
    }

    /** A held movement form started ({@code kind} = run, ice, ride, surf, giant, glide) or ended (empty). */
    static void set(int owner, String kind) {
        var level = Minecraft.getInstance().level;
        if (level == null) {
            looks.remove(owner);
            return;
        }
        if (kind == null || kind.isEmpty()) {
            Look old = looks.remove(owner);
            Voice v = old == null ? null : VOICES.get(old.kind);
            if (v != null) voice(v.end, level.getEntity(owner));
            return;
        }
        Look old = looks.get(owner);
        // The server refreshes every 5 s for players who come near: keep the trail of someone already shown.
        if (old != null && old.kind.equals(kind)) return;
        looks.put(owner, new Look(kind, level.getGameTime()));
        Voice v = VOICES.get(kind.startsWith("exceed:") ? "glide" : kind);
        if (v != null) voice(v.start, level.getEntity(owner));
    }

    static String kind(int owner) {
        Look l = looks.get(owner);
        return l == null ? "" : l.kind;
    }

    /** A tap movement form: {@code kind} = blink, bolt or thrust. */
    static void tap(String kind, Vec3 from, Vec3 to, long ageOffset) {
        tap(kind, from, to, ageOffset, -1);
    }

    /** As above, by the mage who moved ({@code owner} entity id, or -1 on the bench). */
    static void tap(String kind, Vec3 from, Vec3 to, long ageOffset, int owner) {
        var level = Minecraft.getInstance().level;
        if (level == null) return;
        if (taps.size() >= 32) taps.remove(0);
        long now = level.getGameTime();
        Tap tap = new Tap(kind, from, to, now - ageOffset, now * 31 + (long) (from.x * 7 + from.z * 13), owner);
        taps.add(tap);
        if (kind.equals("thrust")) thrustStart(tap, ageOffset == 0);
        if (kind.equals("bolt") && (ageOffset == 0 || owner < 0))
            for (int k = 1; k <= 3; k++)
                MagicFx.benchBurst(com.arcaneguilds.magic.client.fx.SchoolFx.LIGHTNING, 0, 3,
                        from.lerp(to, k / 4.0).add(0, 1, 0), new Vec3(0, .4, 0), Math.max(0, owner), tap.seed + k,
                        mine(owner));
        if (ageOffset == 0) {
            var out = TAP_OUT.get(kind);
            if (out != null) {
                SoundStacks.play(out, from);
                return;
            }
            boolean bolt = kind.equals("bolt"), thrust = kind.equals("thrust");
            SoundStacks.play(thrust ? THRUST_OUT : bolt ? BOLT_OUT : BLINK_OUT, from);
            SoundStacks.play(thrust ? THRUST_IN : bolt ? BOLT_IN : BLINK_IN, to);
        }
    }

    static boolean idle() {
        return looks.isEmpty() && taps.isEmpty();
    }

    static void clear() {
        looks.clear();
        taps.clear();
    }

    static void tick() {
        var level = Minecraft.getInstance().level;
        if (level == null) {
            clear();
            return;
        }
        long now = level.getGameTime();
        taps.removeIf(t -> now - t.start > (t.kind.equals("bolt") ? BOLT_TICKS + CRACKLE_TICKS
                : t.kind.equals("thrust") ? THRUST_LIFE : JETS.containsKey(t.kind) ? THRUST_TICKS : BLINK_TICKS));
        landings.keySet().retainAll(taps);
        for (Tap t : taps) if (t.kind.equals("thrust")) thrustTick(t, now - t.start);
        for (Iterator<Map.Entry<Integer, Look>> it = looks.entrySet().iterator(); it.hasNext(); ) {
            var e = it.next();
            Entity owner = level.getEntity(e.getKey());
            Look l = e.getValue();
            if (owner == null || owner.isRemoved()) {
                // Out of sight for a minute: the server's next refresh brings it back.
                if (now - l.since > 1200) it.remove();
                continue;
            }
            double x = owner.getX(), z = owner.getZ();
            double step = Double.isNaN(l.lastX) ? 0 : Math.hypot(x - l.lastX, z - l.lastZ);
            l.lastX = x;
            l.lastZ = z;
            l.speed = l.speed * .6 + step * .4;
            l.marks.removeIf(m -> now - m[3] > PATCH_TICKS);
            double[] tr = l.trail[l.trailHead];
            tr[0] = x;
            tr[1] = owner.getY();
            tr[2] = z;
            tr[3] = yaw(owner, 1);
            l.trailHead = (l.trailHead + 1) % TRAIL;
            l.trailCount = Math.min(TRAIL, l.trailCount + 1);
            feel(l, owner, now, step);
            boolean moving = benchMoving || l.speed > .05;
            if (l.kind.equals("ice") && moving
                    && (Double.isNaN(l.patchX) || Math.hypot(x - l.patchX, z - l.patchZ) > .8)) {
                l.patchX = x;
                l.patchZ = z;
                mark(l, owner, now);
            }
            if (l.kind.equals("giant") && moving && now - l.lastStride >= STRIDE_TICKS) {
                l.lastStride = now;
                mark(l, owner, now);
            }
            if (moving) trailParticles(l, owner, now);
            // Footfalls of the form, only while really moving (the bench's stand-ins stay quiet).
            Voice v = VOICES.get(l.kind);
            if (v != null && l.speed > .05 && now - l.lastStep >= v.every) {
                l.lastStep = now;
                voice(v.step, owner);
            }
        }
    }

    /** Fire Thrust taps stay this long, so the landing can still show after the jet is out. */
    static final int THRUST_LIFE = 30, LAND_TICKS = 10, BURST_TICKS = 10, TURN_TICKS = 6;
    /** Where and when each Fire Thrust landed: x, y, z, tick. */
    private static final Map<Tap, double[]> landings = new HashMap<>();

    /**
     * Step 2.20 (Evan picked all five ideas, Dec 12), the moments each form reacts to, seen on every screen:
     * Wind Ride's sudden lift (a jump or the air jump) throws a burst of wind under the feet; High Speed: Run
     * crackles on sharp turns; Earth Slide grinds cracks into the ground (drawn only) with chips kicked up.
     */
    private static void feel(Look l, Entity owner, long now, double step) {
        double y = owner.getY(), dy = Double.isNaN(l.lastY) ? 0 : y - l.lastY;
        double yaw = yaw(owner, 1), turn = Double.isNaN(l.lastYaw) ? 0 : Math.abs(Mth.wrapDegrees(yaw - l.lastYaw));
        l.lastY = y;
        l.lastYaw = yaw;
        Vec3 feet = owner.position();
        switch (l.kind) {
            case "ride" -> {
                if (dy > .25 && l.lastDy < .12 && now - l.burstAt > 6) {
                    l.burstAt = now;
                    MagicFx.benchBurst(com.arcaneguilds.magic.client.fx.SchoolFx.WIND, 2, 8, feet, new Vec3(0, -1, 0), owner.getId(), now, mine(owner.getId()));
                    SoundStacks.play(AIR_BURST, feet);
                }
            }
            case "run" -> {
                if (turn > 12 && l.speed > .15 && now - l.turnAt > 2) {
                    l.turnAt = now;
                    MagicFx.benchBurst(com.arcaneguilds.magic.client.fx.SchoolFx.LIGHTNING, 0, 3, feet.add(0, .3, 0), new Vec3(0, .3, 0), owner.getId(),
                            now, mine(owner.getId()));
                }
            }
            case "earth_slide" -> {
                if (l.speed > .05 && (Double.isNaN(l.patchX) || Math.hypot(feet.x - l.patchX, feet.z - l.patchZ) > 1.2)) {
                    l.patchX = feet.x;
                    l.patchZ = feet.z;
                    ImpactFx.groundMark(com.arcaneguilds.magic.client.fx.Decals.Mark.CRACK, feet, .6, 0x3B2A1A);
                    MagicFx.benchBurst(com.arcaneguilds.magic.client.fx.SchoolFx.EARTH, 2, 3, feet.add(0, .1, 0), new Vec3(0, 1, 0), owner.getId(), now,
                            mine(owner.getId()));
                }
            }
            default -> {}
        }
        l.lastDy = dy;
    }

    private static final List<SoundStacks.Layer> AIR_BURST = SoundStacks.parse("entity.breeze.wind_burst@1.3*.45"),
            THRUST_LAND = SoundStacks.parse("block.fire.extinguish@1.2*.3+entity.blaze.hurt@1.8*.15");

    private static void mark(Look l, Entity owner, long now) {
        if (l.marks.size() >= MARKS) l.marks.remove(0);
        l.marks.add(new double[] {owner.getX(), owner.getY(), owner.getZ(), now, yaw(owner, 1)});
    }

    // ---- Drawing ----

    private static final FxPose POSE = new FxPose();
    private static final MoveShapes.Frame FR = new MoveShapes.Frame();
    private static final double[] R = new double[3], U = {0, 1, 0}, F = new double[3], A = new double[3],
            B = new double[3], AXIS = new double[3];
    private static final FxMesh SLAB = Primitives.slab(1, 1, 1), BALL = Primitives.sphere(1, 1),
            HEX = Primitives.prism(6, 1), CRYSTAL = Primitives.crystal(1, .35, 5),
            RING = Primitives.ring(1, .06, 28, 5), THIN_RING = Primitives.ring(1, .03, 28, 4),
            WATER_RING = Primitives.ring(1, .14, 28, 6), DISC = Primitives.prism(20, 1),
            STAR4 = Primitives.star(4, .42), STAR5 = Primitives.star(5, .45);

    static void render(FxCanvas canvas, Vec3 camera, float partial) {
        var mc = Minecraft.getInstance();
        var level = mc.level;
        if (level == null || idle()) return;
        double now = level.getGameTime() + partial;
        boolean low = LedgerEffects.low();
        for (var e : looks.entrySet()) {
            Entity owner = level.getEntity(e.getKey());
            if (owner == null || owner.isInvisible()) continue;
            Look l = e.getValue();
            Vec3 feet = owner.getPosition(partial);
            if (!FxBudget.inRange(feet.distanceTo(camera))) continue;
            canvas.light(light(level, feet.add(0, .5, 0)));
            double s = owner instanceof LivingEntity living ? living.getScale() : 1;
            double age = now - l.since;
            double moving = benchMoving ? 1 : Mth.clamp(l.speed / .22, 0, 1);
            frame(owner, feet.subtract(camera), partial, s);
            // A ring opens at the feet as the form starts, in the form's own colour.
            if (age < Impacts.RING_TICKS && !l.kind.equals("glide")) {
                FR.at(0, 0, 0, B);
                Impacts.ring(B[0], B[1], B[2], Impacts.ringRadius(age, 1.4 * s), .25 * s, colour(l.kind),
                        Impacts.ringAlpha(age), canvas.glow());
            }
            switch (l.kind) {
                case "run" -> {
                    afterimages(canvas, l, camera, moving);
                    frame(owner, feet.subtract(camera), partial, s);
                    run(canvas, age, moving, low);
                    if (overWater(level, feet)) runSplash(canvas, age, moving, low);
                    turnCrackle(canvas, l, camera, now);
                }
                case "ice" -> ice(canvas, l, camera, now, age, moving, low);
                case "ride" -> {
                    ride(canvas, age, moving, low);
                    windBurst(canvas, now - l.burstAt);
                }
                case "surf" -> surf(canvas, age, moving, low);
                case "giant" -> giant(canvas, l, camera, now, age, s, low);
                // The bird's wings draw on the body (PlayerFormLayer); here only the feathers it sheds.
                case "glide" -> feathers(canvas, age, moving, low);
                case "earth_slide" -> earthSlide(canvas, age, moving, low);
                case "flight_armor" -> flightArmor(canvas, age, moving, low);
                case "card" -> cardRide(canvas, age, moving, low);
                case "low_gravity" -> lowGravity(canvas, age, low);
                case "meteor" -> meteor(canvas, age, moving, low);
                case "ecriture_wings" -> ecritureWings(canvas, age, moving, low);
                case "dolls" -> dolls(canvas, age, low);
                default -> {
                    if (l.kind.startsWith("exceed:")) feathers(canvas, age, moving, low);
                }
            }
        }
        frame(Vec3.ZERO, 0, 1);
        for (Tap t : taps) {
            if (!FxBudget.inRange(t.to.distanceTo(camera))) continue;
            double age = now - t.start;
            if (t.kind.equals("bolt")) {
                boltGhosts(canvas, t, camera, age);
                bolt(canvas, t, camera, age);
            }
            else if (t.kind.equals("thrust")) thrust(canvas, t, camera, age);
            else if (JETS.containsKey(t.kind)) jet(canvas, t, camera, age, JETS.get(t.kind));
            else if (t.kind.equals("star")) blink(canvas, t, camera, age, Materials.CELESTIAL);
            else blink(canvas, t, camera, age, Materials.TELEPORT);
        }
    }

    private static int colour(String kind) {
        return switch (kind) {
            case "ice" -> Materials.ICE_GLASS.glow();
            case "ride" -> Materials.WIND.lit();
            case "surf" -> Materials.WATER.lit();
            case "giant" -> Materials.TITAN.lit();
            case "earth_slide" -> Materials.EARTH.lit();
            case "flight_armor" -> Materials.STEEL.lit();
            case "card" -> Materials.CARD.lit();
            case "low_gravity" -> Materials.GRAVITY.lit();
            case "meteor" -> Materials.CELESTIAL.lit();
            case "ecriture_wings" -> Materials.RUNE.lit();
            case "dolls" -> Materials.SEITH.lit();
            default -> Materials.HIGH_SPEED.lit();
        };
    }

    /** Feet origin, facing the body's way, scaled with the mage (Giant). */
    /** The mage's size (Giant) for the current frame; the frame's up no longer says it once a glide tilts it. */
    private static double scale = 1;

    private static void frame(Vec3 at, double yawDeg, double s) {
        scale = s;
        double yaw = Math.toRadians(yawDeg);
        F[0] = -Math.sin(yaw) * s;
        F[1] = 0;
        F[2] = Math.cos(yaw) * s;
        R[0] = -Math.cos(yaw) * s;
        R[1] = 0;
        R[2] = -Math.sin(yaw) * s;
        U[0] = 0;
        U[1] = s;
        U[2] = 0;
        FR.set(at.x, at.y, at.z, R, U, F);
    }

    /**
     * Evan (Dec 13): Dark Écriture's wings sat upright above a gliding mage, out in front of the camera. While the
     * mage glides (elytra flight) the game lays the body along the way they look, so the frame does too: its up runs
     * from the feet towards the head along the look, and its front (the chest) faces the ground. Wings on the back
     * then lie over the mage's back like the model's.
     */
    private static void frame(Entity owner, Vec3 at, float partial, double s) {
        frame(at, yaw(owner, partial), s);
        if (!(owner instanceof LivingEntity living) || !living.isFallFlying()) return;
        // Ease in like the game does over the first ten ticks of a glide.
        double k = Math.min(1, (living.getFallFlyingTicks() + partial) * (living.getFallFlyingTicks() + partial) / 100.0);
        Vec3 look = owner.getViewVector(partial);
        double ux = k * look.x / s, uy = (1 - k) + k * look.y / s, uz = k * look.z / s;
        double ul = Math.sqrt(ux * ux + uy * uy + uz * uz);
        U[0] = ux / ul * s;
        U[1] = uy / ul * s;
        U[2] = uz / ul * s;
        // Front = up x right (as when standing), so the chest turns to face the ground.
        double rx = R[0] / s, ry = R[1] / s, rz = R[2] / s, nx = U[0] / s, ny = U[1] / s, nz = U[2] / s;
        F[0] = (ny * rz - nz * ry) * s;
        F[1] = (nz * rx - nx * rz) * s;
        F[2] = (nx * ry - ny * rx) * s;
        FR.set(at.x, at.y, at.z, R, U, F);
    }

    private static double yaw(Entity e, float partial) {
        if (e instanceof LivingEntity l) return Mth.lerp(partial, l.yBodyRotO, l.yBodyRot);
        return e.getYRot();
    }

    /** High Speed: Run, afterimages: fading green copies of the mage where they were a moment ago. */
    private static void afterimages(FxCanvas c, Look l, Vec3 camera, double moving) {
        if (moving < .2 || l.trailCount < 4) return;
        Material m = Materials.HIGH_SPEED;
        double s = scale;
        for (int k = 1; k <= 3; k++) {
            int back = k * 3;
            if (back >= l.trailCount) break;
            double[] p = l.trail[Math.floorMod(l.trailHead - 1 - back, TRAIL)];
            frame(new Vec3(p[0] - camera.x, p[1] - camera.y, p[2] - camera.z), p[3], s);
            float alpha = (float) (.34 * (1 - k / 4.0) * moving);
            // Legs, body and head as soft glow, leaning into the run.
            FR.at(0, .1, 0, A);
            FR.at(0, .75, -.05, B);
            glowSlab(A, B, .34, .2, Materials.argb(alpha * .8f, m.lit()), c);
            FR.at(0, .75, -.05, A);
            FR.at(0, 1.4, .08, B);
            glowSlab(A, B, .48, .26, Materials.argb(alpha, m.lit()), c);
            FR.at(0, 1.62, .12, A);
            POSE.origin(A[0], A[1], A[2]).scale(.22 * s);
            MeshFx.glow(BALL, POSE, Materials.argb(alpha, m.glow()), c.glow());
        }
    }

    /** Wind Ride's lift: a ring of wind bursting out under the feet, with three short gust arcs. */
    private static void windBurst(FxCanvas c, double age) {
        if (age < 0 || age >= BURST_TICKS) return;
        FR.at(0, 0, 0, A);
        Impacts.ring(A[0], A[1], A[2], Impacts.ringRadius(age, 1.3 * scale), .14 * scale, Materials.WIND.glow(),
                Impacts.ringAlpha(age), c.glow());
        float fade = (float) (1 - age / BURST_TICKS);
        for (int k = 0; k < 3; k++) {
            double ang = k * Math.PI * 2 / 3 + age * .2, r = .3 + .07 * age;
            FR.at(Math.cos(ang) * r, -.05 - .03 * age, Math.sin(ang) * r, A);
            FR.at(Math.cos(ang + .9) * r, -.05 - .03 * age, Math.sin(ang + .9) * r, B);
            glowSlab(A, B, .06, .03, Materials.argb(fade * .85f, Materials.WIND.lit()), c);
        }
    }

    /** High Speed: Run's sharp turns: a green crackle from where the mage was a moment ago to their heels. */
    private static void turnCrackle(FxCanvas c, Look l, Vec3 camera, double now) {
        double age = now - l.turnAt;
        if (age < 0 || age >= TURN_TICKS || l.trailCount < 4) return;
        double[] p = l.trail[Math.floorMod(l.trailHead - 4, TRAIL)], q = l.trail[Math.floorMod(l.trailHead - 1, TRAIL)];
        Vec3 a = new Vec3(p[0] - camera.x, p[1] - camera.y + .3, p[2] - camera.z);
        Vec3 d = new Vec3(q[0] - p[0], q[1] - p[1], q[2] - p[2]);
        if (d.lengthSqr() < .01) return;
        Vec3 side = new Vec3(-d.z, 0, d.x).normalize();
        zigzag(c, a, d, side, 5, .18, l.turnAt * 7, 0, 1, (float) (1 - age / TURN_TICKS), Materials.HIGH_SPEED, .5);
    }

    /** Lightning Travel's afterimages (step 2.20): yellow glow copies of the mage left along the bolt. */
    private static void boltGhosts(FxCanvas c, Tap t, Vec3 camera, double age) {
        double life = BOLT_TICKS + CRACKLE_TICKS;
        if (age >= life) return;
        Vec3 d = new Vec3(t.to.x - t.from.x, 0, t.to.z - t.from.z);
        if (d.lengthSqr() < .25) return;
        double yaw = Math.toDegrees(Math.atan2(-d.x, d.z));
        for (int k = 1; k <= 3; k++) {
            double at = k / 4.0;
            float alpha = (float) (.4 * (1 - age / life) * (.5 + .5 * at));
            Vec3 p = t.from.lerp(t.to, at).subtract(camera);
            frame(p, yaw, 1);
            FR.at(0, .1, 0, A);
            FR.at(0, .75, -.05, B);
            glowSlab(A, B, .34, .2, Materials.argb(alpha * .8f, Materials.LIGHTNING.lit()), c);
            FR.at(0, .75, -.05, A);
            FR.at(0, 1.4, .08, B);
            glowSlab(A, B, .48, .26, Materials.argb(alpha, Materials.LIGHTNING.lit()), c);
            FR.at(0, 1.62, .12, A);
            POSE.origin(A[0], A[1], A[2]).scale(.22);
            MeshFx.glow(BALL, POSE, Materials.argb(alpha, Materials.LIGHTNING.glow()), c.glow());
        }
        frame(Vec3.ZERO, 0, 1);
    }

    /** High Speed: Run. */
    private static void run(FxCanvas c, double age, double moving, boolean low) {
        Material m = Materials.HIGH_SPEED;
        // Two thin rings turning at the ankles: the form is up, even standing still.
        for (int k = 0; k < 2; k++) {
            FR.at(0, .12 + k * .22, 0, A);
            double tilt = .18 * Math.sin(age * .15 + k * 2);
            FR.dir(Math.sin(tilt), 1, Math.cos(age * .2 + k) * .15, AXIS);
            ringAt(A, AXIS, .42 + k * .05, Materials.argb(.55f, k == 0 ? m.lit() : m.glow()), c, THIN_RING);
        }
        if (moving < .05) return;
        // Wind streaks that bend and ripple as they stream back off the body (four short pieces each).
        int lines = low ? 5 : 10;
        for (int i = 0; i < lines; i++) {
            double t = frac(age * .11 + MoveShapes.hash(i, 3));
            double h = .2 + 1.45 * MoveShapes.hash(i, 1), x0 = (MoveShapes.hash(i, 2) - .5) * .9;
            double len = (.7 + 1.0 * MoveShapes.hash(i, 4)) * moving;
            double z0 = -.25 - t * 1.6;
            float alpha = (float) ((1 - t) * .8 * moving);
            for (int seg = 0; seg < 4; seg++) {
                double k0 = seg / 4.0, k1 = (seg + 1) / 4.0;
                double w0 = .12 * Math.sin(age * .5 + i + k0 * 5), w1 = .12 * Math.sin(age * .5 + i + k1 * 5);
                FR.at(x0 + w0, h + w0 * .4, z0 - len * k0, A);
                FR.at(x0 + w1, h + w1 * .4, z0 - len * k1, B);
                float fade = (float) (1 - k0 * .6);
                glowSlab(A, B, .08 * fade, .05, Materials.argb(alpha * .7f * fade, m.lit()), c);
                glowSlab(A, B, .028, .028, Materials.argb(alpha * fade, m.glow()), c);
            }
        }
        // Kicks at the heels, and puffs of dust thrown back.
        double kick = frac(age / 6.0);
        FR.at(0, 0, -.35, A);
        Impacts.ring(A[0], A[1], A[2], (.2 + .55 * kick) * scale, .14 * scale, m.lit(),
                (float) ((1 - kick) * .6 * moving), c.glow());
        for (int k = 0; k < (low ? 2 : 4); k++) {
            double t = frac(age / 9.0 + k * .25);
            FR.at((k % 2 == 0 ? .18 : -.18), .08 + .35 * t, -.4 - 1.1 * t, A);
            POSE.origin(A[0], A[1], A[2]).scale((.08 + .2 * t) * scale);
            MeshFx.glow(BALL, POSE, Materials.argb((float) ((1 - t) * .35 * moving), 0xE8F5E9), c.glow());
        }
    }

    /** True when the feet are on (or just over) open water: High Speed: Run is skating it. */
    static boolean overWater(net.minecraft.world.level.Level level, Vec3 feet) {
        var pos = net.minecraft.core.BlockPos.containing(feet.x, feet.y - .25, feet.z);
        return level.getFluidState(pos).is(net.minecraft.tags.FluidTags.WATER);
    }

    /**
     * High Speed: Run across water (Evan, Dec 13): each stride slaps the surface, so splash rings open at the
     * heels, a rooster tail of spray kicks up behind and a foam V spreads out in the wake.
     */
    private static void runSplash(FxCanvas c, double age, double moving, boolean low) {
        Material m = Materials.WATER;
        double s = scale;
        // A splash ring under each footfall, left and right in turn.
        for (int k = 0; k < 2; k++) {
            double t = frac(age / 5.0 + k * .5);
            FR.at(k == 0 ? .16 : -.16, .02, -.15 - .5 * t, A);
            Impacts.ring(A[0], A[1], A[2], (.15 + .45 * t) * s, .1 * s, m.lit(),
                    (float) ((1 - t) * (.35 + .45 * moving)), c.glow());
        }
        if (moving < .05) return;
        // The rooster tail: drops thrown up and back, falling as they go.
        int drops = low ? 5 : 11;
        for (int i = 0; i < drops; i++) {
            double t = frac(age / 12.0 + MoveShapes.hash(i, 7));
            double x = (MoveShapes.hash(i, 8) - .5) * .5;
            double y = .1 + 1.1 * t * (1.4 - t) * (.6 + .5 * MoveShapes.hash(i, 9)) * moving;
            FR.at(x * (1 + t), y, -.4 - 1.8 * t * moving, A);
            POSE.origin(A[0], A[1], A[2]).scale((.05 + .07 * (1 - t)) * s);
            MeshFx.glow(BALL, POSE, Materials.argb((float) ((1 - t) * .8), i % 3 == 0 ? 0xF4FCFF : m.lit()), c.glow());
        }
        // The foam V: two lines of foam spreading out from the heels.
        int foam = low ? 4 : 8;
        for (int side = -1; side <= 1; side += 2) {
            for (int i = 0; i < foam; i++) {
                double t = (i + frac(age / 6.0)) / foam;
                FR.at(side * (.15 + .9 * t), .03, -.3 - 2.2 * t, A);
                POSE.origin(A[0], A[1], A[2]).scale((.09 + .06 * Math.sin(age * .4 + i)) * s);
                MeshFx.glow(BALL, POSE, Materials.argb((float) ((1 - t) * .6 * moving), 0xF4FCFF), c.glow());
            }
        }
    }

    /** Ice-Make: Floor: a hex sheet of ice under the feet, skate grooves carved behind, frost breathing off it. */
    private static void ice(FxCanvas c, Look l, Vec3 camera, double now, double age, double moving, boolean low) {
        Material m = Materials.ICE_GLASS;
        double grow = Math.min(1, age / 5), s = scale;
        // The sheet under the feet: a hex plate, turned with the body.
        FR.at(0, -.05, 0, A);
        hexPlate(A, 1.05 * grow, .07, m, 1f, true, c);
        Impacts.ring(A[0], A[1] + .02, A[2], 1.12 * grow * s, .12 * s, m.glow(), .7f, c.glow());
        // Glints running over the ice.
        int glints = low ? 2 : 4;
        for (int k = 0; k < glints; k++) {
            double t = frac(age / 24 + k * .25 + MoveShapes.hash(k, 20) * .1);
            double a = MoveShapes.hash(k + (long) ((age / 24 + k * .25) + 1) * 7, 21) * Math.PI * 2;
            double r = .2 + .7 * MoveShapes.hash(k, 22);
            FR.at(Math.cos(a) * r * grow, .04, Math.sin(a) * r * grow, B);
            double size = Math.sin(Math.PI * t) * .1 * s;
            if (size < .005) continue;
            POSE.origin(B[0], B[1], B[2]).aim(0, 1, 0).scale(size, size, size * .3).roll(Math.PI / 4);
            MeshFx.glow(SLAB, POSE, Materials.argb((float) (Math.sin(Math.PI * t) * .95), 0xFFFFFF), c.glow());
        }
        // Four frost spikes at the rim.
        for (int k = 0; k < 4; k++) {
            double a = k * Math.PI / 2 + Math.PI / 4 + Math.sin(age * .05) * .05;
            FR.at(Math.cos(a) * .95 * grow, 0, Math.sin(a) * .95 * grow, B);
            FR.dir(Math.cos(a) * .6, 1, Math.sin(a) * .6, AXIS);
            POSE.origin(B[0], B[1], B[2]).aim(AXIS[0], AXIS[1], AXIS[2]).scale(.25 * s, .25 * s, .32 * s * grow);
            cel(CRYSTAL, m, 1f, c);
        }
        // Cold mist curling up off the rim and drifting back as the mage skates.
        int mist = low ? 3 : 6;
        for (int k = 0; k < mist; k++) {
            double t = frac(age / 30 + MoveShapes.hash(k, 23));
            double a = MoveShapes.hash(k, 24) * Math.PI * 2 + t * .8;
            double r = (.75 + .35 * t) * grow;
            FR.at(Math.cos(a) * r, .05 + .4 * t, Math.sin(a) * r - .7 * t * moving, B);
            POSE.origin(B[0], B[1], B[2]).scale((.14 + .3 * t) * s);
            MeshFx.glow(BALL, POSE, Materials.argb((float) (Math.sin(Math.PI * t) * .2), m.glow()), c.glow());
        }
        // Patches left behind melt away, joined by a pair of skate grooves.
        double[] prev = null;
        for (double[] p : l.marks) {
            double t = (now - p[3]) / PATCH_TICKS;
            if (t >= 1) continue;
            float fade = (float) (1 - t);
            A[0] = p[0] - camera.x;
            A[1] = p[1] - camera.y - .05;
            A[2] = p[2] - camera.z;
            hexPlate(A, .75 - .25 * t, .05, m, fade, t < .4, c);
            if (prev != null) {
                double dx = p[0] - prev[0], dz = p[2] - prev[2], len = Math.hypot(dx, dz);
                if (len > .1 && len < 2.5) {
                    double sx = -dz / len * .16 * s, sz = dx / len * .16 * s;
                    for (int side = -1; side <= 1; side += 2) {
                        A[0] = prev[0] + sx * side - camera.x;
                        A[1] = prev[1] - camera.y + .005;
                        A[2] = prev[2] + sz * side - camera.z;
                        B[0] = p[0] + sx * side - camera.x;
                        B[1] = p[1] - camera.y + .005;
                        B[2] = p[2] + sz * side - camera.z;
                        glowSlab(A, B, .045, .012, Materials.argb(fade * .85f, 0xFFFFFF), c);
                    }
                }
            }
            prev = p;
        }
    }

    /** Wind Ride: the mage stands on a turning whirlwind, a funnel of air that widens as it rises. */
    private static void ride(FxCanvas c, double age, double moving, boolean low) {
        Material m = Materials.WIND;
        double spin = age * (.18 + .22 * moving);
        // The funnel: stacked rings, narrow at the feet and wide at the shoulders, each wobbling on its own.
        int rings = low ? 4 : 7;
        for (int k = 0; k < rings; k++) {
            double h = .04 + k * .27;
            double r = .3 + .085 * k + .04 * Math.sin(age * .3 + k * 1.7);
            FR.at(.06 * Math.sin(age * .21 + k), h, .06 * Math.cos(age * .19 + k), A);
            FR.dir(.14 * Math.sin(spin + k * .8), 1, .14 * Math.cos(spin + k * .8), AXIS);
            float a = (float) (.25 + .3 * (1 - k / (double) rings));
            ringAt(A, AXIS, r, Materials.argb(a, k % 2 == 0 ? m.lit() : m.glow()), c, THIN_RING);
        }
        // Strands spiralling up the funnel's wall.
        int strands = low ? 2 : 3, points = 11;
        for (int s = 0; s < strands; s++) {
            double base = s * Math.PI * 2 / strands + spin;
            for (int k = 0; k < points - 1; k++) {
                pointOnStrand(base, k, age, A);
                pointOnStrand(base, k + 1, age, B);
                double edge = Math.sin(Math.PI * (k + .5) / (points - 1));
                glowSlab(A, B, .05, .03, Materials.argb((float) (.7 * edge), k % 3 == 0 ? m.glow() : m.lit()), c);
            }
        }
        // Leaves and dust caught in the wind, whirled up and out.
        int motes = low ? 4 : 9;
        for (int k = 0; k < motes; k++) {
            double t = frac(age * (.018 + .01 * MoveShapes.hash(k, 5)) + MoveShapes.hash(k, 6));
            double a = MoveShapes.hash(k, 7) * Math.PI * 2 + age * .28;
            double r = .35 + .6 * t;
            FR.at(Math.cos(a) * r, .05 + 1.75 * t, Math.sin(a) * r, A);
            FR.dir(-Math.sin(a), .4, Math.cos(a), AXIS);
            POSE.origin(A[0], A[1], A[2]).aim(AXIS[0], AXIS[1], AXIS[2])
                    .scale(.07 * scale, .025 * scale, .1 * scale).roll(age * .3 + k);
            MeshFx.glow(SLAB, POSE, Materials.argb((float) (Math.sin(Math.PI * t) * .85), k % 3 == 0 ? 0xB5D99C : m.glow()),
                    c.glow());
        }
        // A gust pulse under the feet.
        FR.at(0, .04, 0, A);
        double pulse = frac(age / 10.0);
        Impacts.ring(A[0], A[1], A[2], (.3 + .8 * pulse) * scale, .16 * scale, m.glow(), (float) ((1 - pulse) * .5), c.glow());
    }

    private static void pointOnStrand(double base, int k, double age, double[] out) {
        double a = base + k * .45, r = .32 + .055 * k + .05 * Math.sin(k * .9 + age * .1);
        FR.at(Math.cos(a) * r, .05 + k * .17, Math.sin(a) * r, out);
    }

    private static final int WAVE_COLS = 7, WAVE_ROWS = 6;
    private static final double[][][] WAVE = new double[WAVE_COLS][WAVE_ROWS][3];

    /**
     * Water Ride: the mage rides a wave. Behind and under them the water rises in a curl whose lip leans
     * forward over their back, capped with foam; spray flies off the lip and a foam wake fans out behind.
     */
    /** Water Ride's wave: half its width and how tall it stands, in body units (was 1.15 wide, full height). */
    static final double SURF_HALF = .78, SURF_TALL = .72;

    private static void surf(FxCanvas c, double age, double moving, boolean low) {
        Material m = Materials.WATER;
        // Evan (Dec 11): the water should be more condensed, so the wave hugs the mage: about two thirds as wide
        // and tall as before, with the following waves and the wake drawn in close behind.
        double swell = (.35 + .65 * moving) * SURF_TALL; // a small swell standing still, a full wave when riding
        int cols = low ? 5 : WAVE_COLS;
        for (int i = 0; i < cols; i++) {
            double x = -SURF_HALF + 2 * SURF_HALF * i / (cols - 1);
            double edge = Math.max(.15, 1 - Math.pow(Math.abs(x) / (SURF_HALF * 1.09), 2));
            double ripple = .07 * Math.sin(age * .35 + x * 2.6);
            double roll = .15 * Math.sin(age * .22 + x * 1.3);
            for (int j = 0; j < WAVE_ROWS; j++) {
                double t = j / (double) (WAVE_ROWS - 1);
                double z = bez(t, .45, -.25, -.8, -.3) + roll * t * t;
                double y = bez(t, 0, .05, 1.15, 1.35) * swell * edge + ripple * t;
                FR.at(x, Math.max(.02, y), z, WAVE[i][j]);
            }
        }
        for (int i = 0; i < cols - 1; i++) {
            for (int j = 0; j < WAVE_ROWS - 1; j++) {
                // Deeper blue at the foot of the wave, lighter towards the crest; ink only on the lip.
                float a = .62f + .28f * j / (WAVE_ROWS - 1);
                plate(WAVE[i][j], WAVE[i + 1][j], WAVE[i + 1][j + 1], WAVE[i][j + 1], m, a, j == WAVE_ROWS - 2, c);
            }
        }
        // Smaller waves rolling out behind the big one (Evan, Dec 11), each further back, lower and narrower,
        // drifting back and fading as new ones rise.
        if (moving > .05) {
            int minis = low ? 2 : 3;
            for (int w = 0; w < minis; w++) {
                double t = frac(age / 40.0 + w / (double) minis);
                double size = (.5 - .34 * t) * swell;
                float alpha = (float) (Math.sin(Math.PI * Math.min(1, t * 1.15)) * moving);
                miniWave(c, -1.05 - 1.6 * t, size, age + w * 13, alpha, m);
            }
        }
        // Foam along the lip, churning.
        for (int i = 0; i < cols; i++) {
            double[] lip = WAVE[i][WAVE_ROWS - 1];
            double r = (.08 + .05 * (.5 + .5 * Math.sin(age * .6 + i * 1.9))) * scale * swell;
            POSE.origin(lip[0], lip[1], lip[2]).scale(r);
            MeshFx.glow(BALL, POSE, Materials.argb(.85f, 0xF4FCFF), c.glow());
        }
        // Spray flung off the lip.
        int spray = low ? 3 : 7;
        for (int k = 0; k < spray; k++) {
            double t = frac(age / 14.0 + MoveShapes.hash(k, 11));
            double[] lip = WAVE[k % cols][WAVE_ROWS - 1];
            // Thrown up and back off the lip, away from the mage's view.
            FR.dir(0, .9 * t - 1.4 * t * t, -.6 * t, AXIS);
            FR.dir((MoveShapes.hash(k, 12) - .5) * 1.2 * t, 0, 0, B);
            POSE.origin(lip[0] + AXIS[0] + B[0], lip[1] + AXIS[1] + B[1], lip[2] + AXIS[2] + B[2])
                    .scale((.07 * (1 - t) + .02) * scale);
            MeshFx.glow(BALL, POSE, Materials.argb((float) ((1 - t) * .9 * swell), m.glow()), c.glow());
        }
        // Water swirling round the ankles, and ripples spreading from the feet.
        FR.at(0, .1 + .03 * Math.sin(age * .25), 0, A);
        FR.dir(.08 * Math.sin(age * .17), 1, .08 * Math.cos(age * .13), AXIS);
        POSE.origin(A[0], A[1], A[2]).aim(AXIS[0], AXIS[1], AXIS[2]).scale(.4 * scale, .4 * scale, .7 * scale);
        cel(WATER_RING, m, .9f, c);
        FR.at(0, .02, 0, B);
        for (int k = 0; k < 2; k++) {
            double foam = frac(age / 16.0 + k * .5);
            Impacts.ring(B[0], B[1], B[2], (.4 + .55 * foam) * scale, .08 * scale, m.glow(), (float) ((1 - foam) * .55), c.glow());
        }
        if (moving < .05) return;
        // A foam wake fanning out behind, rippling as it trails.
        int segs = low ? 3 : 4;
        for (int side = -1; side <= 1; side += 2) {
            for (int j = 0; j < segs; j++) {
                double w0 = .05 * Math.sin(age * .45 - j), w1 = .05 * Math.sin(age * .45 - j - 1);
                FR.at(side * (.35 + j * .12) + w0, .03, -.4 - j * .24, A);
                FR.at(side * (.35 + (j + 1) * .12) + w1, .03, -.4 - (j + 1) * .24, B);
                float fade = (float) ((1 - j / (double) segs) * moving);
                glowSlab(A, B, .16 * (1 - j / (double) (segs + 2)), .02, Materials.argb(.75f * fade, 0xEAF8FF), c);
            }
        }
    }

    private static final int MINI_COLS = 5, MINI_ROWS = 4;
    private static final double[][][] MINI = new double[MINI_COLS][MINI_ROWS][3];

    /** A small following wave whose foot sits at {@code z}, scaled by {@code size}, with a foam cap. */
    private static void miniWave(FxCanvas c, double z, double size, double age, float alpha, Material m) {
        if (alpha < .03f || size < .05) return;
        double half = .45 + .4 * size;
        for (int i = 0; i < MINI_COLS; i++) {
            double x = -half + 2 * half * i / (MINI_COLS - 1);
            double edge = Math.max(.1, 1 - Math.pow(Math.abs(x) / (half * 1.1), 2));
            double ripple = .05 * Math.sin(age * .4 + x * 3.1);
            for (int j = 0; j < MINI_ROWS; j++) {
                double t = j / (double) (MINI_ROWS - 1);
                double zz = z + bez(t, .45, -.15, -.7, -.3) * size * 1.4;
                double y = bez(t, 0, .05, 1.1, 1.25) * size * edge + ripple * t;
                FR.at(x, Math.max(.02, y), zz, MINI[i][j]);
            }
        }
        for (int i = 0; i < MINI_COLS - 1; i++)
            for (int j = 0; j < MINI_ROWS - 1; j++)
                plate(MINI[i][j], MINI[i + 1][j], MINI[i + 1][j + 1], MINI[i][j + 1], m,
                        alpha * (.55f + .3f * j / (MINI_ROWS - 1)), j == MINI_ROWS - 2 && alpha > .5f, c);
        for (int i = 1; i < MINI_COLS - 1; i++) {
            double[] lip = MINI[i][MINI_ROWS - 1];
            POSE.origin(lip[0], lip[1], lip[2]).scale((.05 + .04 * Math.sin(age * .6 + i * 2.1)) * scale + .03);
            MeshFx.glow(BALL, POSE, Materials.argb(.8f * alpha, 0xF4FCFF), c.glow());
        }
    }

    /** Cubic Bezier between p0 and p3 with handles p1, p2, at t. */
    private static double bez(double t, double p0, double p1, double p2, double p3) {
        double u = 1 - t;
        return u * u * u * p0 + 3 * u * u * t * p1 + 3 * u * t * t * p2 + t * t * t * p3;
    }

    /** Rock cracks under the Giant's strides: dark, with a hot core. Drawn only; the ground is never touched. */
    private static final Material CRACK = new Material("giant_crack", Materials.Tile.EARTH, 0x2E241B, 0x17110C,
            0xFFB347, 1f, 0f);

    /** Titan: Giant. */
    private static void giant(FxCanvas c, Look l, Vec3 camera, double now, double age, double s, boolean low) {
        Material m = Materials.TITAN;
        double pulse = .5 + .5 * Math.sin(age * .15);
        // The rune band round the waist (in body units, so it grows with the Giant).
        FR.at(0, .78, 0, A);
        AXIS[0] = 0;
        AXIS[1] = 1;
        AXIS[2] = 0;
        ringAt(A, AXIS, .48, Materials.argb((float) (.55 + .35 * pulse), m.lit()), c, RING);
        // Four rune plates orbiting the band.
        for (int k = 0; k < 4; k++) {
            double a = k * Math.PI / 2 + age * .05;
            FR.at(Math.cos(a) * .58, .78 + .04 * Math.sin(age * .2 + k), Math.sin(a) * .58, B);
            FR.dir(Math.cos(a), 0, Math.sin(a), AXIS);
            POSE.origin(B[0], B[1], B[2]).aim(AXIS[0], AXIS[1], AXIS[2]).scale(.16 * s, .16 * s, .02 * s).roll(Math.PI / 4);
            MeshFx.glow(SLAB, POSE, Materials.argb((float) (.6 + .3 * pulse), m.glow()), c.glow());
        }
        // A steady glow on the ground under the Giant.
        FR.at(0, 0, 0, B);
        Impacts.ring(B[0], B[1], B[2], .85 * s, .18 * s, m.lit(), .45f, c.glow());
        // Every stride: a shock ring, the ground cracking open around the foot, dust and flying pebbles.
        for (double[] p : l.marks) {
            double t = now - p[3];
            if (t > PATCH_TICKS) continue;
            double x = p[0] - camera.x, y = p[1] - camera.y + .02, z = p[2] - camera.z;
            if (t <= Impacts.RING_TICKS) {
                Impacts.ring(x, y, z, Impacts.ringRadius(t, 1.6 * s), .25 * s, Materials.EARTH.lit(),
                        Impacts.ringAlpha(t) * .8f, c.glow());
            }
            long seed = (long) p[3];
            float fade = (float) (1 - t / PATCH_TICKS);
            double open = Math.min(1, t / 3), heat = Math.max(0, 1 - t / 14);
            int cracks = low ? 3 : 6;
            for (int k = 0; k < cracks; k++) {
                double a = (k + MoveShapes.hash(seed + k, 31) * .6) * Math.PI * 2 / cracks;
                double len = (.6 + .7 * MoveShapes.hash(seed + k, 32)) * s * open;
                double bend = (MoveShapes.hash(seed + k, 33) - .5) * .9;
                A[0] = x;
                A[1] = y;
                A[2] = z;
                B[0] = x + Math.cos(a) * len * .55;
                B[1] = y;
                B[2] = z + Math.sin(a) * len * .55;
                crack(A, B, .09 * s, fade, heat, c);
                A[0] = x + Math.cos(a + bend) * len;
                A[2] = z + Math.sin(a + bend) * len;
                crack(B, A, .055 * s, fade, heat * .7, c);
            }
            if (t < 16) {
                double k1 = t / 16;
                int puffs = low ? 3 : 5;
                for (int k = 0; k < puffs; k++) {
                    double a = (k + MoveShapes.hash(seed + k, 34)) * Math.PI * 2 / puffs;
                    double r = (.35 + 1.0 * k1) * s;
                    POSE.origin(x + Math.cos(a) * r, y + (.15 + .3 * k1) * s, z + Math.sin(a) * r)
                            .scale((.18 + .35 * k1) * s);
                    MeshFx.glow(BALL, POSE, Materials.argb((float) ((1 - k1) * .3), 0xD9C7A8), c.glow());
                }
                if (!low) {
                    for (int k = 0; k < 4; k++) {
                        double a = MoveShapes.hash(seed + k, 35) * Math.PI * 2;
                        double d = (.3 + 1.1 * k1) * s, h = 1.6 * s * k1 * (1 - k1);
                        POSE.origin(x + Math.cos(a) * d, y + h, z + Math.sin(a) * d).aim(Math.cos(a), .5, Math.sin(a))
                                .scale(.08 * s).roll(t * .5 + k);
                        cel(SLAB, Materials.EARTH, 1f, c);
                    }
                }
            }
        }
    }

    private static void crack(double[] a, double[] b, double width, float fade, double heat, FxCanvas c) {
        double dx = b[0] - a[0], dz = b[2] - a[2];
        double len = Math.hypot(dx, dz);
        if (len < .02) return;
        double mx = (a[0] + b[0]) / 2, my = (a[1] + b[1]) / 2, mz = (a[2] + b[2]) / 2;
        POSE.origin(mx, my, mz).aim(dx, 0, dz).scale(width, .015, len);
        cel(SLAB, CRACK, fade, c, false);
        if (heat > .02) {
            POSE.origin(mx, my + .012, mz).aim(dx, 0, dz).scale(width * .4, .015, len * .9);
            MeshFx.glow(SLAB, POSE, Materials.argb((float) (heat * fade), Materials.TITAN.lit()), c.glow());
        }
    }

    private static final FxMesh FEATHER_MESH = Primitives.petal(.28, .1, .02);

    /** Animal Soul: Bird: feathers shed from the wings, fluttering down and drifting back on the wind. */
    private static void feathers(FxCanvas c, double age, double moving, boolean low) {
        double s = scale;
        int n = low ? 2 : 5;
        for (int k = 0; k < n; k++) {
            double t = frac(age / 45 + MoveShapes.hash(k, 61));
            double side = MoveShapes.hash(k, 62) < .5 ? -1 : 1;
            double x = side * (.3 + .7 * MoveShapes.hash(k, 63)) + .25 * Math.sin(age * .12 + k * 2);
            FR.at(x, 1.35 - 1.2 * t, -.35 - (.3 + 1.6 * moving) * t, A);
            double sway = Math.sin(age * .15 + k * 1.7);
            FR.dir(sway * .7, .5, 1, AXIS);
            POSE.origin(A[0], A[1], A[2]).aim(AXIS[0], AXIS[1], AXIS[2]).scale(s).roll(sway * .9 + k);
            cel(FEATHER_MESH, Step218Shapes.FEATHER, (float) Math.min(1, (1 - t) * 2.5), c);
        }
    }

    /** Teleport: Blink: motes are pulled in where the mage stood; ripples and a burst of motes where they land. */
    private static void blink(FxCanvas c, Tap t, Vec3 camera, double age, Material m) {
        boolean low = LedgerEffects.low();
        double u = Math.clamp(age / BLINK_TICKS, 0, 1);
        float fade = (float) (1 - u);
        Vec3 a = t.from.subtract(camera), b = t.to.subtract(camera);
        // Where they stood: a column that folds away into a closing ring, motes spiralling into it.
        double w = .55 * (1 - u);
        if (w > .01) {
            A[0] = a.x;
            A[1] = a.y;
            A[2] = a.z;
            B[0] = a.x;
            B[1] = a.y + 2.0 * (1 - u * .5);
            B[2] = a.z;
            glowSlab(A, B, w, w, Materials.argb(fade * .7f, m.lit()), c);
            glowSlab(A, B, w * .4, w * .4, Materials.argb(fade, m.glow()), c);
        }
        Impacts.ring(a.x, a.y, a.z, .9 * (1 - u) + .05, .15, m.lit(), fade, c.glow());
        int motes = low ? 4 : 9;
        for (int k = 0; k < motes; k++) {
            double ang = k * Math.PI * 2 / motes + age * .45;
            double r = 1.1 * (1 - u) * (1 - u);
            double h = .2 + 1.6 * MoveShapes.hash(t.seed + k, 50) + .4 * u;
            POSE.origin(a.x + Math.cos(ang) * r, a.y + h, a.z + Math.sin(ang) * r).scale(.07 * (1 - .5 * u));
            MeshFx.glow(BALL, POSE, Materials.argb(fade, k % 2 == 0 ? m.glow() : m.lit()), c.glow());
        }
        // Where they land: a column that pops open, then ripples spreading like a stone dropped in still water.
        double pop = Math.min(1, age / 2);
        double w2 = (.2 + .4 * pop) * (1 - u);
        if (w2 > .01) {
            A[0] = b.x;
            A[1] = b.y;
            A[2] = b.z;
            B[0] = b.x;
            B[1] = b.y + 2.2 * pop;
            B[2] = b.z;
            glowSlab(A, B, w2, w2, Materials.argb(fade * .7f, m.lit()), c);
            glowSlab(A, B, w2 * .4, w2 * .4, Materials.argb(fade, m.glow()), c);
        }
        for (int k = 0; k < 3; k++) {
            double ra = age - k * 2.5;
            if (ra < 0) continue;
            Impacts.ring(b.x, b.y + .02, b.z, Impacts.ringRadius(ra, 1.2 + .5 * k), .14 - .03 * k,
                    k == 0 ? m.glow() : m.lit(), Impacts.ringAlpha(ra) * (1 - .25f * k), c.glow());
        }
        // A burst of motes thrown out and up from the landing.
        for (int k = 0; k < motes; k++) {
            double ang = MoveShapes.hash(t.seed + k, 51) * Math.PI * 2;
            double d = 1.3 * Math.sqrt(u), h = .3 + 1.5 * MoveShapes.hash(t.seed + k, 52) * u - .6 * u * u;
            POSE.origin(b.x + Math.cos(ang) * d, b.y + h, b.z + Math.sin(ang) * d).scale(.06 * (1 - u) + .01);
            MeshFx.glow(BALL, POSE, Materials.argb(fade, m.glow()), c.glow());
        }
        // A dotted line between them for the first half.
        if (u < .5) {
            int dots = 7;
            for (int i = 1; i < dots; i++) {
                double k = i / (double) dots;
                Vec3 p = a.lerp(b, k).add(0, 1, 0);
                POSE.origin(p.x, p.y, p.z).aim(b.x - a.x, 0, b.z - a.z).scale(.09).roll(Math.PI / 4);
                MeshFx.glow(SLAB, POSE, Materials.argb((float) (1 - 2 * u), m.glow()), c.glow());
            }
        }
    }

    /**
     * Fire Thrust colours and flame: the same fire as the Fire school's spells (SchoolFx.FIRE, and Fire Blast's
     * outlined flame tint #FF7A1E).
     */
    private static final int FIRE_CORE = 0xFFE08A, FIRE_HOT = 0xFFD087, FIRE_WHITE = 0xFFFBEA, FIRE_LIT = 0xFF7A1E;
    private static final Material THRUST_FLAME = Materials.PURPLE_FLAME.tinted(0xFF000000 | FIRE_LIT);
    private static final FxMesh TONGUE = Primitives.lance(1, .5, 5, .25);
    /** The jet burns at the mage's feet this long, while they fly. */
    static final int JET_TICKS = 10;
    private static final double[] SEAL_UP = {0, 1, 0}, SEAL_FACING = new double[3];

    /** Where Fire Thrust's jet is now: the mage's feet while they fly, else along the path with a small arc. */
    private static Vec3 jetAt(Tap t, double age, float partial) {
        var level = Minecraft.getInstance().level;
        Entity owner = t.owner < 0 || level == null ? null : level.getEntity(t.owner);
        if (owner != null && !owner.isRemoved()) return owner.getPosition(partial);
        double k = Math.clamp(age / JET_TICKS, 0, 1);
        return t.from.lerp(t.to, k).add(0, .6 * Math.sin(Math.PI * k), 0);
    }

    /** The way the jet blows: back the way the mage came and down, unit length. */
    private static Vec3 jetDir(Tap t) {
        Vec3 d = new Vec3(t.to.x - t.from.x, 0, t.to.z - t.from.z);
        if (d.lengthSqr() < 1e-6) return new Vec3(0, -1, 0);
        return d.normalize().scale(-.8).add(0, -.6, 0).normalize();
    }

    /** Fire Thrust sets off: a burst of our flame and ember sprites, and a scorch mark where they pushed off. */
    private static void thrustStart(Tap t, boolean fresh) {
        // Live taps once; the bench (no owner) re-sends its taps each beat, so show them every time.
        if (!fresh && t.owner >= 0) return;
        Vec3 up = new Vec3(0, 1, 0);
        MagicFx.benchBurst(com.arcaneguilds.magic.client.fx.SchoolFx.FIRE, 2, 12, t.from.add(0, .15, 0), up,
                Math.max(0, t.owner), t.seed, mine(t.owner));
        ImpactFx.groundMark(com.arcaneguilds.magic.client.fx.Decals.Mark.SCORCH, t.from, .85, 0x2A1206);
    }

    /** Each tick the jet burns: flame and ember sprites blown back from the feet. */
    private static void thrustTick(Tap t, long age) {
        // Step 2.20: the landing. Embers burst up, a small scorch and a ring where the mage comes down.
        if (age >= 4 && t.owner >= 0 && !landings.containsKey(t)) {
            var level = Minecraft.getInstance().level;
            Entity owner = level == null ? null : level.getEntity(t.owner);
            if (owner != null && owner.onGround()) {
                Vec3 at = owner.position();
                landings.put(t, new double[] {at.x, at.y, at.z, t.start + age});
                MagicFx.benchBurst(com.arcaneguilds.magic.client.fx.SchoolFx.FIRE, 2, 10, at.add(0, .1, 0), new Vec3(0, 1, 0), t.owner, t.seed + 1,
                        mine(t.owner));
                ImpactFx.groundMark(com.arcaneguilds.magic.client.fx.Decals.Mark.SCORCH, at, .6, 0x2A1206);
                SoundStacks.play(THRUST_LAND, at);
            }
        }
        if (age < 0 || age >= JET_TICKS) return;
        Vec3 at = jetAt(t, age, 1), dir = jetDir(t);
        MagicFx.benchBurst(com.arcaneguilds.magic.client.fx.SchoolFx.FIRE, 0, LedgerEffects.low() ? 1 : 3,
                at.add(0, .1, 0), dir, Math.max(0, t.owner), t.seed, mine(t.owner));
    }

    private static boolean mine(int owner) {
        var p = Minecraft.getInstance().player;
        return p != null && p.getId() == owner;
    }

    /**
     * Fire Thrust. Step 2.20 (Evan, Dec 12: "the fire movement needs to look like the other magic in the game"):
     * drawn with the same toolkit as the Fire spells instead of plain glow balls. The Fire seal flashes open on
     * the ground where the mage pushes off, over a scorch mark and a heat ring; a jet of outlined cel flame
     * tongues with a white-hot core burns at their feet as they fly, blowing back and down; our flame and ember
     * sprites stream off it (thrustTick).
     */
    private static void thrust(FxCanvas c, Tap t, Vec3 camera, double age) {
        boolean low = LedgerEffects.low();
        Vec3 a = t.from.subtract(camera);
        Vec3 flat = new Vec3(t.to.x - t.from.x, 0, t.to.z - t.from.z);
        if (flat.lengthSqr() < 1e-6) return;
        Vec3 fwd = flat.normalize();
        // The Fire seal, flat on the ground where they pushed off: snaps open, then fizzles out.
        SEAL_FACING[0] = fwd.x;
        SEAL_FACING[1] = 0;
        SEAL_FACING[2] = fwd.z;
        double sealAge = age < 6 ? age : age - 6;
        Seals.draw(com.arcaneguilds.magic.client.fx.SchoolFx.FIRE, a.x, a.y + .04, a.z, SEAL_UP, SEAL_FACING, .85,
                sealAge, age < 6 ? Seals.Mode.CAST : Seals.Mode.FIZZLE, c.seal(), c.sealGlow());
        Impacts.ring(a.x, a.y + .03, a.z, Impacts.ringRadius(age, 1.3), .12, FIRE_LIT, Impacts.ringAlpha(age), c.glow());
        double[] land = landings.get(t);
        if (land != null) {
            double la = t.start + age - land[3];
            if (la >= 0 && la < LAND_TICKS)
                Impacts.ring(land[0] - camera.x, land[1] - camera.y + .03, land[2] - camera.z, Impacts.ringRadius(la, 1.0),
                        .1, FIRE_CORE, Impacts.ringAlpha(la), c.glow());
        }
        // The jet at the feet, burning out over JET_TICKS.
        if (age >= JET_TICKS) return;
        float partial = (float) (age - Math.floor(age));
        Vec3 feet = jetAt(t, age, partial).subtract(camera), dir = jetDir(t);
        double life = 1 - age / JET_TICKS, swell = Math.min(1, age / 2.0);
        double size = Math.pow(life, .6) * (.6 + .4 * swell);
        // White-hot core where the flame leaves the feet.
        POSE.origin(feet.x, feet.y + .05, feet.z).scale(.22 * size);
        MeshFx.glow(BALL, POSE, Materials.argb((float) life, FIRE_HOT), c.glow());
        POSE.scale(.11 * size);
        MeshFx.glow(BALL, POSE, Materials.argb((float) life, FIRE_WHITE), c.glow());
        POSE.origin(feet.x, feet.y + .05, feet.z).scale(.5 * size);
        MeshFx.glow(BALL, POSE, Materials.argb((float) (.18 * life), FIRE_LIT), c.glow());
        // Outlined flame tongues fanned round the jet, flickering in length.
        Vec3 p1 = dir.cross(new Vec3(0, 1, 0));
        p1 = p1.lengthSqr() < 1e-6 ? new Vec3(1, 0, 0) : p1.normalize();
        Vec3 p2 = dir.cross(p1).normalize();
        int tongues = low ? 3 : 6;
        for (int i = 0; i < tongues; i++) {
            double spin = t.seed * .7 + i * Math.PI * 2 / tongues + age * .5;
            double len = ((i % 2 == 0 ? 1.0 : .7) + .2 * Math.sin(age * 2.7 + i * 1.9 + t.seed)) * size;
            if (len < .05) continue;
            double fan = i % 2 == 0 ? .2 : .32;
            Vec3 off = p1.scale(Math.cos(spin) * fan).add(p2.scale(Math.sin(spin) * fan));
            double ox = off.x, oy = off.y, oz = off.z;
            double ax = dir.x + ox, ay = dir.y + oy, az = dir.z + oz;
            double w = (i % 2 == 0 ? .24 : .17) * Math.max(.4, size);
            POSE.origin(feet.x + ox * .3, feet.y + .05 + oy * .3, feet.z + oz * .3).aim(ax, ay, az).roll(spin)
                    .scale(w, w, len);
            int lit = i == 0 ? FIRE_HOT : i % 2 == 0 ? FIRE_CORE : THRUST_FLAME.lit();
            MeshFx.body(TONGUE, POSE, THRUST_FLAME.tile(), Materials.argb(1, lit),
                    Materials.argb(1, THRUST_FLAME.shade()), c.light(), c.solid());
            MeshFx.outline(TONGUE, POSE, MeshFx.outlineWidth(THRUST_FLAME.outline() * .8f, POSE), Materials.INK, c.ink());
        }
    }

    /** Held forms leave a few of their school's own sprites behind them while they move. */
    private static void trailParticles(Look l, Entity owner, long now) {
        int every;
        com.arcaneguilds.magic.client.fx.SchoolFx school;
        switch (l.kind) {
            case "meteor" -> { every = 2; school = com.arcaneguilds.magic.client.fx.SchoolFx.HEAVENLY_BODY; }
            case "card" -> { every = 5; school = com.arcaneguilds.magic.client.fx.SchoolFx.CARD_MAGIC; }
            case "dolls" -> { every = 5; school = com.arcaneguilds.magic.client.fx.SchoolFx.SEITH_MAGIC; }
            default -> { return; }
        }
        if (now % every != 0) return;
        double yaw = Math.toRadians(yaw(owner, 1));
        Vec3 back = new Vec3(Math.sin(yaw), 0, -Math.cos(yaw));
        Vec3 at = owner.position().add(back.scale(.4)).add(0, l.kind.equals("meteor") ? .5 : 0, 0);
        MagicFx.benchBurst(school, 1, 1, at, back.add(0, .2, 0), owner.getId(), owner.getId() * 31L + 7,
                mine(owner.getId()));
    }

    // ---- Dec 11: the other schools' movement forms (Evan approved all 13) ----

    /** A push-style tap's palette and the accent drawn where it sets off. */
    private record Jet(int core, int lit, int dark, Material mat, String accent) {}

    private static final Map<String, Jet> JETS = Map.ofEntries(
            Map.entry("recoil", new Jet(0xFFF7D6, 0xFFCF7A, 0x5A4A3A, Materials.GUN, "muzzle")),
            Map.entry("vault", new Jet(0xF2F3F4, 0x9B59B6, 0x3D4652, Materials.EDOLAS, "staff")),
            Map.entry("link", new Jet(0xE8FFFF, 0x16A085, 0x0B5345, Materials.SENSORY_TEAL, "chain")),
            Map.entry("script_dash", new Jet(0xFFFFFF, 0x5DADE2, 0x1B2631, Materials.SCRIPT_BLUE, "letters")),
            Map.entry("leap", new Jet(0xFFE8C4, 0xD9A066, 0x6B4A2A, Materials.BEAST_SOUL, "claws")),
            Map.entry("exceed_happy", new Jet(0xE8F8FF, 0x5CA8EE, 0x26548A, Materials.WATER, "wind")),
            Map.entry("exceed_carla", new Jet(0xFFF0F6, 0xE06090, 0x7A2444, Materials.WIND, "ring")),
            Map.entry("exceed_pantherlily", new Jet(0xEFEFEF, 0xA7A9B8, 0x2E303A, Materials.IRON, "slam")),
            Map.entry("exceed_lector", new Jet(0xFFF8E1, 0xF4D03F, 0x7A2838, Materials.CELESTIAL, "flash")),
            Map.entry("exceed_frosch", new Jet(0xE8FFE8, 0x48A848, 0x1A3820, Materials.HIGH_SPEED, "hop")),
            Map.entry("exceed_volt", new Jet(0xFFFBE0, 0xFFE680, 0x9A6A10, Materials.LIGHTNING, "spark")),
            Map.entry("exceed_nox", new Jet(0xF0D8FF, 0x8E44AD, 0x2A1838, Materials.EDOLAS, "mist")));

    /** Recoil Jump, Staff Vault, Link Dash, Solid Script: Dash and Beast Leap: a burst and a trail, each its own. */
    private static void jet(FxCanvas c, Tap t, Vec3 camera, double age, Jet j) {
        boolean low = LedgerEffects.low();
        double u = Math.clamp(age / THRUST_TICKS, 0, 1);
        float fade = (float) (1 - u);
        Vec3 a = t.from.subtract(camera), b = t.to.subtract(camera);
        Vec3 d = new Vec3(b.x - a.x, 0, b.z - a.z);
        if (d.lengthSqr() < 1e-6) return;
        Vec3 dir = d.normalize(), side = new Vec3(-dir.z, 0, dir.x);
        Impacts.ring(a.x, a.y + .03, a.z, Impacts.ringRadius(age, 1.1), .14, j.lit, Impacts.ringAlpha(age), c.glow());
        int puffs = low ? 3 : 7;
        for (int k = 0; k < puffs; k++) {
            double h = MoveShapes.hash(t.seed + k, 71), sd = MoveShapes.hash(t.seed + k, 72) - .5;
            double tt = Math.clamp(u * 1.5 - h * .3, 0, 1);
            if (tt <= 0 || tt >= 1) continue;
            double back = .2 + 1.2 * tt;
            POSE.origin(a.x - dir.x * back + side.x * sd * tt, a.y + .2 + .4 * tt * h, a.z - dir.z * back + side.z * sd * tt)
                    .scale((.12 + .22 * tt) * (1 - .4 * tt));
            MeshFx.glow(BALL, POSE, Materials.argb((float) (1 - tt) * .8f, tt < .3 ? j.core : j.lit), c.glow());
        }
        double head = Math.min(1, u * 2.2), tail = Math.max(0, u * 1.6 - .5), len = d.length();
        int beads = low ? 5 : 10;
        for (int i = 0; i < beads && head - tail > .02; i++) {
            double k = tail + (head - tail) * i / (beads - 1.0);
            double y = a.y + .7 + .6 * Math.sin(Math.PI * k) * Math.min(1, len / 4);
            Vec3 at = new Vec3(a.x + d.x * k, y, a.z + d.z * k);
            switch (j.accent) {
                case "chain" -> {
                    POSE.origin(at.x, at.y, at.z).aim(dir.x, 0, dir.z).scale(.12 * fade).roll(i % 2 == 0 ? 0 : Math.PI / 2);
                    MeshFx.glow(THIN_RING, POSE, Materials.argb(fade, i % 2 == 0 ? j.lit : j.core), c.glow());
                }
                case "letters" -> {
                    if (i % 2 == 1) continue;
                    POSE.origin(at.x, at.y, at.z).aim(dir.x, 0, dir.z).scale(.22 * fade, .3 * fade, .04);
                    cel(SLAB, j.mat, fade * .9f, c);
                }
                default -> {
                    POSE.origin(at.x, at.y, at.z).scale(.1 * fade + .02);
                    MeshFx.glow(BALL, POSE, Materials.argb(fade * .8f, i % 3 == 0 ? j.dark : j.lit), c.glow());
                }
            }
        }
        // Each one's own mark where it set off.
        switch (j.accent) {
            case "muzzle" -> {
                POSE.origin(a.x + dir.x * -.6, a.y + .15, a.z + dir.z * -.6).scale(.45 * fade);
                MeshFx.glow(BALL, POSE, Materials.argb(fade, j.core), c.glow());
            }
            case "staff" -> {
                if (u < .6) {
                    set(A, new Vec3(a.x + dir.x * .3, a.y, a.z + dir.z * .3));
                    set(B, new Vec3(a.x + d.x * .4, a.y + 1.6, a.z + d.z * .4));
                    glowSlab(A, B, .07, .07, Materials.argb(fade, j.lit), c);
                }
            }
            case "claws" -> {
                for (int k = -1; k <= 1; k++) {
                    set(A, a.add(side.scale(k * .25 - .3)).add(0, .02, 0).add(dir.scale(-.2)));
                    set(B, a.add(side.scale(k * .25 + .3)).add(0, .02, 0).add(dir.scale(.7)));
                    glowSlab(A, B, .06, .02, Materials.argb(fade * .9f, k == 0 ? j.core : j.lit), c);
                }
            }
            default -> {}
        }
    }

    /** Earth Slide: riding a slab of rock, pebbles kicked up behind. */
    private static void earthSlide(FxCanvas c, double age, double moving, boolean low) {
        double bob = .03 * Math.sin(age * .3);
        double[] p0 = new double[3], p1 = new double[3], p2 = new double[3], p3 = new double[3];
        // Step 2.20: Earth stays heavy and grounded; the slab grinds cracks into the ground behind it (feel()).
        FR.at(-.55, .08 + bob, -.7, p0);
        FR.at(.55, .08 + bob, -.7, p1);
        FR.at(.6, .14 + bob, .75, p2);
        FR.at(-.6, .14 + bob, .75, p3);
        plate(p0, p1, p2, p3, Materials.EARTH, 1f, true, c);
        FR.at(-.5, .0 + bob, -.65, p0);
        FR.at(.5, .0 + bob, -.65, p1);
        FR.at(.55, .04 + bob, .7, p2);
        FR.at(-.55, .04 + bob, .7, p3);
        plate(p0, p1, p2, p3, Materials.EARTH, .9f, false, c);
        if (moving < .05) return;
        int n = low ? 3 : 6;
        for (int k = 0; k < n; k++) {
            double t = frac(age / 12.0 + MoveShapes.hash(k, 81));
            FR.at((MoveShapes.hash(k, 82) - .5) * 1.1, .1 + .7 * t - .9 * t * t, -.8 - 1.2 * t, A);
            POSE.origin(A[0], A[1], A[2]).scale(.06 * scale).roll(age * .3 + k);
            cel(SLAB, Materials.EARTH, (float) ((1 - t) * moving), c);
        }
    }

    /** Requip: Flight Armor: light steel fins at the ankles and long speed streaks. */
    private static void flightArmor(FxCanvas c, double age, double moving, boolean low) {
        for (int side = -1; side <= 1; side += 2) {
            FR.at(side * .18, .2, -.1, A);
            FR.at(side * .42, .45, -.55, B);
            glowSlab(A, B, .12, .03, Materials.argb(.9f, Materials.STEEL.lit()), c);
        }
        if (moving < .05) return;
        int n = low ? 3 : 6;
        for (int k = 0; k < n; k++) {
            double t = frac(age / 8.0 + k / (double) n);
            double x = (MoveShapes.hash(k, 91) - .5) * 1.2, y = .3 + 1.4 * MoveShapes.hash(k, 92);
            FR.at(x, y, -.3 - 2.2 * t, A);
            FR.at(x, y, -.9 - 2.2 * t, B);
            glowSlab(A, B, .04, .04, Materials.argb((float) ((1 - t) * .7 * moving), 0xF4F7FB), c);
        }
    }

    /**
     * Card Glide: riding a big glowing card that sways, just under the soles. Step 2.20 (Evan, Dec 12): the mage
     * hovers ({@link com.arcaneguilds.magic.TravelModes#hover}), so the card floats clear of the ground with its
     * light pooled on the ground below.
     */
    private static void cardRide(FxCanvas c, double age, double moving, boolean low) {
        double tilt = .06 * Math.sin(age * .2), y = -.07 + .03 * Math.sin(age * .15);
        groundGlow(c, "card", .7, Materials.CARD.glow(), .35f);
        double[] p0 = new double[3], p1 = new double[3], p2 = new double[3], p3 = new double[3];
        FR.at(-.45, y - tilt, -.7, p0);
        FR.at(.45, y + tilt, -.7, p1);
        FR.at(.45, y + tilt, .7, p2);
        FR.at(-.45, y - tilt, .7, p3);
        plate(p0, p1, p2, p3, Materials.CARD, 1f, true, c);
        FR.at(0, y + .02, 0, A);
        POSE.origin(A[0], A[1], A[2]).aim(0, 1, 0).scale(.28 * scale);
        MeshFx.glow(RING, POSE, Materials.argb(.8f, Materials.CARD.glow()), c.glow());
        if (moving < .05 || low) return;
        for (int k = 0; k < 4; k++) {
            double t = frac(age / 16.0 + k * .25);
            FR.at((k % 2 == 0 ? -.5 : .5), y, -.8 - 1.4 * t, A);
            POSE.origin(A[0], A[1], A[2]).scale(.05 * scale);
            MeshFx.glow(BALL, POSE, Materials.argb((float) (1 - t), 0xFFE9A6), c.glow());
        }
    }

    /** Low Gravity: purple rings drifting up around the mage, motes floating loose. */
    private static void lowGravity(FxCanvas c, double age, boolean low) {
        int rings = low ? 2 : 3;
        for (int k = 0; k < rings; k++) {
            double t = frac(age / 40.0 + k / (double) rings);
            FR.at(0, .1 + 2.0 * t, 0, A);
            POSE.origin(A[0], A[1], A[2]).aim(0, 1, 0).scale((.7 - .2 * t) * scale);
            MeshFx.glow(RING, POSE, Materials.argb((float) Math.sin(Math.PI * t) * .7f, Materials.GRAVITY.lit()), c.glow());
        }
        int motes = low ? 4 : 9;
        for (int k = 0; k < motes; k++) {
            double ang = k * 2.4 + age * .03, r = .6 + .3 * MoveShapes.hash(k, 101);
            double h = frac(age / 60.0 + MoveShapes.hash(k, 102)) * 2.2;
            FR.at(Math.cos(ang) * r, h, Math.sin(ang) * r, A);
            POSE.origin(A[0], A[1], A[2]).scale(.05 * scale);
            MeshFx.glow(BALL, POSE, Materials.argb(.8f, Materials.GRAVITY.glow()), c.glow());
        }
    }

    /**
     * Heavenly Body: Meteor. Step 2.20 (Evan, Dec 12: float, don't walk): the mage hovers on a turning star disc
     * (outlined, the school's pale star blue), three small stars orbit the waist, a faint star-shell glows round
     * the body, and a white-blue tail streams back while moving. Starlight pools on the ground below.
     */
    private static void meteor(FxCanvas c, double age, double moving, boolean low) {
        double s = scale;
        groundGlow(c, "meteor", .8, 0xD6EAF8, .4f);
        // The star disc under the soles: an outlined six-point plate with a bright rim, slowly turning.
        FR.at(0, -.06 + .02 * Math.sin(age * .25), 0, A);
        POSE.origin(A[0], A[1], A[2]).aim(0, 1, 0).roll(age * .06).scale(.5 * s, .5 * s, .05 * s);
        cel(HEX, Materials.STAR, 1f, c);
        POSE.origin(A[0], A[1] + .03 * s, A[2]).aim(0, 1, 0).roll(-age * .1).scale(.36 * s);
        MeshFx.glow(STAR5, POSE, Materials.argb(.95f, 0xFFFFFF), c.glow());
        POSE.origin(A[0], A[1] + .02 * s, A[2]).aim(0, 1, 0).scale(.55 * s);
        MeshFx.glow(RING, POSE, Materials.argb(.75f, 0xD6EAF8), c.glow());
        // Three ink-outlined glowing stars orbiting the waist, each with a white-hot core.
        int stars = low ? 2 : 3;
        for (int k = 0; k < stars; k++) {
            double ang = age * .12 + k * Math.PI * 2 / stars;
            FR.at(Math.cos(ang) * .75, .95 + .12 * Math.sin(age * .2 + k * 2), Math.sin(ang) * .75, B);
            POSE.origin(B[0], B[1], B[2]).aim(B[0] - FR.ox, 0, B[2] - FR.oz).roll(age * .3 + k)
                    .scale(.13 * s, .13 * s, .06 * s);
            // Bright, not shaded: a pale-blue glowing star with an ink outline (a cel body read too dark here).
            MeshFx.glow(STAR4, POSE, Materials.argb(1f, 0xD6EAF8), c.glow());
            MeshFx.outline(STAR4, POSE, MeshFx.outlineWidth(Materials.STAR.outline(), POSE), Materials.INK, c.ink());
            POSE.origin(B[0], B[1], B[2]).scale(.07 * s);
            MeshFx.glow(BALL, POSE, Materials.argb(.95f, 0xFFFFFF), c.glow());
        }
        // A faint star-shell round the body.
        FR.at(0, 1.0, 0, A);
        POSE.origin(A[0], A[1], A[2]).scale((.95 + .05 * Math.sin(age * .5)) * s, 1.2 * s, .95 * s);
        MeshFx.glow(BALL, POSE, Materials.argb(.1f + .08f * (float) moving, 0xD6EAF8), c.glow());
        if (moving < .05) return;
        // The tail: star glints shrinking back from the heels, white near the body, blue farther out.
        int n = low ? 4 : 8;
        for (int k = 0; k < n; k++) {
            double t = (k + frac(age * .25)) / n;
            FR.at(.1 * Math.sin(age * .7 + k), .55 - .25 * t, -.5 - 2.4 * t * (.4 + .6 * moving), A);
            double r = (.2 * (1 - t) + .03) * s;
            POSE.origin(A[0], A[1], A[2]).scale(r);
            MeshFx.glow(BALL, POSE, Materials.argb((float) ((1 - t) * .7 * moving), t < .35 ? 0xFFFFFF : 0xAED6F1),
                    c.glow());
        }
    }

    /** Light pooled on the ground under a hovering form: a soft disc and a thin ring. */
    private static void groundGlow(FxCanvas c, String look, double radius, int rgb, float alpha) {
        double h = com.arcaneguilds.magic.TravelModes.hover(look);
        if (h <= 0) return;
        FR.at(0, -h + .03, 0, A);
        double s = scale;
        POSE.origin(A[0], A[1], A[2]).aim(0, 1, 0).scale(radius * s, radius * s, .01 * s);
        MeshFx.glow(DISC, POSE, Materials.argb(alpha * .45f, rgb), c.glow());
        POSE.origin(A[0], A[1], A[2]).aim(0, 1, 0).scale(radius * 1.05 * s);
        MeshFx.glow(THIN_RING, POSE, Materials.argb(alpha, rgb), c.glow());
    }

    /** Dark Écriture: Wings: two wings written in glowing rune strokes behind the shoulders. They only glide. */
    private static void ecritureWings(FxCanvas c, double age, double moving, boolean low) {
        double flap = .12 * Math.sin(age * (.15 + .2 * moving));
        for (int side = -1; side <= 1; side += 2) {
            int strokes = low ? 3 : 5;
            for (int k = 0; k < strokes; k++) {
                double f = k / (double) (strokes - 1);
                FR.at(side * .2, 1.35, -.2, A);
                FR.at(side * (.6 + .7 * (1 - f * .4)), 1.5 + .5 * (1 - f) + flap, -.35 - .25 * f, B);
                glowSlab(A, B, .07 - .03 * f, .02, Materials.argb(.85f, k % 2 == 0 ? Materials.RUNE.lit() : 0x2B0A3D), c);
            }
            // Letters drifting off the wing tips.
            FR.at(side * 1.3, 1.9 + flap, -.5 - .6 * frac(age / 20.0), A);
            POSE.origin(A[0], A[1], A[2]).scale(.07 * scale).roll(age * .2);
            cel(SLAB, Materials.RUNE, .8f, c, false);
        }
    }

    /**
     * Seith: Doll Ride: three small dolls under the soles, carrying the mage. Step 2.20 (Evan, Dec 12): the mage
     * rides above the ground on them, so the dolls float in the gap with a soft green glow below.
     */
    private static void dolls(FxCanvas c, double age, boolean low) {
        groundGlow(c, "dolls", .65, Materials.SEITH.glow(), .35f);
        for (int k = 0; k < 3; k++) {
            double ang = k * Math.PI * 2 / 3 + age * .05;
            FR.at(Math.cos(ang) * .36, -.4 + .04 * Math.sin(age * .3 + k * 2), Math.sin(ang) * .36, A);
            hexPlate(A, .16, .05, Materials.SEITH, 1f, true, c);
            A[1] += .12 * scale;
            POSE.origin(A[0], A[1], A[2]).scale(.11 * scale);
            cel(BALL, Materials.SEITH, 1f, c);
            if (!low) {
                POSE.origin(A[0], A[1] + .1 * scale, A[2]).scale(.035 * scale);
                MeshFx.glow(BALL, POSE, Materials.argb(.9f, Materials.SEITH.glow()), c.glow());
            }
        }
    }

    /** Lightning Travel: the bolt, then sparks crackling over the body where the mage lands. */
    private static void bolt(FxCanvas c, Tap t, Vec3 camera, double age) {
        Material m = Materials.LIGHTNING;
        double u = Math.clamp(age / BOLT_TICKS, 0, 1);
        float fade = (float) (1 - u);
        Vec3 a = t.from.subtract(camera).add(0, 1, 0), b = t.to.subtract(camera).add(0, 1, 0);
        Vec3 d = b.subtract(a);
        double len = d.length();
        if (len > .1 && u < 1) {
            Vec3 side = new Vec3(-d.z, 0, d.x).normalize();
            long flicker = t.seed + (long) (age / 2);
            int n = Math.max(6, (int) (len * 1.2));
            zigzag(c, a, d, side, n, .35, flicker, 0, 1, fade, m, 1);
            // Two branches off the main line.
            for (int br = 0; br < 2; br++) {
                double at = .3 + .4 * MoveShapes.hash(flicker, 40 + br);
                Vec3 start = jitter(a, d, side, n, at, .35, flicker);
                Vec3 dir = d.normalize().scale(len * .18).add(side.scale((br == 0 ? 1 : -1) * len * .12)).add(0, -.4, 0);
                zigzag(c, start, dir, side, 3, .15, flicker + 99 + br, 0, 1, fade * .7f, m, 1);
            }
        }
        Vec3 fa = t.from.subtract(camera), fb = t.to.subtract(camera);
        Impacts.ring(fa.x, fa.y, fa.z, Impacts.ringRadius(age, 1.0), .2, Materials.darken(m.lit(), .6f), Impacts.ringAlpha(age), c.glow());
        Impacts.ring(fb.x, fb.y, fb.z, Impacts.ringRadius(age, 1.6), .25, m.glow(), Impacts.ringAlpha(age), c.glow());
        // Sparks still crackling over the body, flickering to new places every other tick.
        double life = BOLT_TICKS + CRACKLE_TICKS;
        if (age > 1 && age < life) {
            float cf = (float) (1 - age / life);
            long flicker = t.seed * 3 + (long) (age / 2);
            int sparks = LedgerEffects.low() ? 2 : 4;
            for (int k = 0; k < sparks; k++) {
                double ang = MoveShapes.hash(flicker + k, 60) * Math.PI * 2;
                double h = .2 + 1.5 * MoveShapes.hash(flicker + k, 61);
                Vec3 start = fb.add(Math.cos(ang) * .38, h, Math.sin(ang) * .38);
                Vec3 dir = new Vec3(Math.cos(ang + 1.6) * .45, (MoveShapes.hash(flicker + k, 62) - .5) * .7,
                        Math.sin(ang + 1.6) * .45);
                Vec3 side = new Vec3(-dir.z, 0, dir.x).normalize();
                zigzag(c, start, dir, side, 3, .1, flicker + k * 17, 0, 1, cf, m, .35);
            }
        }
    }

    private static void zigzag(FxCanvas c, Vec3 a, Vec3 d, Vec3 side, int n, double amp, long seed, double t0,
                               double t1, float fade, Material m, double width) {
        Vec3 prev = jitter(a, d, side, n, t0, amp, seed);
        for (int i = 1; i <= n; i++) {
            double k = t0 + (t1 - t0) * i / n;
            Vec3 next = jitter(a, d, side, n, k, amp, seed);
            set(A, prev);
            set(B, next);
            glowSlab(A, B, .24 * width, .24 * width, Materials.argb(fade * .6f, m.lit()), c);
            glowSlab(A, B, .08 * width, .08 * width, Materials.argb(fade, 0xFFFFFF), c);
            prev = next;
        }
    }

    /** A point {@code k} along the bolt, pushed sideways and up by a fixed random amount (ends stay put). */
    private static Vec3 jitter(Vec3 a, Vec3 d, Vec3 side, int n, double k, double amp, long seed) {
        int i = (int) Math.round(k * n);
        if (i <= 0 || i >= n) return a.add(d.scale(k));
        double sx = (MoveShapes.hash(seed + i, 7) - .5) * 2 * amp, sy = (MoveShapes.hash(seed + i, 8) - .5) * 2 * amp;
        return a.add(d.scale(k)).add(side.scale(sx)).add(0, sy, 0);
    }

    // ---- Helpers ----

    private static final double[] UNIT_X = {1, 0, 0}, UNIT_Y = {0, 1, 0}, UNIT_Z = {0, 0, 1};
    private static final FxMesh.Plate PLATE = new FxMesh.Plate();

    /** A four-cornered plate through camera-relative corners a-d (the wave's surface). */
    private static void plate(double[] a, double[] b, double[] d, double[] e, Material m, float alpha, boolean outline,
                              FxCanvas c) {
        POSE.origin(0, 0, 0).axes(UNIT_X, UNIT_Y, UNIT_Z).scale(1);
        FxMesh mesh = PLATE.set(a, b, d, e, .05 * scale);
        float al = m.alpha() * alpha;
        MeshFx.body(mesh, POSE, m.tile(), Materials.argb(al, m.lit()), Materials.argb(al, m.shade()), c.light(),
                al < .999f ? c.translucent() : c.solid());
        if (outline) MeshFx.outline(mesh, POSE, MeshFx.outlineWidth(m.outline(), POSE), Materials.INK, c.ink());
    }

    private static void hexPlate(double[] at, double radius, double thick, Material m, float alpha, boolean outline,
                                 FxCanvas c) {
        double s = scale;
        if (radius <= .01) return;
        POSE.origin(at[0], at[1], at[2]).aim(0, 1, 0).scale(radius * s, radius * s, thick * s);
        cel(HEX, m, alpha, c, outline);
    }

    private static void cel(FxMesh mesh, Material m, float alpha, FxCanvas c) {
        cel(mesh, m, alpha, c, true);
    }

    private static void cel(FxMesh mesh, Material m, float alpha, FxCanvas c, boolean outline) {
        float a = m.alpha() * alpha;
        var sink = a < .999f ? c.translucent() : c.solid();
        MeshFx.body(mesh, POSE, m.tile(), Materials.argb(a, m.lit()), Materials.argb(a, m.shade()), c.light(), sink);
        if (outline) MeshFx.outline(mesh, POSE, MeshFx.outlineWidth(m.outline(), POSE), Materials.INK, c.ink());
    }

    private static void ringAt(double[] at, double[] axis, double radius, int argb, FxCanvas c, FxMesh mesh) {
        double s = scale;
        POSE.origin(at[0], at[1], at[2]).aim(axis[0], axis[1], axis[2]).scale(radius * s, radius * s, radius * s);
        MeshFx.glow(mesh, POSE, argb, c.glow());
    }

    private static void glowSlab(double[] a, double[] b, double width, double thick, int argb, FxCanvas c) {
        double dx = b[0] - a[0], dy = b[1] - a[1], dz = b[2] - a[2];
        double len = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (len < 1e-4) return;
        double s = scale;
        POSE.origin((a[0] + b[0]) / 2, (a[1] + b[1]) / 2, (a[2] + b[2]) / 2).aim(dx, dy, dz)
                .scale(width * s, thick * s, len);
        MeshFx.glow(SLAB, POSE, argb, c.glow());
    }

    private static void set(double[] out, Vec3 v) {
        out[0] = v.x;
        out[1] = v.y;
        out[2] = v.z;
    }

    private static double frac(double v) {
        return v - Math.floor(v);
    }

    private static int light(net.minecraft.world.level.Level level, Vec3 world) {
        return FxCanvas.magicLight(net.minecraft.client.renderer.LevelRenderer.getLightColor(
                level, net.minecraft.core.BlockPos.containing(world)));
    }
}
