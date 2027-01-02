package com.arcaneguilds.magic.client.fx;

import com.arcaneguilds.magic.client.fx.MoveShapes.Frame;
import com.arcaneguilds.magic.client.fx.Step33Shapes.PixelRun;

import java.util.ArrayList;
import java.util.Map;

/**
 * Evan (Jan 1 2027): Fire Dragon spells looked "lackluster ... they need to be more cool looking". Their flames were
 * all one shape in one orange, so nothing stood out. Here are living flames (six frames each, white-hot to dark red to
 * soot) for every Fire Dragon spell, and what goes round each attack: flames bursting off the mage as it starts, fire
 * left burning on the ground, a dragon's head that leads the big ones, and an explosion with sparks where it lands.
 * Packed flames only, as in the Roars (his rule for Slayers).
 */
public final class DragonBlaze {
    private DragonBlaze() {}

    private static final double TAU = Math.PI * 2;
    private static final int WIDE = 24, TALL = 15, SEEDS = 4, FRAMES = 6;
    private static final int[] HOT = {0xE0661A, 0xFF922A, 0xFFBE46, 0xFFE07A, 0xFFF6C8, 0xFFFFFF},
            MID = {0xC22C10, 0xF05014, 0xFF7E1E, 0xFFAE34, 0xFFDE6C, 0xFFFAD2},
            DEEP = {0x84180E, 0xB82812, 0xE04416, 0xFF6A20, 0xFF9838, 0xFFC86C},
            SOOT = {0x1E161A, 0x2A1F22, 0x3A2A2A, 0x4C3430, 0x6E3A26, 0xB0501F};
    private static final PixelRun[][] TONGUES = new PixelRun[SEEDS * FRAMES][], BILLOWS = new PixelRun[SEEDS * FRAMES][];

    static {
        for (int s = 0; s < SEEDS; s++) for (int f = 0; f < FRAMES; f++) {
            TONGUES[s * FRAMES + f] = flame(s, f / (double) FRAMES, false);
            BILLOWS[s * FRAMES + f] = flame(s + SEEDS, f / (double) FRAMES, true);
        }
    }

    /** One frame of a flame running along x: full and hot at the root, torn into wisps towards the tip. */
    private static PixelRun[] flame(int seed, double phase, boolean billow) {
        var runs = new ArrayList<PixelRun>();
        for (int row = 0; row < TALL; row++) {
            int start = 0, last = -1;
            for (int col = 0; col <= WIDE; col++) {
                int tone = -1;
                if (col < WIDE) {
                    double t = (col + .5) / WIDE, y = (row + .5) / TALL * 2 - 1;
                    double girth = billow ? Math.sqrt(Math.max(0, 1 - Math.pow(t * 2 - 1, 2))) * .92
                            : Math.min(1, Math.sqrt(t * 7)) * Math.pow(1 - t, .85) * 1.02;
                    // The noise scrolls from root to tip and wraps after the last frame.
                    double n = noise(t * 4 - phase * 4, y * 2.6 + 9, seed, 4) * .65 + noise(t * 8 - phase * 8, y * 5 + 3, seed + 20, 8) * .35;
                    double heat = girth - Math.abs(y + (noise(t * 4 - phase * 4, .5, seed + 40, 4) - .5) * .7 * t) - (n - .28) * (billow ? .8 : .25 + 1.25 * t);
                    if (heat > .02) tone = Math.clamp((int) (heat * (billow ? 8 : 10 - 3 * t)), 0, 5);
                }
                if (tone != last) {
                    if (last >= 0) runs.add(new PixelRun(start - WIDE / 2, col - WIDE / 2, TALL / 2 - row, last));
                    start = col;
                    last = tone;
                }
            }
        }
        return runs.toArray(PixelRun[]::new);
    }

    private static double noise(double x, double y, int seed, int wrap) {
        int xi = (int) Math.floor(x), yi = (int) Math.floor(y);
        double fx = x - xi, fy = y - yi;
        fx = fx * fx * (3 - 2 * fx);
        fy = fy * fy * (3 - 2 * fy);
        double a = cell(xi, yi, seed, wrap), b = cell(xi + 1, yi, seed, wrap), c = cell(xi, yi + 1, seed, wrap),
                d = cell(xi + 1, yi + 1, seed, wrap);
        return (a + (b - a) * fx) * (1 - fy) + (c + (d - c) * fx) * fy;
    }

    private static double cell(int x, int y, int seed, int wrap) {
        return MoveShapes.hash(Math.floorMod(x, wrap) * 57L + y * 131L, 200 + seed);
    }

    // ---- The flames every Fire Dragon look is made of ("dragon_*" in Step33Shapes) ----

    private static double clock;
    private static int lick;

    /** Before drawing a spell, so each of its flames keeps its own flicker from frame to frame. */
    public static void clock(double age) {
        clock = age;
        lick = 0;
    }

    static boolean knows(String element) { return element.startsWith("dragon_"); }

    /** Draws one flame, in camera space, at the point and along the frame given. */
    static void lick(FxTarget out, Frame along, String element, boolean billow, double size, double aspect, double tilt, float alpha) {
        int n = lick++;
        int[] palette = switch (element) {
            case "dragon_hot" -> HOT;
            case "dragon_deep" -> DEEP;
            case "dragon_soot" -> SOOT;
            // A flame is never one colour all over: some burn white-hot, some have cooled to red.
            default -> n % 4 == 2 ? HOT : n % 7 == 3 ? DEEP : MID;
        };
        int frame = Math.floorMod((int) (clock * .8 + n * 2.3), FRAMES), seed = n % SEEDS;
        Step33Shapes.drawPuff(out.translucent(), along, (billow ? BILLOWS : TONGUES)[seed * FRAMES + frame], palette, 0,
                size * 1.18 * 16 / WIDE, aspect * 1.25, tilt, alpha, MeshFx.FULL_BRIGHT);
    }

    // ---- What goes round an attack ----

    /** The spells the dragon itself rides with, and how large its head is. */
    private static final Map<String, Double> HEADS = Map.ofEntries(
            Map.entry("fire_dragons_iron_fist", .95), Map.entry("crimson_lotus_fire_dragons_fist", 1.45),
            Map.entry("fire_dragons_sword_horn", 1.25), Map.entry("hidden_fire_form_crimson_lotus_phoenix_blade", 1.3),
            Map.entry("crimson_lotus_exploding_flame_blade", 1.3), Map.entry("item_fire_dragon_slayer_firewyrm_pounce", 1.25),
            Map.entry("item_fire_dragon_slayer_flare_fang", 1.35), Map.entry("pool_b_fire_dragons_ember_jaws", 1.5),
            Map.entry("item_fire_dragon_slayer_soot_fang", .95), Map.entry("pool_b_crimson_lotus_caldera_burst", 1.35),
            Map.entry("fire_dragons_flame_elbow", .9), Map.entry("item_fire_dragon_slayer_flamewing_rush", 1.1));

    private static final double[] A = new double[3], B = new double[3], D = new double[3];
    private static final FxPose POSE = new FxPose();
    private static final FxMesh BALL = Primitives.sphere(1, 1), RING = Primitives.ring(1, .09, 26, 4),
            SPARK = Primitives.slab(1, 1, 1);

    private static FxTarget out;
    private static Frame fr;

    /**
     * @param len  how far the spell reaches
     * @param area the radius of a spell over ground round the mage or a spot, else 0
     * @param u    how far the spell is through its time, 0 to 1
     * @param own  true when the mage sees it through their own eyes
     */
    public static void draw(FxTarget target, Frame f, String move, double len, double area, double u, double age, boolean low, boolean own) {
        out = target;
        fr = f;
        clock(age);
        lick = 3; // not the first colours of the look itself
        String id = move.substring(move.indexOf(':') + 1);
        boolean breath = id.contains("roar");
        len = Math.clamp(len, 2, breath ? 16 : 9);
        if (!own) kindle(u, low); // round the mage's own eyes it would only be in the way
        if (area <= 0) {
            double front = .9 + (len - .9) * Math.min(1, u * 2.1);
            groundFire(front, breath ? 2.2 : 0, u, age, low);
            Double head = HEADS.get(id);
            if (head != null && u < .66) head(front, head, u, age, low);
            if (!breath) burst(0, -.1, len, (u - .4) / .6, 1.5, age, low);
        } else burst(0, .2, 0, (u - .15) / .85, Math.clamp(area, 1.5, 5), age, low);
        embers(len, area, u, age, low);
    }

    private static void flow(String e, boolean billow, double x, double y, double z, double size, double stretch,
                             double dx, double dy, double dz, double alpha) {
        if (alpha < .04) return;
        fr.at(x, y, z, A);
        fr.dir(dx, dy, dz, D);
        Step33Shapes.flowPuff(out, e, 0, billow, A[0], A[1], A[2], size, stretch, D[0], D[1], D[2], (float) Math.min(1, alpha));
    }

    private static void glow(FxMesh mesh, double x, double y, double z, double sx, double sy, double sz, double alpha, int rgb) {
        if (alpha < .01) return;
        fr.at(x, y, z, A);
        POSE.origin(A[0], A[1], A[2]).axes(fr.r, fr.u, fr.f).scale(sx, sy, sz);
        MeshFx.glow(mesh, POSE, Swell.light(Materials.argb((float) Math.min(1, alpha), rgb)), out.glow());
    }

    /** The start: fire jumps off the mage in a ring, sweeping back past the shoulders. */
    private static void kindle(double u, boolean low) {
        double k = u / .34;
        if (k >= 1) return;
        int n = low ? 6 : 12;
        for (int i = 0; i < n; i++) {
            double a = i * TAU / n + .3, c = Math.cos(a), s = Math.sin(a), r = .45 + .95 * k;
            flow("dragon_fire", false, c * r, s * r * .8 - .2, .35, .62 * (1.15 - .6 * k), 1.7, c, s * .8 + .25, -.5, 1 - k * k);
        }
        glow(RING, 0, -.15, .55, .5 + 1.3 * k, .5 + 1.3 * k, .5, .8 * (1 - k), 0xFF8A2A);
    }

    /** Fire left burning along the ground the attack passed over. Only when it travels level enough to leave any. */
    private static void groundFire(double front, double spread, double u, double age, boolean low) {
        if (Math.abs(fr.f[1]) > .3) return;
        int n = low ? 5 : 11;
        double fade = Math.min(1, (1 - u) * 3);
        for (int i = 0; i < n; i++) {
            double z = .9 + i * .85;
            if (z > front) break;
            double behind = front - z, side = (MoveShapes.hash(i, 61) - .5) * (.7 + spread * z / 8);
            double high = .55 + .5 * MoveShapes.hash(i, 62) + Math.min(.5, .2 * (front - z));
            flow(i % 3 == 2 ? "dragon_deep" : "dragon_fire", false, side, -1.45 + high * .36, z, high, 1.25,
                    .12 * Math.sin(age * .5 + i), 1, -.15, fade * Math.min(1, behind * 1.6));
        }
    }

    // ---- The dragon's head: a few hundred burning pixels over a modelled skull, so it reads from every side ----

    private static final double CELL = .05, HINGE_Y = -.08, HINGE_Z = -.12;

    /** One burning pixel of the head: where it is, how hot, and whether it opens with the jaw. */
    private record Ember(double x, double y, double z, int tone, int[] palette, boolean jaw) {}

    private static final Ember[] SKULL = skull();

    private static double ball(double x, double y, double z, double cx, double cy, double cz, double rx, double ry, double rz) {
        double a = (x - cx) / rx, b = (y - cy) / ry, c = (z - cz) / rz;
        return (Math.sqrt(a * a + b * b + c * c) - 1) * Math.min(rx, Math.min(ry, rz));
    }

    private static double spike(double x, double y, double z, double x0, double y0, double z0, double x1, double y1, double z1, double r0, double r1) {
        double dx = x1 - x0, dy = y1 - y0, dz = z1 - z0;
        double t = Math.clamp(((x - x0) * dx + (y - y0) * dy + (z - z0) * dz) / (dx * dx + dy * dy + dz * dz), 0, 1);
        return Math.sqrt(Math.pow(x - x0 - dx * t, 2) + Math.pow(y - y0 - dy * t, 2) + Math.pow(z - z0 - dz * t, 2)) - (r0 + (r1 - r0) * t);
    }

    /** Distance to one layer of the head at a point: 0 skull and snout, 1 horns and spines, 2 upper teeth, 3 jaw, 4 lower teeth. */
    private static double layer(int which, double x, double y, double z) {
        x = Math.abs(x);
        return switch (which) {
            case 0 -> Math.min(Math.min(ball(x, y, z, 0, .1, -.18, .35, .32, .42), ball(x, y, z, 0, .05, .42, .21 - .05 * z, .15, .5)),
                    Math.min(ball(x, y, z, .1, .17, .78, .08, .07, .1), ball(x, y, z, .2, .32, .1, .1, .07, .26)));
            case 1 -> Math.min(Math.min(spike(x, y, z, .2, .36, -.25, .42, .68, -.8, .1, .07), spike(x, y, z, .42, .68, -.8, .36, 1.02, -1.25, .07, .02)),
                    Math.min(spike(x, y, z, .31, .0, -.2, .66, .06, -.75, .08, .02), Math.min(spike(x, y, z, .28, -.16, -.25, .5, -.3, -.7, .07, .02),
                            spike(x, y, z, 0, .4, -.3, 0, .66, -.75, .07, .02))));
            case 2 -> Math.min(spike(x, y, z, .13, -.05, .74, .13, -.24, .76, .05, .015),
                    Math.min(spike(x, y, z, .16, -.05, .5, .16, -.18, .5, .045, .015), spike(x, y, z, .17, -.04, .26, .17, -.15, .26, .045, .015)));
            case 3 -> ball(x, y, z, 0, -.17, .32, .19, .08, .47);
            default -> Math.min(spike(x, y, z, .11, -.13, .66, .11, .03, .68, .045, .015), spike(x, y, z, .14, -.12, .4, .14, .0, .4, .04, .015));
        };
    }

    private static Ember[] skull() {
        var all = new ArrayList<Ember>();
        for (int which = 0; which < 5; which++)
            for (double x = -.744; x <= .745; x += CELL) for (double y = -.434; y <= 1.1; y += CELL) for (double z = -1.33; z <= 1; z += CELL) {
                double d = layer(which, x, y, z);
                if (d > 0 || d < -CELL * 1.05) continue; // the skin only
                int[] palette = which == 0 || which == 3 ? MID : HOT;
                double side = Math.abs(x), lit = (layer(which, x, y - .05, z) - layer(which, x, y + .05, z)) * -6;
                int tone = which == 2 || which == 4 ? 5 : which == 1 ? Math.clamp((int) Math.round(4.2 + 3.4 * (z + .2)), 0, 4) : Math.clamp((int) Math.round(1.3 + 1.5 * lit + .7 * z + (MoveShapes.hash((long) (x * 977) + (long) (z * 3331), 97) - .5)), 0, 4);
                if (which == 0) {
                    // A narrow slit that slants down to the snout, in the shadow of the brow.
                    double slant = Math.abs(y - .19 + (z - .18) * .35), long1 = Math.abs(z - .17);
                    if (side > .13 && slant < .034 && long1 < .11) { palette = HOT; tone = 5; }
                    else if (side > .12 && slant < .085 && long1 < .2) { palette = DEEP; tone = 0; }
                    else if (z > .78 && side > .06 && side < .15 && y > .1 && y < .18) { palette = DEEP; tone = 0; }
                    else if (y < -.04 && z > -.05) { palette = HOT; tone = 4; } // the throat glows
                }
                if (which == 3 && y > -.14) { palette = HOT; tone = 4; }
                all.add(new Ember(x, y, z, tone, palette, which >= 3));
            }
        return all.toArray(Ember[]::new);
    }

    /** A dragon's head of flame, jaws opening, its body streaming back to the mage. {@code s}: its size, 1 is two blocks long. */
    private static void head(double z, double s, double u, double age, boolean low) {
        double a = Math.min(1, u * 9) * Math.clamp((.66 - u) * 8, 0, 1), jaw = .22 + .5 * Math.abs(Math.sin(u * 7));
        if (a < .05) return;
        // The body: coils of fire that swing wider towards the mage, and a mane thrown back from the skull.
        int n = low ? 3 : 8;
        for (int i = n; i >= 1; i--) {
            double back = .5 * s + i * .5 * s;
            if (z - back < .5) continue;
            flow(i % 3 == 0 ? "dragon_deep" : "dragon_fire", false, Math.sin(age * .7 - i * .9) * .07 * i * s, Math.cos(age * .6 - i) * .05 * i * s,
                    z - back, s * (.95 - .06 * i), 1.5, 0, .08, -1, a);
        }
        for (int i = 0; i < (low ? 4 : 9); i++) {
            double t = i / 8.0 * Math.PI * 1.3 - .46, c = Math.cos(t), v = Math.sin(t);
            flow("dragon_fire", false, c * .3 * s, (.08 + v * .28) * s, z - .55 * s, .55 * s, 1.8, c * .5, .4 * v, -1, a);
        }
        fr.at(0, 0, z, CENTER);
        skull(out.translucent(), fr, CENTER, Swell.place(CENTER) * s, jaw, (float) a * Swell.fade(), age, MID, HOT, DEEP, low);
        glow(BALL, 0, -.05 * s, z + .2 * s, .2 * s, .16 * s, .4 * s, .4 * a, 0xFFF0A0);
        for (int e = -1; e <= 1; e += 2) glow(BALL, e * .3 * s, .19 * s, z + .18 * s, .05 * s, .06 * s, .12 * s, a * .35, 0xFFE060);
    }

    private static final double[] CENTER = new double[3];

    /** The head itself, {@code k} blocks to a unit, at a point in camera space; also used by the Slayers' forms, in their own colours. */
    static void skull(MeshFx.Sink sink, Frame fr, double[] at, double k, double jaw, float alpha, double age, int[] mid, int[] hot, int[] deep, boolean low) {
        double half = CELL * .62 * k, cos = Math.cos(jaw), sin = Math.sin(jaw);
        for (int i = 0; i < SKULL.length; i++) {
            var e = SKULL[i];
            if (low && i % 2 == 1) continue;
            double y = e.y, ez = e.z;
            if (e.jaw) {
                double dy = y - HINGE_Y, dz = ez - HINGE_Z;
                y = HINGE_Y + dy * cos - dz * sin;
                ez = HINGE_Z + dy * sin + dz * cos;
            }
            // Heat runs back over it, and the edges of the horns and spines flicker away.
            double wave = Math.sin(ez * 9 + age * 1.1 + e.x * 5) + Math.sin(e.y * 13 - age * .8);
            if (e.z < -.5 && MoveShapes.hash(i + 977L * (int) (age * .6), 90) < (-.5 - e.z) * .55) continue;
            int tone = e.tone == 5 ? 5 : Math.clamp(e.tone + (wave > 1.1 ? 1 : wave < -1.2 ? -1 : 0), 0, 5);
            double x = e.x * k;
            y *= k;
            ez *= k;
            int[] palette = e.palette == HOT ? hot : e.palette == DEEP ? deep : mid;
            pixel(sink, at[0] + fr.r[0] * x + fr.u[0] * y + fr.f[0] * ez, at[1] + fr.r[1] * x + fr.u[1] * y + fr.f[1] * ez,
                    at[2] + fr.r[2] * x + fr.u[2] * y + fr.f[2] * ez, half, Materials.argb(alpha, palette[tone]));
        }
    }

    /** A square that faces the camera. */
    static void pixel(MeshFx.Sink sink, double x, double y, double z, double half, int argb) {
        double flat = Math.hypot(x, z), far = Math.hypot(flat, y);
        if (far < .3) return;
        double rx = flat > 1e-5 ? -z / flat : 1, rz = flat > 1e-5 ? x / flat : 0;
        double ux = -y * rz / far, uy = (x * rz - z * rx) / far, uz = y * rx / far;
        rx *= half * 2;
        rz *= half * 2;
        ux *= half * 2;
        uy *= half * 2;
        uz *= half * 2;
        Step33Shapes.quad(sink, x - (rx + ux) / 2, y - uy / 2, z - (rz + uz) / 2, rx, 0, rz, ux, uy, uz, argb, MeshFx.FULL_BRIGHT);
    }

    /** Where it lands: a flash, long tongues thrown out all round, a ring of fire along the ground and soot rising after. */
    private static void burst(double x, double y, double z, double k, double r, double age, boolean low) {
        if (k <= 0 || k >= 1) return;
        double open = 1 - (1 - k) * (1 - k), left = 1 - k;
        glow(BALL, x, y, z, r * (.35 + .5 * open), r * (.35 + .5 * open), r * (.35 + .5 * open), .55 * left * left, 0xFFE9A8);
        int n = low ? 7 : 15;
        for (int i = 0; i < n; i++) {
            double a = i * 2.39996, up = 1 - 2 * (i + .5) / n, c = Math.sqrt(1 - up * up);
            double dx = Math.cos(a) * c, dy = up * .8 + .2, dz = Math.sin(a) * c, d = r * (.25 + .75 * open);
            flow("dragon_fire", i % 3 == 0, x + dx * d, y + dy * d, z + dz * d, r * (.62 - .34 * k), 1.75, dx, dy, dz, Math.min(1, left * 2.2));
        }
        boolean floor = Math.abs(fr.f[1]) < .3;
        double ground = z == 0 ? -.25 : -1.4;
        if (floor) {
            int m = low ? 6 : 14;
            for (int i = 0; i < m; i++) {
                double a = i * TAU / m + .2, d = r * (.35 + .95 * open);
                flow(i % 3 == 0 ? "dragon_deep" : "dragon_fire", false, x + Math.cos(a) * d, ground + .22, z + Math.sin(a) * d,
                        .72 * (1.1 - .6 * k), 1.35, Math.cos(a) * .5, 1, Math.sin(a) * .5, Math.min(1, left * 2));
            }
        }
        if (!low) for (int i = 0; i < 6; i++) {
            double a = i * 2.1 + .5, d = r * .45 * open;
            flow("dragon_soot", true, x + Math.cos(a) * d, y + r * (.2 + 1.1 * k) + .1 * i, z + Math.sin(a) * d, r * (.35 + .35 * k), 1.1,
                    .2 * Math.cos(a), 1, 0, Math.min(1, k * 3) * left * .8);
        }
        int sparks = low ? 6 : 18;
        for (int i = 0; i < sparks; i++) { // streaks of white-hot metal-bright sparks
            double a = i * 2.39996 + 1, up = MoveShapes.hash(i, 71) * 1.3 - .3, c = Math.sqrt(Math.max(.1, 1 - up * up)), v = .7 + .8 * MoveShapes.hash(i, 72);
            double dx = Math.cos(a) * c, dz = Math.sin(a) * c, d = r * (.4 + 1.5 * open * v);
            spark(x + dx * d, y + up * d - .9 * k * k, z + dz * d, dx, up - .8 * k, dz, .34 * left + .06, left);
        }
    }

    private static void spark(double x, double y, double z, double dx, double dy, double dz, double size, double alpha) {
        fr.at(x, y, z, A);
        fr.dir(dx, dy, dz, D);
        double l = Math.sqrt(D[0] * D[0] + D[1] * D[1] + D[2] * D[2]);
        if (l < 1e-4) return;
        POSE.origin(A[0], A[1], A[2]).aim(D[0] / l, D[1] / l, D[2] / l).scale(.035, .035, size);
        MeshFx.glow(SPARK, POSE, Materials.argb((float) Math.clamp(alpha, 0, 1), 0xFFE08A), out.glow());
    }

    /** Embers that drift up out of the whole spell and wink out. */
    private static void embers(double len, double area, double u, double age, boolean low) {
        int n = low ? 6 : 22;
        for (int i = 0; i < n; i++) {
            double t = (age * .06 + MoveShapes.hash(i, 81)) % 1, h1 = MoveShapes.hash(i, 82), h2 = MoveShapes.hash(i, 83);
            double z = area > 0 ? (h1 - .5) * 2 * area : .6 + h1 * len * Math.min(1, u * 2);
            double x = (h2 - .5) * (area > 0 ? 2 * area : 1.6) + .15 * Math.sin(age * .4 + i);
            fr.at(x, -.9 + 2.4 * t, z, A);
            POSE.origin(A[0], A[1], A[2]).aim(0, 1, 0).scale(.045 * (1.3 - t));
            MeshFx.glow(SPARK, POSE, Materials.argb((float) (Math.sin(Math.PI * t) * Math.min(1, (1 - u) * 4)), i % 3 == 0 ? 0xFFF0B0 : 0xFF8A30), out.glow());
        }
    }
}
