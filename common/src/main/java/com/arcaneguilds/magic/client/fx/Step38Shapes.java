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
    private static final double[][] FLAMES = {
            {-.29, 1.36, -.08}, {.29, 1.36, -.08}, {-.22, .72, -.2}, {.22, .72, -.2},
            {-.34, .99, .1}, {.34, .99, .1}, {-.2, .2, .04}, {.2, .2, .04},
            {-.12, 1.64, -.18}, {.12, 1.64, -.18}, {-.47, 1.04, -.04}, {.47, 1.04, -.04}
    };

    private Step38Shapes() {}

    /** Returns false for presets that belong to another step. */
    public static boolean draw(FxCanvas c, Frame f, float[] limbs, String preset, double age, boolean low) {
        switch (preset) {
            case "arcaneguilds:lightning_flame_mode" -> {
                corona(c, f, 0xFF7922, .14f);
                circle(c, f, age, 0xFF822C, GOLD);
                for (int i = 0; i < (low ? 6 : 12); i++) flame(c, f, age, i);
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
                circle(c, f, age, 0x555877, VIOLET);
                for (int i = 0; i < (low ? 5 : 9); i++) {
                    double t = frac(i * .183 + age / 30), theta = i * 2.4 + age * .035;
                    f.at(Math.cos(theta) * (.36 + t * .41), .34 + t * 1.51, Math.sin(theta) * (.24 + t * .35), A);
                    smoke(c, A[0], A[1], A[2], .13 + t * .15, (float) (.9 * Math.sin(t * Math.PI)));
                }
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
                corona(c, f, 0xDBD8FF, .1f);
                circle(c, f, age, WHITE, VIOLET);
                for (int i = 0; i < (low ? 5 : 8); i++) {
                    double theta = i * .78 + age * .12;
                    double y = .27 + i * (low ? .34 : .23);
                    f.at(.51 * Math.cos(theta), y, .47 * Math.sin(theta), A);
                    f.dir(Math.sin(theta), .24, -Math.cos(theta), D);
                    POSE.origin(A[0], A[1], A[2]).aim(D[0], D[1], D[2]).roll(.52).scale(.36, .24, .32);
                    cel(c, RIBBON, Materials.ICE, WHITE, 0xD6D5F1, 0xB6B4DC, .88f);
                    glow(c, RIBBON, WHITE, .55f);
                    f.at(-.55 * Math.cos(theta), y + .1, -.5 * Math.sin(theta), A);
                    smoke(c, A[0], A[1], A[2], .22 + .04 * Math.sin(i + age * .17), .98f);
                }
                eyes(c, f, limbs, WHITE);
            }
            default -> { return false; }
        }
        return true;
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
                smoke(c, at.x + Math.cos(angle) * radius, at.y + .24 + age * .047 + i % 2 * .4,
                        at.z + Math.sin(angle) * radius, .18 + age * .021, (float) (1 - age / 14));
            }
        }
    }

    private static void flame(FxCanvas c, Frame f, double age, int i) {
        double[] socket = FLAMES[i];
        double t = frac(age / (14 + i % 5) + i * .37);
        double sway = .11 * Math.sin(age * .3 + i * 1.9);
        f.at(socket[0] + sway * t, socket[1] + t * .54, socket[2] - t * .13, A);
        f.dir(socket[0] * .7 + sway, 1, -.25, D);
        double width = .35 - .13 * t, length = .43 + Math.sin(Math.PI * t) * .53;
        float alpha = (float) (.55 + .45 * Math.sin(Math.PI * t));
        POSE.origin(A[0], A[1], A[2]).aim(D[0], D[1], D[2]).roll(i + age * .06).scale(width, width, length);
        cel(c, FLAME, Materials.PURPLE_FLAME, i % 3 == 0 ? 0xFFA642 : 0xFF6924, 0xB62B14, 0x5F1B20, alpha);
        POSE.scale(width * .48, width * .48, length * .74);
        glow(c, FLAME, i % 2 == 0 ? HOT : 0xFF9D38, .72f * alpha);
    }

    private static void circle(FxCanvas c, Frame f, double age, int outer, int inner) {
        f.at(0, .045, 0, A);
        f.dir(0, 1, 0, D);
        POSE.origin(A[0], A[1], A[2]).aim(D[0], D[1], D[2]).roll(age * .06).scale(.97);
        glow(c, RING, outer, .62f);
        POSE.scale(.76 + .04 * Math.sin(age * .13));
        glow(c, RING, inner, .71f);
    }

    private static void corona(FxCanvas c, Frame f, int tint, float alpha) {
        f.at(0, 1.06, 0, A);
        POSE.origin(A[0], A[1], A[2]).axes(f.r, f.u, f.f).scale(.65, 1.12, .43);
        glow(c, PUFF, tint, alpha);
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
