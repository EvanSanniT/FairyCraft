package com.arcaneguilds.magic.client.fx;

import com.arcaneguilds.magic.client.fx.MoveShapes.Frame;
import net.minecraft.world.phys.Vec3;

/** Particle-first mixed-element Slayer auras, start-up bursts and action effects. */
public final class Step38Shapes {
    private static final double TAU = 2 * Math.PI;
    private static final int GOLD = 0xFFDE51, HOT = 0xFFF4A1, FLAME_CORE = 0xFFAE3D, FLAME_EDGE = 0xFF5A1F;
    private static final int WHITE = 0xFFFDF4, TWILIGHT = 0xC39BFF, IRON_EYE = 0xC7B6E8;
    public static final double ERUPT_TICKS = 32;
    private static final FxPose POSE = new FxPose();
    private static final FxMesh EYE = Primitives.slab(1, 1, 1);
    private static final double[] A = new double[3], B = new double[3], D = new double[3];
    private static double erupt = 1e9;
    private Step38Shapes() {}

    /** Sets ticks elapsed since the active dual mode started erupting (negative or > ERUPT_TICKS = settled). */
    public static void motion(double eruptAge) {
        erupt = eruptAge;
    }

    /** True while a dual mode's start-up burst window is active. */
    public static boolean burstActive(double eruptAge) {
        return eruptAge >= 0 && eruptAge <= ERUPT_TICKS;
    }

    /** Returns the two Roar particle element names for a dual mode, or null for non-dual presets. */
    public static String[] pair(String preset) {
        return switch (preset) {
            case "arcaneguilds:lightning_flame_mode" -> new String[] {"fire", "lightning"};
            case "arcaneguilds:iron_shadow_mode" -> new String[] {"iron", "dark"};
            case "arcaneguilds:white_shadow_mode" -> new String[] {"white", "dark"};
            default -> null;
        };
    }

    /** Returns false for presets that belong to another step. */
    public static boolean draw(FxCanvas c, Frame f, float[] limbs, String preset, double age, boolean low) {
        switch (preset) {
            case "arcaneguilds:lightning_flame_mode" -> {
                if (burstActive(erupt)) burstLightningFlame(c, f, erupt, low);
                for (int i = 0; i < (low ? 2 : 4); i++) {
                    double orbit = age * .16 + i * Math.PI / 2;
                    double x = Math.cos(orbit), z = Math.sin(orbit);
                    f.at(.43 * x, .38 + i * .34, .37 * z, A);
                    f.at(.68 * Math.cos(orbit + .85), .84 + i * .34, .50 * Math.sin(orbit + .85), B);
                    boolean flameAccent = i % 2 == 1;
                    Trails.layeredBeam(A[0], A[1], A[2], B[0], B[1], B[2], flameAccent ? .04 : .048,
                            flameAccent ? FLAME_CORE : HOT, flameAccent ? FLAME_EDGE : GOLD, true,
                            (long) (age / (low ? 7 : 3)) + i * 17L, 4, c.glow());
                }
                // Flame tongues streaming off both shoulders (particles first, no solid meshes).
                if (!low) {
                    for (int side = -1; side <= 1; side += 2) {
                        double sway = Math.sin(age * .25 + side) * .08;
                        f.at(side * .38, 1.32, -.12, A);
                        Step33Shapes.flowPuff(c, side < 0 ? "fire" : "lightning", 0, false,
                                A[0], A[1], A[2], .34, 1.7, side * .25 + sway, 1, -.3, .9f);
                    }
                }
                eyes(c, f, limbs, GOLD, GOLD);
            }
            case "arcaneguilds:iron_shadow_mode" -> {
                if (burstActive(erupt)) burstIronShadow(c, f, erupt, low);
                // Particle-first gauntlets: dense iron flakes wrapped in dark shadow along both arms and shoulders.
                int steps = low ? 2 : 4;
                for (int side = -1; side <= 1; side += 2) {
                    int arm = side < 0 ? MoveShapes.LEFT_ARM : MoveShapes.RIGHT_ARM;
                    for (int row = 0; row < steps; row++) {
                        double u = row / (double) Math.max(1, steps - 1);
                        limb(f, limbs, arm, .35 * side, 1.0 + u * 8.2, -.4, A);
                        String elem = (row + (side < 0 ? 0 : 1)) % 2 == 0 ? "iron" : "dark";
                        Step33Shapes.flowPuff(c, elem, 0, row == steps - 1, A[0], A[1], A[2],
                                .26 + .05 * Math.sin(age * .22 + row + side), 1.35, side * .15, .55, -.25, .92f);
                    }
                    // Heavy creeping shadow plumes off the shoulders.
                    f.at(side * .42, 1.25, -.18, A);
                    Step33Shapes.risingPuff(c, side < 0 ? "dark" : "iron", true, A[0], A[1], A[2],
                            .34 + .06 * Math.sin(age * .15 + side), Math.PI + side * .25, .86f);
                }
                eyes(c, f, limbs, IRON_EYE, IRON_EYE);
            }
            case "arcaneguilds:white_shadow_mode" -> {
                if (burstActive(erupt)) burstWhiteShadow(c, f, erupt, low);
                // Opposing light-and-shadow wing arcs built purely from pixel puffs.
                int segs = low ? 3 : 6;
                for (int side = -1; side <= 1; side += 2) {
                    String elem = side < 0 ? "white" : "dark";
                    for (int i = 0; i < segs; i++) {
                        double t = i / (double) Math.max(1, segs - 1);
                        double lift = Math.sin(age * .12 + side) * .06;
                        double x = side * (.34 + .72 * t);
                        double y = 1.08 + .58 * Math.sin(t * Math.PI * .85) + lift;
                        double z = -.24 - .22 * t;
                        f.at(x, y, z, A);
                        f.dir(side * .85, .38 - .35 * t, -.25, D);
                        Step33Shapes.flowPuff(c, elem, 0, i % 2 == 0, A[0], A[1], A[2],
                                .28 + .1 * (1 - Math.abs(t - .5)), 1.55, D[0], D[1], D[2], .92f);
                    }
                }
                // Split duality eyes: pearl-white left, twilight-violet right.
                eyes(c, f, limbs, WHITE, TWILIGHT);
            }
            default -> { return false; }
        }
        return true;
    }

    private static void burstLightningFlame(FxCanvas c, Frame f, double e, boolean low) {
        double rise = 1 - Math.pow(1 - Math.min(1, e / 6), 3);
        float fade = (float) Math.clamp(e < 16 ? 1 : 1 - (e - 16) / 16, 0, 1);
        int n = low ? 6 : 12;
        for (int i = 0; i < n; i++) {
            double a = TAU * i / n + e * .18;
            double r = .42 + .18 * hash(i, 91) + .05 * e;
            f.at(Math.cos(a) * r, .15 + (1.6 + 1.1 * hash(i, 92)) * rise * (i % 3 + 1) / 3.0, Math.sin(a) * r, A);
            Step33Shapes.flowPuff(c, i % 2 == 0 ? "fire" : "lightning", 0, i % 3 == 0, A[0], A[1], A[2],
                    .42 + .14 * rise, 1.85, Math.cos(a) * .25, 1, Math.sin(a) * .25, fade * .95f);
        }
        // Expanding spark-and-flame ground ring + snapping arcs.
        double ringR = .5 + 2.8 * Math.min(1, e / 18);
        int ringN = low ? 4 : 8;
        for (int i = 0; i < ringN; i++) {
            double a = TAU * i / ringN + e * .08;
            f.at(Math.cos(a) * ringR, .14, Math.sin(a) * ringR, A);
            Step33Shapes.flowPuff(c, i % 2 == 0 ? "lightning" : "fire", 0, true, A[0], A[1], A[2],
                    .34 * fade + .06, 1.35, Math.cos(a), .18, Math.sin(a), fade * .88f);
            if (e < 12 && i % 2 == 0) {
                f.at(0, .55, 0, B);
                MoveShapes.bolt(c, B, A, .05 * fade, (long) (e / 2) + i * 11L, HOT, GOLD, c.light());
            }
        }
    }

    private static void burstIronShadow(FxCanvas c, Frame f, double e, boolean low) {
        double rise = 1 - Math.pow(1 - Math.min(1, e / 7), 3);
        float fade = (float) Math.clamp(e < 18 ? 1 : 1 - (e - 18) / 14, 0, 1);
        int n = low ? 6 : 12;
        for (int i = 0; i < n; i++) {
            double a = TAU * i / n - e * .1;
            double r = .38 + .2 * hash(i, 101) + .04 * e;
            f.at(Math.cos(a) * r, .1 + (1.4 + .9 * hash(i, 102)) * rise * (i % 3 + 1) / 3.0, Math.sin(a) * r, A);
            Step33Shapes.flowPuff(c, i % 2 == 0 ? "dark" : "iron", 0, i % 2 == 0, A[0], A[1], A[2],
                    .44 + .12 * rise, 1.65, Math.cos(a) * .2, .95, Math.sin(a) * .2, fade * .95f);
        }
        double ringR = .45 + 2.6 * Math.min(1, e / 20);
        int ringN = low ? 4 : 8;
        for (int i = 0; i < ringN; i++) {
            double a = TAU * i / ringN;
            f.at(Math.cos(a) * ringR, .12, Math.sin(a) * ringR, A);
            Step33Shapes.flowPuff(c, i % 2 == 0 ? "iron" : "dark", 0, i % 3 == 0, A[0], A[1], A[2],
                    .38 * fade + .05, 1.5, Math.cos(a), .08, Math.sin(a), fade * .9f);
        }
    }

    private static void burstWhiteShadow(FxCanvas c, Frame f, double e, boolean low) {
        double rise = 1 - Math.pow(1 - Math.min(1, e / 6), 3);
        float fade = (float) Math.clamp(e < 18 ? 1 : 1 - (e - 18) / 14, 0, 1);
        int n = low ? 6 : 12;
        for (int i = 0; i < n; i++) {
            boolean light = i % 2 == 0;
            double a = (light ? 1 : -1) * e * .14 + (i / 2) * (TAU / (n / 2.0)) + (light ? 0 : Math.PI / 2);
            double r = .42 + .18 * rise + .04 * e;
            double h = .15 + 2.1 * rise * ((i / 2) + 1) / (n / 2.0);
            f.at(Math.cos(a) * r, h, Math.sin(a) * r, A);
            Step33Shapes.flowPuff(c, light ? "white" : "dark", 0, i % 3 == 0, A[0], A[1], A[2],
                    .4 + .1 * rise, 1.7, -Math.sin(a) * (light ? .5 : -.5), .95, Math.cos(a) * (light ? .5 : -.5),
                    fade * .95f);
        }
        double ringR = .5 + 2.9 * Math.min(1, e / 18);
        int ringN = low ? 4 : 8;
        for (int i = 0; i < ringN; i++) {
            double a = TAU * i / ringN;
            f.at(Math.cos(a) * ringR, .14, Math.sin(a) * ringR, A);
            Step33Shapes.flowPuff(c, i % 2 == 0 ? "white" : "dark", 0, true, A[0], A[1], A[2],
                    .34 * fade + .05, 1.4, Math.cos(a), .12, Math.sin(a), fade * .9f);
        }
    }

    /**
     * Evan (Dec 13): the dual modes' flames are the Roars' pixel puffs, rising round the mage in both elements:
     * fire and lightning for Lightning Flame, iron flakes and shadow for Iron Shadow, white light and shadow for White
     * Shadow. Each puff is born near the body, climbs and swells, leans out and fades; they're staggered so the aura
     * never pulses as one. {@code x, y, z} is the mage's feet relative to the camera.
     */
    public static boolean puffs(FxTarget out, String preset, double x, double y, double z, double age, boolean low) {
        return puffs(out, preset, "", 0, x, y, z, age, low);
    }

    /**
     * Evan (Dec 14, "this is perfect... I want them to look like this"): every Slayer power-up sheds the Roar pixel
     * flames over its aura, not just the dual modes. Dragon Force burns in the mage's own element, White Drive in
     * gold and white light, Shadow Drive in shadow, the God Slayers' state in their black-flame palette and
     * Demonization in ice. {@code school} picks the element; {@code tint} shades elements with no palette (Sky).
     */
    public static boolean puffs(FxTarget out, String preset, String school, int tint, double x, double y, double z,
                                double age, boolean low) {
        String first, second;
        switch (preset) {
            case "arcaneguilds:lightning_flame_mode" -> { first = "fire"; second = "lightning"; }
            case "arcaneguilds:iron_shadow_mode" -> { first = "iron"; second = "dark"; }
            case "arcaneguilds:white_shadow_mode" -> { first = "white"; second = "dark"; }
            case "arcaneguilds:white_drive" -> { first = "gold"; second = "white"; }
            case "arcaneguilds:shadow_drive" -> { first = "dark"; second = "dark"; }
            case "arcaneguilds:god_slayer_state" -> { first = "god_" + element(school); second = first; }
            case "arcaneguilds:demonization" -> { first = "ice"; second = "white"; }
            case "arcaneguilds:dragon_force", "arcaneguilds:fire_dragon_king_mode" -> {
                first = element(school);
                second = first;
            }
            default -> { return false; }
        }
        int n = low ? 7 : 14;
        boolean flameBolt = preset.equals("arcaneguilds:lightning_flame_mode");
        boolean ironShade = preset.equals("arcaneguilds:iron_shadow_mode");
        boolean whiteShade = preset.equals("arcaneguilds:white_shadow_mode");
        for (int i = 0; i < n; i++) {
            double period = flameBolt ? 18 + 7 * hash(i, 5)
                    : ironShade ? 28 + 10 * hash(i, 5)
                    : 22 + 9 * hash(i, 5);
            double t = frac(age / period + hash(i, 6));
            double angle = whiteShade
                    ? (i % 2 == 0 ? 1 : -1) * age * .035 + (i / 2) * (TAU / Math.max(1, n / 2.0)) + (i % 2 == 0 ? 0 : Math.PI)
                    : ironShade
                    ? i * 2.39996 + age * .018
                    : i * 2.39996 + age * (flameBolt ? .04 : .025);
            double radius = flameBolt ? .42 + .24 * Math.sin(t * Math.PI * .9) + .06 * hash(i, 7)
                    : ironShade ? .36 + .12 * t + .05 * hash(i, 7)
                    : whiteShade ? .44 + .1 * Math.sin(t * Math.PI) + .04 * hash(i, 7)
                    : .4 + .16 * t + .06 * hash(i, 7);
            double height = ironShade ? 1.85 : flameBolt ? 2.55 : 2.3;
            double px = x + Math.cos(angle) * radius, pz = z + Math.sin(angle) * radius;
            double py = y + .1 + height * t + .15 * hash(i, 8);
            double size = (.3 + .22 * hash(i, 9)) * (.7 + .5 * Math.sin(Math.PI * Math.min(1, t * 1.2)));
            float alpha = (float) Math.clamp(Math.min(t / .12, (1 - t) / .3), 0, 1) * .95f;
            // The Roar sprites lead with their round end; turned over, the round end is the base and the tongue climbs.
            double tilt = Math.PI + (hash(i, 10) - .5) * (flameBolt ? .55 : .4) + .12 * Math.sin(age * .2 + i);
            Step33Shapes.risingPuff(out, i % 2 == 0 ? first : second, tint, t > .6 && i % 3 == 0, px, py, pz, size,
                    tilt, alpha);
        }
        // Dec 22: and each element's own bits move the way it does: sparks jump, wind circles, frost floats.
        FormAura.powerUp(out, first, tint, x, y, z, age, low);
        if (!second.equals(first)) FormAura.powerUp(out, second, tint, x, y, z, age + 7, true);
        return true;
    }

    /**
     * Evan's pick 1 after step 3.8 (Dec 14): the other element a dual mode mixes into a Roar of {@code element},
     * or null when the preset isn't a dual mode.
     */
    public static String dualSecond(String preset, String element) {
        return switch (preset) {
            case "arcaneguilds:lightning_flame_mode" -> element.equals("lightning") ? "fire" : "lightning";
            case "arcaneguilds:iron_shadow_mode" -> element.equals("dark") ? "iron" : "dark";
            case "arcaneguilds:white_shadow_mode" -> element.equals("white") || element.equals("light") ? "dark" : "white";
            default -> null;
        };
    }

    /** The Roar element a Slayer school breathes: its id's first word, with Shadow as "dark" and Sky as "wind". */
    static String element(String school) {
        String id = school.substring(school.indexOf(':') + 1);
        if (id.startsWith("shadow")) return "dark";
        if (id.startsWith("sky")) return "wind";
        int cut = id.indexOf('_');
        return cut < 0 ? "fire" : id.substring(0, cut);
    }

    private static double hash(int i, int salt) {
        long h = (i * 0x9E3779B97F4A7C15L) ^ (salt * 0xC2B2AE3D27D4EB4FL);
        h ^= h >>> 31;
        h *= 0xBF58476D1CE4E5B9L;
        h ^= h >>> 29;
        return (h >>> 11) * 0x1.0p-53;
    }

    public static void arc(FxCanvas c, Vec3 from, Vec3 to, Vec3 camera, double age, boolean low) {
        Vec3 a = from.subtract(camera), b = to.subtract(camera);
        A[0] = a.x; A[1] = a.y; A[2] = a.z;
        B[0] = b.x; B[1] = b.y; B[2] = b.z;
        MoveShapes.bolt(c, A, B, .043 * Math.max(.18, 1 - age / 8), (long) (age / (low ? 8 : 2)),
                HOT, GOLD, c.light());
    }

    public static void dive(FxCanvas c, Vec3 from, Vec3 to, Vec3 camera, double age, boolean low) {
        for (Vec3 endpoint : new Vec3[] {from, to}) {
            Vec3 at = endpoint.subtract(camera);
            int count = low ? 3 : 6;
            for (int i = 0; i < count; i++) {
                double angle = TAU * i / count + age * .055;
                double radius = .14 + age * .043;
                // The shadow the mage dives through: the Roars' dark pixel puffs, not smoke balls.
                Step33Shapes.risingPuff(c, i % 2 == 0 ? "dark" : "iron", i % 3 == 0, at.x + Math.cos(angle) * radius,
                        at.y + .24 + age * .047 + i % 2 * .4, at.z + Math.sin(angle) * radius, .45 + age * .03,
                        (i - 2.5) * .2, (float) Math.clamp(1 - age / 14, 0, 1));
            }
        }
    }

    private static void eyes(FxCanvas c, Frame f, float[] limbs, int leftColor, int rightColor) {
        for (int side = -1; side <= 1; side += 2) {
            limb(f, limbs, MoveShapes.HEAD, side * 1.95, -4.15, -4.18, A);
            POSE.origin(A[0], A[1], A[2]).axes(f.r, f.u, f.f).scale(.075, .021, .016);
            glow(c, EYE, side < 0 ? leftColor : rightColor, .93f);
        }
    }

    private static void limb(Frame f, float[] limbs, int part, double x, double y, double z, double[] out) {
        MoveShapes.limbPoint(limbs, part, x, y, z, out);
        f.at(out[0], out[1], out[2], out);
    }

    private static void glow(FxCanvas c, FxMesh mesh, int color, float alpha) {
        MeshFx.glow(mesh, POSE, Materials.argb(alpha, color), c.glow());
    }

    private static double frac(double n) { return n - Math.floor(n); }
}
