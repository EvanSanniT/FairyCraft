package com.arcaneguilds.magic.client;

import com.arcaneguilds.magic.client.fx.FxCanvas;
import com.arcaneguilds.magic.client.fx.FxMesh;
import com.arcaneguilds.magic.client.fx.FxPose;
import com.arcaneguilds.magic.client.fx.Impacts;
import com.arcaneguilds.magic.client.fx.Materials;
import com.arcaneguilds.magic.client.fx.MeshFx;
import com.arcaneguilds.magic.client.fx.MoveShapes;
import com.arcaneguilds.magic.client.fx.Primitives;
import com.arcaneguilds.world.tartaros.GateBossRules;
import com.arcaneguilds.world.tartaros.client.DemonRenderer;
import net.minecraft.world.phys.Vec3;

/**
 * Tartaros T1.4: the free glows around the gate demons. Their bodies are box models now (Evan, Dec 16: the blocky
 * look; see world/tartaros/client/DemonRenderer and tools/art/tartaros/make_demon_models.py). This pass adds what
 * floats around them, placed in the model's own units (y up from the feet, +z the demon's front, +x its left):
 * <ul>
 *   <li>Bomb Demon: orbs of fire circling it, the furnace's heat, a great bomb swelling overhead while it marks.</li>
 *   <li>Storm Demon: a ring of storm over its head, sparks, and arcs between its horns.</li>
 *   <li>Soul-Eater: the maw's light and shades circling it.</li>
 *   <li>Underworld King: two burning rings behind its head and a gold ring at its feet.</li>
 *   <li>Frost Demon: frost breath and hail circling it.</li>
 *   <li>Plague Demon: smoke rising from its censer.</li>
 *   <li>Necromancer Demon: grave-light at its heart.</li>
 * </ul>
 * Every keeper also gets the Curse sigil on the floor while it marks one, and a dim ring at its feet otherwise.
 */
final class DemonFx {
    private DemonFx() {}

    private static final FxPose POSE = new FxPose();
    private static final MoveShapes.Frame FR = new MoveShapes.Frame();
    private static final double[] R = new double[3], U = {0, 1, 0}, F = new double[3], A = new double[3], D = new double[3];
    private static final FxMesh ORB = Primitives.sphere(1, 1), RING = Primitives.ring(1, .05, 28, 4);
    /** Blocks per model unit for the demon being drawn. */
    private static double S = 1 / 16.0;

    static void draw(FxCanvas c, Vec3 feet, double yawDeg, double age, int kind, boolean marking, boolean enraged,
                     boolean hurt) {
        S = DemonRenderer.blocksPerUnit(kind);
        frame(feet, yawDeg, S);
        int glow = GateBossRules.COLOURS[kind];
        int eye = enraged ? 0xFF3A1A : glow;
        float hot = hurt ? 1f : enraged ? .95f : .8f;
        double lift = marking ? 1.2 : 0;

        switch (kind) {
            case GateBossRules.BOMB -> {
                ball(c, 0, 21 + lift, 6, 4.5, .25f, 0xFF5A1F);                                           // furnace heat
                for (int k = 0; k < 4; k++) {                                                             // orbs of fire
                    double a = age * .09 + k * Math.PI / 2, r = marking ? 27 : 21;
                    ball(c, Math.cos(a) * r, 24 + 5 * Math.sin(age * .13 + k), Math.sin(a) * r + 2,
                            marking ? 3.2 : 2.2, hot, k % 2 == 0 ? 0xFFB347 : 0xFF5A1F);
                }
                if (marking) {                                                                             // the great bomb
                    ball(c, 0, 51 + 1.5 * Math.sin(age * .3), -2, 5.5 + .8 * Math.sin(age * .6), .95f, 0xFFD27A);
                    ball(c, 0, 51, -2, 8.5, .25f, 0xFF7A2E);
                }
            }
            case GateBossRules.STORM -> {
                FR.at(0, 46 + lift, .5, A);
                Impacts.ring(A[0], A[1], A[2], (11 + 1.5 * Math.sin(age * .5)) * S, .7 * S, glow, hot, c.glow());
                for (int k = 0; k < 4; k++) {
                    double a = age * .7 + k * 1.6;
                    ball(c, Math.cos(a) * 11, 46 + lift + 1.5 * Math.sin(age * 1.3 + k), .5 + Math.sin(a) * 11, 1.1, 1f, 0xE9FBFF);
                }
                if ((int) (age / 3) % 3 != 0) arc(c, -6, 38 + lift, 1, 6, 38 + lift, 1, age, glow);
                for (int k = 0; k < 6; k++) {
                    double a = age * .2 + k;
                    ball(c, Math.sin(a * 1.7) * 8, 14 + (k % 3) * 7, Math.cos(a) * 6, .5, .9f, 0xBFEFFF);
                }
            }
            case GateBossRules.SOUL -> {
                ball(c, 0, 21 + lift, 6, 5, .22f, glow);                                                  // the maw's light
                for (int k = 0; k < 6; k++) {                                                             // shades
                    double a = age * .05 + k * Math.PI / 3, r = 22;
                    double x = Math.cos(a) * r, y = 16 + 6 * Math.sin(age * .07 + k), z = Math.sin(a) * r;
                    ball(c, x, y, z, 1.6, .65f, glow);
                    ball(c, x - Math.cos(a + .3) * 3, y - 2.4, z - Math.sin(a + .3) * 3, 1, .35f, glow);
                }
            }
            case GateBossRules.KING -> {
                FR.at(0, 37 + lift, -8, A);                                                               // burning rings
                FR.dir(0, 0, 1, D);
                POSE.origin(A[0], A[1], A[2]).aim(D[0], D[1], D[2]).scale(13 * S).roll(age * .02);
                MeshFx.glow(RING, POSE, Materials.argb(hot, glow), c.glow());
                POSE.origin(A[0], A[1], A[2]).aim(D[0], D[1], D[2]).scale(9.5 * S).roll(-age * .03);
                MeshFx.glow(RING, POSE, Materials.argb(hot * .7f, 0xFF9A3A), c.glow());
                for (int k = 0; k < 8; k++) {
                    double a = k * Math.PI / 4 + age * .02;
                    ball(c, Math.cos(a) * 13, 37 + lift + Math.sin(a) * 13, -8, .8, hot, 0xFF9A3A);
                }
                FR.at(0, .1, 0, A);
                Impacts.ring(A[0], A[1], A[2], 14 * S, .7 * S, 0xE0B04A, .9f, c.glow());
            }
            case GateBossRules.FROST -> {
                ball(c, 0, 30.5 + lift, 7, marking ? 2.4 : 1.2, .8f, 0xDFF6FF);                          // frost breath
                for (int k = 0; k < 6; k++) {                                                             // hail
                    double a = age * .06 + k * Math.PI / 3, r = marking ? 24 : 19;
                    ball(c, Math.cos(a) * r, 22 + 6 * Math.sin(age * .09 + k), Math.sin(a) * r, 1.1, .9f, 0xE8F8FF);
                }
            }
            case GateBossRules.PLAGUE -> {
                for (int k = 0; k < 5; k++) {                                                             // censer smoke
                    double t = (age * .03 + k * .2) % 1.0;
                    ball(c, 9 + Math.sin(age * .1 + k) * 3 * t, 6 + t * 18, 8 + t * 2, 1.2 + t * 1.6,
                            .6f * (1 - (float) t), glow);
                }
            }
            case GateBossRules.NECRO -> ball(c, 0, 22.5 + lift, 4.8, 2.6, .3f, glow);                     // heart light
            default -> {
            }
        }

        // the Curse sigil on the floor while it marks one, and a dim ring at the feet always
        FR.at(0, .4, 0, A);
        if (marking) {
            Impacts.ring(A[0], A[1], A[2], (25 + 3 * Math.sin(age * .4)) * S, 1.1 * S, eye, .85f, c.glow());
            Impacts.ring(A[0], A[1], A[2], 16 * S, .6 * S, eye, .6f, c.glow());
        } else {
            Impacts.ring(A[0], A[1], A[2], 18 * S, .6 * S, glow, .35f, c.glow());
        }
    }

    // ---- T1.6, the finale ----

    private static final Materials.Material FLESH = new Materials.Material("plutogrim_flesh", Materials.Tile.DEMON,
            0x6A1626, 0x24040B, 0xC23A3A, 1f, .03f);
    private static final Materials.Material VOID = new Materials.Material("memento_void", Materials.Tile.DEMON,
            0x16070C, 0x050103, 0xFF3A2A, 1f, .02f);

    /**
     * What the Underworld King adds in the finale, in blocks round its feet: while it gathers Memento Mori a black
     * sphere swells over its head in a red corona; once Alegria has woken the Cube, slow red veins pulse across the
     * Crown round it.
     */
    static void finale(FxCanvas c, Vec3 feet, double age, boolean charging, boolean awake) {
        frame(feet, 0, 1);
        if (awake)
            for (int k = 0; k < 3; k++) {
                double r = 5 + k * 5.5 + Math.sin(age * .05 + k) * .6;
                FR.at(0, .08, 0, A);
                Impacts.ring(A[0], A[1], A[2], r, .18, 0x8E1424, .35f + .15f * (float) Math.sin(age * .12 + k * 2), c.glow());
            }
        if (charging) {
            double grow = .5 + (age * .05 % 1) * .2;
            FR.at(0, 11, 0, A);
            POSE.origin(A[0], A[1], A[2]).aim(0, 0, 1).scale(2.2 + grow);
            MeshFx.body(ORB, POSE, VOID, c.light(), c.solid());
            POSE.origin(A[0], A[1], A[2]).aim(0, 0, 1).scale(2.9 + grow + .2 * Math.sin(age * .7));
            MeshFx.glow(ORB, POSE, Materials.argb(.1f, 0xFF2A1A), c.glow());
            Impacts.ring(A[0], A[1], A[2], 3.1 + grow, .25, 0xFF4A2A, .8f, c.glow());
            for (int k = 0; k < 10; k++) {                                     // embers drawn in toward it
                double t = (age * .03 + k * .1) % 1.0, a = k * 2.4 + age * .01, r = 9 * (1 - t) + 3;
                FR.at(Math.cos(a) * r, 11 - (1 - t) * 7, Math.sin(a) * r, A);
                POSE.origin(A[0], A[1], A[2]).aim(0, 0, 1).scale(.18 + .1 * t);
                MeshFx.glow(ORB, POSE, Materials.argb(.9f, 0xFF6A3A), c.glow());
            }
        }
    }

    /** Alegria's walls round a trapped player (feet relative to the camera): four ridges of flesh risen chest-high from the floor. */
    static void walls(FxCanvas c, Vec3 feet, double age) {
        double rise = Math.min(1, .55 + .1 * Math.sin(age * .2)) ;
        for (int k = 0; k < 4; k++) {
            double a = k * Math.PI / 2 + .3, dx = Math.cos(a), dz = Math.sin(a);
            double breathe = 1 + .04 * Math.sin(age * .15 + k);
            POSE.origin(feet.x + dx * .85, feet.y - .05, feet.z + dz * .85).aim(-dx, 0, -dz).scale(breathe, 1.2 * rise + .35, 1);
            MeshFx.body(Primitives.wall(1.8, 1, .45, 4, 31 + k), POSE, FLESH, c.light(), c.solid());
        }
        Impacts.ring(feet.x, feet.y + .06, feet.z, 1.15 + .05 * Math.sin(age * .3), .12, 0xD2152B, .7f, c.glow());
    }

    // ---- helpers ----

    /** A jagged arc of light between two points, re-forking every few ticks. */
    private static void arc(FxCanvas c, double ax, double ay, double az, double bx, double by, double bz, double age, int rgb) {
        long seed = (long) (age / 3);
        double px = ax, py = ay, pz = az;
        for (int k = 1; k <= 5; k++) {
            double t = k / 5.0;
            double j = k == 5 ? 0 : (((seed * 31 + k * 17) % 7) - 3) * .6;
            double nx = ax + (bx - ax) * t, ny = ay + (by - ay) * t + j * 2, nz = az + (bz - az) * t + j;
            at((px + nx) / 2, (py + ny) / 2, (pz + nz) / 2);
            FR.dir(-(nx - px), ny - py, nz - pz, D);
            double len = Math.sqrt((nx - px) * (nx - px) + (ny - py) * (ny - py) + (nz - pz) * (nz - pz));
            POSE.origin(A[0], A[1], A[2]).aim(D[0], D[1], D[2]).scale(.35 * S, .35 * S, len * S / 2 + .01);
            MeshFx.glow(ORB, POSE, Materials.argb(1f, 0xE9FBFF), c.glow());
            px = nx;
            py = ny;
            pz = nz;
        }
    }

    /** A glowing ball at a point of the model (units), radius in units. */
    private static void ball(FxCanvas c, double x, double y, double z, double r, float alpha, int rgb) {
        at(x, y, z);
        POSE.origin(A[0], A[1], A[2]).scale(r * S);
        MeshFx.glow(ORB, POSE, Materials.argb(alpha, rgb), c.glow());
    }

    /** A model point (its +x is the demon's left) into the frame, whose +x is the demon's right. */
    private static void at(double x, double y, double z) {
        FR.at(-x, y, z, A);
    }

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
}
