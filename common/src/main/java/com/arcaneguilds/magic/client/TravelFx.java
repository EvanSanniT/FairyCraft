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
        final List<double[]> marks = new ArrayList<>(); // ice patches and giant strides: x, y, z, time, yaw

        Look(String kind, long since) {
            this.kind = kind;
            this.since = since;
        }
    }

    /** One tap: a blink or a lightning bolt. */
    private record Tap(String kind, Vec3 from, Vec3 to, long start, long seed) {}

    private static final Map<Integer, Look> looks = new HashMap<>();
    private static final List<Tap> taps = new ArrayList<>();
    /** Bench stand-ins never move: draw them as if running. */
    static boolean benchMoving;

    static final int BLINK_TICKS = 10, BOLT_TICKS = 8, PATCH_TICKS = 40, STRIDE_TICKS = 12, MARKS = 12;

    // ---- Sounds: start, while moving (every STEP_EVERY ticks; Giant on each stride), end ----

    private record Voice(List<SoundStacks.Layer> start, List<SoundStacks.Layer> step, int every,
                         List<SoundStacks.Layer> end) {
        Voice(String start, String step, int every, String end) {
            this(SoundStacks.parse(start), SoundStacks.parse(step), every, SoundStacks.parse(end));
        }
    }

    private static final Map<String, Voice> VOICES = Map.of(
            "run", new Voice("entity.breeze.wind_burst@1.7*.45+entity.player.attack.sweep@1.8*.4",
                    "entity.player.attack.sweep@2.0*.12", 7, "entity.breeze.inhale@1.8*.3"),
            "ice", new Voice("block.glass.place@1.4*.6+block.amethyst_cluster.place@1.3*.6",
                    "block.glass.step@1.5*.35+block.powder_snow.step@1.4*.2", 9, "block.glass.break@1.4*.35"),
            "ride", new Voice("entity.breeze.wind_burst@1.2*.55+entity.breeze.inhale@1.3*.3",
                    "entity.phantom.flap@1.8*.15", 10, "entity.breeze.inhale@1.0*.3"),
            "surf", new Voice("entity.player.splash@1.2*.6+ambient.underwater.exit@1.4*.4",
                    "entity.generic.swim@1.3*.3", 8, "entity.generic.splash@1.5*.3"),
            "giant", new Voice("block.respawn_anchor.charge@0.7*.5+entity.ravager.roar@1.3*.35+block.anvil.land@0.6*.3",
                    "entity.ravager.step@0.8*.6+block.stone.break@0.6*.3", STRIDE_TICKS,
                    "block.respawn_anchor.deplete@0.9*.5"),
            "glide", new Voice("entity.phantom.flap@1.2*.7+entity.breeze.wind_burst@1.6*.3",
                    "entity.phantom.flap@1.5*.3", 12, "entity.phantom.flap@0.9*.4"));
    private static final List<SoundStacks.Layer> BLINK_OUT = SoundStacks.parse("entity.enderman.teleport@1.6*.45"),
            BLINK_IN = SoundStacks.parse("entity.shulker.teleport@1.4*.5+block.amethyst_block.chime@1.5*.7"),
            BOLT_OUT = SoundStacks.parse("entity.creeper.primed@2.0*.25"),
            BOLT_IN = SoundStacks.parse("entity.lightning_bolt.impact@1.5*.55+block.respawn_anchor.deplete@2.0*.35");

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
        Voice v = VOICES.get(kind);
        if (v != null) voice(v.start, level.getEntity(owner));
    }

    static String kind(int owner) {
        Look l = looks.get(owner);
        return l == null ? "" : l.kind;
    }

    /** A tap movement form: {@code kind} = blink or bolt. */
    static void tap(String kind, Vec3 from, Vec3 to, long ageOffset) {
        var level = Minecraft.getInstance().level;
        if (level == null) return;
        if (taps.size() >= 32) taps.remove(0);
        long now = level.getGameTime();
        taps.add(new Tap(kind, from, to, now - ageOffset, now * 31 + (long) (from.x * 7 + from.z * 13)));
        if (ageOffset == 0) {
            boolean bolt = kind.equals("bolt");
            SoundStacks.play(bolt ? BOLT_OUT : BLINK_OUT, from);
            SoundStacks.play(bolt ? BOLT_IN : BLINK_IN, to);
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
        taps.removeIf(t -> now - t.start > (t.kind.equals("bolt") ? BOLT_TICKS : BLINK_TICKS));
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
            // Footfalls of the form, only while really moving (the bench's stand-ins stay quiet).
            Voice v = VOICES.get(l.kind);
            if (v != null && l.speed > .05 && now - l.lastStep >= v.every) {
                l.lastStep = now;
                voice(v.step, owner);
            }
        }
    }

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
            WATER_RING = Primitives.ring(1, .14, 28, 6);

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
            if (l.kind.equals("glide")) continue; // the bird's wings draw on the body (PlayerFormLayer)
            Vec3 feet = owner.getPosition(partial);
            if (!FxBudget.inRange(feet.distanceTo(camera))) continue;
            canvas.light(light(level, feet.add(0, .5, 0)));
            double s = owner instanceof LivingEntity living ? living.getScale() : 1;
            double age = now - l.since;
            double moving = benchMoving ? 1 : Mth.clamp(l.speed / .22, 0, 1);
            frame(feet.subtract(camera), yaw(owner, partial), s);
            // A ring opens at the feet as the form starts, in the form's own colour.
            if (age < Impacts.RING_TICKS) {
                FR.at(0, 0, 0, B);
                Impacts.ring(B[0], B[1], B[2], Impacts.ringRadius(age, 1.4 * s), .25 * s, colour(l.kind),
                        Impacts.ringAlpha(age), canvas.glow());
            }
            switch (l.kind) {
                case "run" -> run(canvas, age, moving, low);
                case "ice" -> ice(canvas, l, camera, now, age);
                case "ride" -> ride(canvas, age, moving, low);
                case "surf" -> surf(canvas, age, moving, low);
                case "giant" -> giant(canvas, l, camera, now, age, s);
                default -> {}
            }
        }
        frame(Vec3.ZERO, 0, 1);
        for (Tap t : taps) {
            if (!FxBudget.inRange(t.to.distanceTo(camera))) continue;
            double age = now - t.start;
            if (t.kind.equals("bolt")) bolt(canvas, t, camera, age);
            else blink(canvas, t, camera, age);
        }
    }

    private static int colour(String kind) {
        return switch (kind) {
            case "ice" -> Materials.ICE_GLASS.glow();
            case "ride" -> Materials.WIND.lit();
            case "surf" -> Materials.WATER.lit();
            case "giant" -> Materials.TITAN.lit();
            default -> Materials.HIGH_SPEED.lit();
        };
    }

    /** Feet origin, facing the body's way, scaled with the mage (Giant). */
    private static void frame(Vec3 at, double yawDeg, double s) {
        double yaw = Math.toRadians(yawDeg);
        F[0] = -Math.sin(yaw) * s;
        F[1] = 0;
        F[2] = Math.cos(yaw) * s;
        R[0] = -Math.cos(yaw) * s;
        R[1] = 0;
        R[2] = -Math.sin(yaw) * s;
        U[1] = s;
        FR.set(at.x, at.y, at.z, R, U, F);
    }

    private static double yaw(Entity e, float partial) {
        if (e instanceof LivingEntity l) return Mth.lerp(partial, l.yBodyRotO, l.yBodyRot);
        return e.getYRot();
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
        // Speed lines streaming back off the body.
        int lines = low ? 5 : 10;
        for (int i = 0; i < lines; i++) {
            double t = frac(age * .11 + MoveShapes.hash(i, 3));
            double h = .2 + 1.45 * MoveShapes.hash(i, 1), x = (MoveShapes.hash(i, 2) - .5) * .9;
            double len = (.7 + 1.0 * MoveShapes.hash(i, 4)) * moving;
            double z0 = -.25 - t * 1.6;
            FR.at(x, h, z0, A);
            FR.at(x, h, z0 - len, B);
            float alpha = (float) ((1 - t) * .8 * moving);
            // A green sheath round a white core, so the lines read against a bright sky too.
            glowSlab(A, B, .08, .05, Materials.argb(alpha * .7f, m.lit()), c);
            glowSlab(A, B, .028, .028, Materials.argb(alpha, m.glow()), c);
        }
        // Kicks at the heels.
        double kick = frac(age / 6.0);
        FR.at(0, 0, -.35, A);
        Impacts.ring(A[0], A[1], A[2], (.2 + .55 * kick) * FR.u[1], .14 * FR.u[1], m.lit(),
                (float) ((1 - kick) * .6 * moving), c.glow());
    }

    /** Ice-Make: Floor. */
    private static void ice(FxCanvas c, Look l, Vec3 camera, double now, double age) {
        Material m = Materials.ICE_GLASS;
        double grow = Math.min(1, age / 5);
        // The sheet under the feet: a hex plate, turned with the body.
        FR.at(0, -.05, 0, A);
        hexPlate(A, 1.05 * grow, .07, m, 1f, true, c);
        Impacts.ring(A[0], A[1] + .02, A[2], 1.12 * grow * FR.u[1], .12 * FR.u[1], m.glow(), .7f, c.glow());
        // Four frost spikes at the rim.
        for (int k = 0; k < 4; k++) {
            double a = k * Math.PI / 2 + Math.PI / 4 + Math.sin(age * .05) * .05;
            FR.at(Math.cos(a) * .95 * grow, 0, Math.sin(a) * .95 * grow, B);
            FR.dir(Math.cos(a) * .6, 1, Math.sin(a) * .6, AXIS);
            POSE.origin(B[0], B[1], B[2]).aim(AXIS[0], AXIS[1], AXIS[2]).scale(.25 * FR.u[1], .25 * FR.u[1], .32 * FR.u[1] * grow);
            cel(CRYSTAL, m, 1f, c);
        }
        // Patches left behind melt away.
        for (double[] p : l.marks) {
            double t = (now - p[3]) / PATCH_TICKS;
            if (t >= 1) continue;
            A[0] = p[0] - camera.x;
            A[1] = p[1] - camera.y - .05;
            A[2] = p[2] - camera.z;
            float fade = (float) (1 - t);
            hexPlate(A, .75 - .25 * t, .05, m, fade, t < .4, c);
        }
    }

    /** Wind Ride. */
    private static void ride(FxCanvas c, double age, double moving, boolean low) {
        Material m = Materials.WIND;
        int strands = low ? 2 : 3, points = 11;
        double spin = age * (.18 + .22 * moving);
        for (int s = 0; s < strands; s++) {
            double base = s * Math.PI * 2 / strands + spin;
            for (int k = 0; k < points - 1; k++) {
                pointOnStrand(base, k, age, A);
                pointOnStrand(base, k + 1, age, B);
                double edge = Math.sin(Math.PI * (k + .5) / (points - 1));
                glowSlab(A, B, .05, .03, Materials.argb((float) (.75 * edge), k % 3 == 0 ? m.glow() : m.lit()), c);
            }
        }
        // A turning ring at the feet and a gust pulse under them.
        FR.at(0, .08, 0, A);
        FR.dir(.12 * Math.sin(age * .2), 1, .12 * Math.cos(age * .2), AXIS);
        ringAt(A, AXIS, .72, Materials.argb(.6f, m.lit()), c, RING);
        double pulse = frac(age / 10.0);
        Impacts.ring(A[0], A[1], A[2], (.3 + .8 * pulse) * FR.u[1], .16 * FR.u[1], m.glow(), (float) ((1 - pulse) * .5), c.glow());
    }

    private static void pointOnStrand(double base, int k, double age, double[] out) {
        double a = base + k * .45, r = .55 + .08 * Math.sin(k * .9 + age * .1);
        FR.at(Math.cos(a) * r, .05 + k * .17, Math.sin(a) * r, out);
    }

    /** Water Ride. */
    private static void surf(FxCanvas c, double age, double moving, boolean low) {
        Material m = Materials.WATER;
        // A ring of water at the ankles, bobbing.
        FR.at(0, .12 + .03 * Math.sin(age * .25), 0, A);
        FR.dir(.08 * Math.sin(age * .17), 1, .08 * Math.cos(age * .13), AXIS);
        POSE.origin(A[0], A[1], A[2]).aim(AXIS[0], AXIS[1], AXIS[2]).scale(.58 * FR.u[1], .58 * FR.u[1], .9 * FR.u[1]);
        cel(WATER_RING, m, 1f, c);
        FR.at(0, 0, 0, B);
        double foam = frac(age / 14.0);
        Impacts.ring(B[0], B[1], B[2], (.6 + .5 * foam) * FR.u[1], .12 * FR.u[1], m.glow(), (float) ((1 - foam) * .6), c.glow());
        if (moving < .05) return;
        // A V-shaped wake of droplets behind the feet.
        int drops = low ? 3 : 6;
        for (int side = -1; side <= 1; side += 2) {
            for (int j = 0; j < drops; j++) {
                double wave = .1 * Math.sin(age * .4 + j);
                FR.at(side * (.35 + j * .17), .06 + Math.max(0, wave), -.3 - j * .28, A);
                double r = .09 * (1 - j / (double) (drops + 1)) * moving * FR.u[1];
                POSE.origin(A[0], A[1], A[2]).scale(r);
                cel(BALL, m, 1f, c);
            }
        }
        // Spray arcing off the heels.
        for (int k = 0; k < (low ? 2 : 4); k++) {
            double t = frac(age / 12.0 + k * .25);
            double side = k % 2 == 0 ? .3 : -.3;
            FR.at(side, .15 + 1.1 * t - 1.3 * t * t, -.3 - t * 1.0, A);
            POSE.origin(A[0], A[1], A[2]).scale(.06 * FR.u[1]);
            MeshFx.glow(BALL, POSE, Materials.argb((float) ((1 - t) * .8 * moving), m.glow()), c.glow());
        }
    }

    /** Titan: Giant. */
    private static void giant(FxCanvas c, Look l, Vec3 camera, double now, double age, double s) {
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
        // A ground shock with every stride.
        for (double[] p : l.marks) {
            double t = now - p[3];
            if (t > Impacts.RING_TICKS) continue;
            Impacts.ring(p[0] - camera.x, p[1] - camera.y, p[2] - camera.z, Impacts.ringRadius(t, 1.6 * s), .25 * s,
                    Materials.EARTH.lit(), Impacts.ringAlpha(t) * .8f, c.glow());
        }
    }

    /** Teleport: Blink. */
    private static void blink(FxCanvas c, Tap t, Vec3 camera, double age) {
        Material m = Materials.TELEPORT;
        double u = Math.clamp(age / BLINK_TICKS, 0, 1);
        float fade = (float) (1 - u);
        Vec3 a = t.from.subtract(camera), b = t.to.subtract(camera);
        // Where they stood: a column that folds away into a closing ring.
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
        // Where they land: a column that pops open and an opening ring.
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
        Impacts.ring(b.x, b.y, b.z, Impacts.ringRadius(age, 1.3), .2, m.glow(), Impacts.ringAlpha(age), c.glow());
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

    /** Lightning Travel. */
    private static void bolt(FxCanvas c, Tap t, Vec3 camera, double age) {
        Material m = Materials.LIGHTNING;
        double u = Math.clamp(age / BOLT_TICKS, 0, 1);
        float fade = (float) (1 - u);
        Vec3 a = t.from.subtract(camera).add(0, 1, 0), b = t.to.subtract(camera).add(0, 1, 0);
        Vec3 d = b.subtract(a);
        double len = d.length();
        if (len > .1) {
            Vec3 side = new Vec3(-d.z, 0, d.x).normalize();
            long flicker = t.seed + (long) (age / 2);
            int n = Math.max(6, (int) (len * 1.2));
            zigzag(c, a, d, side, n, .35, flicker, 0, 1, fade, m);
            // Two branches off the main line.
            for (int br = 0; br < 2; br++) {
                double at = .3 + .4 * MoveShapes.hash(flicker, 40 + br);
                Vec3 start = jitter(a, d, side, n, at, .35, flicker);
                Vec3 dir = d.normalize().scale(len * .18).add(side.scale((br == 0 ? 1 : -1) * len * .12)).add(0, -.4, 0);
                zigzag(c, start, dir, side, 3, .15, flicker + 99 + br, 0, 1, fade * .7f, m);
            }
        }
        Vec3 fa = t.from.subtract(camera), fb = t.to.subtract(camera);
        Impacts.ring(fa.x, fa.y, fa.z, Impacts.ringRadius(age, 1.0), .2, Materials.darken(m.lit(), .6f), Impacts.ringAlpha(age), c.glow());
        Impacts.ring(fb.x, fb.y, fb.z, Impacts.ringRadius(age, 1.6), .25, m.glow(), Impacts.ringAlpha(age), c.glow());
    }

    private static void zigzag(FxCanvas c, Vec3 a, Vec3 d, Vec3 side, int n, double amp, long seed, double t0,
                               double t1, float fade, Material m) {
        Vec3 prev = jitter(a, d, side, n, t0, amp, seed);
        for (int i = 1; i <= n; i++) {
            double k = t0 + (t1 - t0) * i / n;
            Vec3 next = jitter(a, d, side, n, k, amp, seed);
            set(A, prev);
            set(B, next);
            glowSlab(A, B, .24, .24, Materials.argb(fade * .6f, m.lit()), c);
            glowSlab(A, B, .08, .08, Materials.argb(fade, 0xFFFFFF), c);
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

    private static void hexPlate(double[] at, double radius, double thick, Material m, float alpha, boolean outline,
                                 FxCanvas c) {
        double s = FR.u[1];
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
        double s = FR.u[1];
        POSE.origin(at[0], at[1], at[2]).aim(axis[0], axis[1], axis[2]).scale(radius * s, radius * s, radius * s);
        MeshFx.glow(mesh, POSE, argb, c.glow());
    }

    private static void glowSlab(double[] a, double[] b, double width, double thick, int argb, FxCanvas c) {
        double dx = b[0] - a[0], dy = b[1] - a[1], dz = b[2] - a[2];
        double len = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (len < 1e-4) return;
        double s = FR.u[1];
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
