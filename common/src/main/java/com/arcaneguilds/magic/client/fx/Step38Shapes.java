package com.arcaneguilds.magic.client.fx;

import com.arcaneguilds.magic.client.fx.MoveShapes.Frame;
import net.minecraft.world.phys.Vec3;

/** Cel-shaded mixed-element auras and the two short effects emitted by their actions. */
public final class Step38Shapes {
    private static final double TAU = 2 * Math.PI;
    private static final int GOLD = 0xFFDE51, HOT = 0xFFF4A1, WHITE = 0xFFFDF4, VIOLET = 0x927BB4;
    private static final int SHADOW = 0x191223, IRON = 0x444960;
    private static final FxPose POSE = new FxPose();
    private static final FxMesh FLAME = Primitives.lance(1, .49, 5, .25);
    private static final FxMesh PUFF = Primitives.sphere(1, 0), PLATE = Primitives.prism(5, 1);
    private static final FxMesh SMOKE = Primitives.sphere(1, 1), EYE = Primitives.slab(1, 1, 1);
    private static final FxMesh RING = Primitives.ring(1, .035, 32, 3);
    private static final FxMesh RIBBON = Primitives.crescent(.69, 1.04, .7, .09, 10);
    private static final double[] A = new double[3], B = new double[3], D = new double[3];
    private Step38Shapes() {}

    /** Returns false for presets that belong to another step. */
    public static boolean draw(FxCanvas c, Frame f, float[] limbs, String preset, double age, boolean low) {
        switch (preset) {
            case "arcaneguilds:lightning_flame_mode" -> {
                for (int i = 0; i < (low ? 2 : 4); i++) {
                    double orbit = age * .14 + i * Math.PI / 2;
                    double x = Math.cos(orbit), z = Math.sin(orbit);
                    f.at(.43 * x, .42 + i * .32, .37 * z, A);
                    f.at(.64 * Math.cos(orbit + .8), .82 + i * .32, .48 * Math.sin(orbit + .8), B);
                    Trails.layeredBeam(A[0], A[1], A[2], B[0], B[1], B[2], .045, HOT, GOLD, true,
                            (long) (age / (low ? 7 : 3)) + i * 17L, 4, c.glow());
                }
                eyes(c, f, limbs, GOLD);
            }
            case "arcaneguilds:iron_shadow_mode" -> {
                for (int side = -1; side <= 1; side += 2) {
                    int arm = side < 0 ? MoveShapes.LEFT_ARM : MoveShapes.RIGHT_ARM;
                    for (int row = 0; row < 4; row++) {
                        limb(f, limbs, arm, .55 * side, .5 + row * 2.6, -2.7, A);
                        POSE.origin(A[0], A[1], A[2]).axes(f.r, f.u, f.f)
                                .roll(side * .27).scale(.16, .155, .052);
                        cel(c, PLATE, Materials.IRON, IRON, 0x252535, VIOLET, 1);
                    }
                    limb(f, limbs, MoveShapes.HEAD, 3.35 * side, -4.2, -4.5, A);
                    POSE.origin(A[0], A[1], A[2]).axes(f.r, f.u, f.f).roll(side * .35).scale(.095, .2, .036);
                    cel(c, PLATE, Materials.IRON, IRON, 0x222134, VIOLET, 1);
                }
                eyes(c, f, limbs, 0xBAACD5);
            }
            case "arcaneguilds:white_shadow_mode" -> {
                eyes(c, f, limbs, WHITE);
            }
            default -> { return false; }
        }
        return true;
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
        for (int i = 0; i < n; i++) {
            double period = 22 + 9 * hash(i, 5), t = frac(age / period + hash(i, 6));
            double angle = i * 2.39996 + age * .025, radius = .4 + .16 * t + .06 * hash(i, 7);
            double px = x + Math.cos(angle) * radius, pz = z + Math.sin(angle) * radius;
            double py = y + .1 + 2.3 * t + .15 * hash(i, 8);
            double size = (.3 + .22 * hash(i, 9)) * (.7 + .5 * Math.sin(Math.PI * Math.min(1, t * 1.2)));
            float alpha = (float) Math.clamp(Math.min(t / .12, (1 - t) / .3), 0, 1) * .95f;
            // The Roar sprites lead with their round end; turned over, the round end is the base and the tongue climbs.
            double tilt = Math.PI + (hash(i, 10) - .5) * .4 + .12 * Math.sin(age * .2 + i);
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

    private static void eyes(FxCanvas c, Frame f, float[] limbs, int color) {
        for (int side = -1; side <= 1; side += 2) {
            limb(f, limbs, MoveShapes.HEAD, side * 1.95, -4.15, -4.18, A);
            POSE.origin(A[0], A[1], A[2]).axes(f.r, f.u, f.f).scale(.075, .021, .016);
            glow(c, EYE, color, .93f);
        }
    }

    private static void limb(Frame f, float[] limbs, int part, double x, double y, double z, double[] out) {
        MoveShapes.limbPoint(limbs, part, x, y, z, out);
        f.at(out[0], out[1], out[2], out);
    }

    private static void smoke(FxCanvas c, double x, double y, double z, double radius, float alpha) {
        POSE.origin(x, y, z).aim(0, 0, 1).scale(radius, radius * 1.44, radius * .84);
        float density = .72f * alpha;
        MeshFx.body(SMOKE, POSE, Materials.DEMON.tile(), Materials.argb(density, SHADOW),
                Materials.argb(density, 0x0B0810), c.light(), c.translucent());
    }

    private static void cel(FxCanvas c, FxMesh mesh, Materials.Material material, int lit, int shade, int edge,
                            float alpha) {
        MeshFx.body(mesh, POSE, material.tile(), Materials.argb(alpha, lit), Materials.argb(alpha, shade),
                c.light(), alpha > .97f ? c.solid() : c.translucent());
        MeshFx.outline(mesh, POSE, MeshFx.outlineWidth(.017f, POSE), Materials.argb(alpha, edge), c.ink());
    }

    private static void glow(FxCanvas c, FxMesh mesh, int color, float alpha) {
        MeshFx.glow(mesh, POSE, Materials.argb(alpha, color), c.glow());
    }

    private static double frac(double n) { return n - Math.floor(n); }
}
