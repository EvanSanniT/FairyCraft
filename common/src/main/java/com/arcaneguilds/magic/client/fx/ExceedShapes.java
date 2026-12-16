package com.arcaneguilds.magic.client.fx;

import com.arcaneguilds.magic.client.fx.Materials.Material;
import com.arcaneguilds.magic.client.fx.Materials.Tile;
import com.arcaneguilds.magic.client.fx.MoveShapes.Frame;

/**
 * Step 3.12c: Cel-shaded low-poly 3D models with ink outlines for the 7 Dragon Slayer Exceed companions
 * ({@code happy}, {@code carla}, {@code pantherlily}, {@code lector}, {@code frosch}, {@code volt}, {@code nox}).
 * Follows the visual style of {@link SoulShapes}: small, cute proportions with distinct silhouettes, outfits,
 * tails, ears and white feathered Aera wings.
 */
public final class ExceedShapes {
    private ExceedShapes() {}

    public static final String PREFIX = "exceed:";
    public static final String[] SLUGS = {"happy", "carla", "pantherlily", "lector", "frosch", "volt", "nox"};

    /**
     * Evan's playtest prep (Dec 16): the first cut drew Exceeds about a third too small, so they read as tiny heads
     * sinking into the shoulder and were nearly invisible while carrying. Every part of the model is scaled by this,
     * which makes an Exceed roughly 0.7 blocks tall, close to canon (about a third of its Slayer).
     */
    static final double K = 1.75;

    private static final FxPose POSE = new FxPose();
    private static final Frame BASE = new Frame();
    private static final double[] P = new double[3], D = new double[3], RX = new double[3], UY = new double[3],
            FZ = new double[3], TAIL_A = new double[3], TAIL_B = new double[3];

    private static final FxMesh SLAB = Primitives.slab(1, 1, 1),
            BALL = Primitives.sphere(1, 1),
            SPIKE = Primitives.crystal(1, .48, 4);

    private static Material mat(String id, Tile tile, int lit, float outline) {
        return new Material("exceed_" + id, tile, lit, Materials.darken(lit, .58f), Materials.lighten(lit, .42f),
                1f, outline);
    }

    private static final Material FUR = mat("fur", Tile.FUR, 0xE8E0D8, .024f),
            BELLY = mat("belly", Tile.BELLY, 0xFFF8F0, .02f),
            CLOTH = mat("cloth", Tile.CARD, 0x3A5888, .02f),
            METAL = Materials.IRON,
            FEATHER = Step218Shapes.FEATHER;

    private record Palette(int coat, int belly, int earInner, int outfit, int outfitTrim, int eye,
                           boolean pack, boolean ribbon, boolean scar, boolean waistcoat,
                           boolean frogHood, boolean goggles, boolean vial) {}

    private static Palette palette(String slug) {
        return switch (slug) {
            case "carla" -> new Palette(0xFAF7F2, 0xFFFDFB, 0xE888A8, 0x8A2840, 0xE06090, 0x4A2228,
                    false, true, false, false, false, false, false);
            case "pantherlily" -> new Palette(0x2E303A, 0xE8DEC8, 0x7A4A58, 0x304878, 0xE0A830, 0xD89820,
                    false, false, true, true, false, false, false);
            case "lector" -> new Palette(0xB83848, 0xF5E6C8, 0xE8B4A0, 0x2B4478, 0xE5C458, 0x222630,
                    false, false, false, true, false, false, false);
            case "frosch" -> new Palette(0x48A848, 0xF08CB0, 0xFADEC8, 0x48A848, 0xE86898, 0x243022,
                    false, false, false, false, true, false, false);
            case "volt" -> new Palette(0xF4C842, 0xFFF3C4, 0xE8A840, 0x2B303A, 0x4CE0FF, 0x263248,
                    false, false, false, false, false, true, false);
            case "nox" -> new Palette(0x5E2B7A, 0xD8C6E8, 0x9048B8, 0x2A2230, 0x6AD868, 0xF5A623,
                    false, false, false, false, false, false, true);
            default -> new Palette(0x5CA8EE, 0xF7F7F7, 0xE890A8, 0x44A858, 0x8CE090, 0x1E2634,
                    true, false, false, false, false, false, false);
        };
    }

    /**
     * Draws one Exceed either carrying its Slayer behind the shoulders ({@code carry == true}) or accompanying them
     * perched on the shoulder / trotting beside ({@code carry == false}). {@code out.pose(...)} must already be set to
     * the matching captured {@code torso} (when {@code carry || !walking}) or {@code root} pose, with {@code frame} in
     * FairyCraft body coordinates (+Y up from feet at 0, shoulder ~1.46, +Z forward).
     */
    public static void draw(FxCanvas out, Frame frame, String slug, boolean carry, boolean flying,
                            boolean walking, double age, int light) {
        if (out == null || frame == null || slug == null) return;
        Palette pal = palette(slug);
        if (carry) {
            // Behind the back, paws gripping the shoulders, head just over the Slayer's shoulder line.
            double pitch = flying ? .18 : .08;
            double bob = Math.sin(age * .28) * .03;
            Frame bodyAnchor = tiltedFrame(frame, 0, 1.06 + bob, -.45, pitch, 0);
            drawBody(out, bodyAnchor, slug, pal, true, flying, age, light);
        } else if (walking) {
            double hop = Math.abs(Math.sin(age * .42)) * .08;
            double stride = Math.sin(age * .42) * .03;
            Frame besideAnchor = tiltedFrame(frame, .78, .02 + hop, -.06 + stride, -.05, 0);
            drawBody(out, besideAnchor, slug, pal, false, false, age, light);
        } else {
            // Hovers beside the shoulder on small flapping wings, like the Exceeds do next to their Slayers,
            // instead of sitting inside the shoulder.
            double bob = Math.sin(age * .11) * .05;
            Frame hoverAnchor = tiltedFrame(frame, .80, 1.12 + bob, -.12, -.06, -.25);
            drawBody(out, hoverAnchor, slug, pal, false, true, age, light);
        }
    }

    private static Frame tiltedFrame(Frame src, double ox, double oy, double oz, double pitch, double yaw) {
        src.at(ox, oy, oz, P);
        double cp = Math.cos(pitch), sp = Math.sin(pitch);
        double cy = Math.cos(yaw), sy = Math.sin(yaw);
        for (int k = 0; k < 3; k++) {
            double r = src.r[k], u = src.u[k], f = src.f[k];
            double uf = u * cp - f * sp;
            double ff = u * sp + f * cp;
            RX[k] = r * cy + ff * sy;
            UY[k] = uf;
            FZ[k] = -r * sy + ff * cy;
        }
        return BASE.set(P[0], P[1], P[2], RX, UY, FZ);
    }

    private static void drawBody(FxCanvas out, Frame fr, String slug, Palette pal, boolean carry, boolean flying,
                                 double age, int light) {
        double s = "pantherlily".equals(slug) ? 1.08 : 0.92;
        double bodyH = .24 * s, bodyW = .15 * s, bodyD = .13 * s;

        // Torso + belly oval
        part(out, fr, BALL, 0, bodyH * .52, 0, 0, 1, 0, bodyW, bodyH * .56, bodyD, FUR, pal.coat, light);
        part(out, fr, BALL, 0, bodyH * .50, bodyD * .38, 0, 1, 0, bodyW * .66, bodyH * .44, bodyD * .68,
                BELLY, pal.belly, light);

        // Outfit / waistcoat / frog belly dots / scarf / vial
        if (pal.waistcoat || pal.pack || pal.ribbon || pal.vial) {
            part(out, fr, SLAB, 0, bodyH * .56, 0, 0, 0, 1, bodyW * 1.95, bodyH * .55, bodyD * 1.85,
                    CLOTH, pal.outfit, light);
            part(out, fr, SLAB, 0, bodyH * .56, bodyD * .90, 0, 0, 1, bodyW * .35, bodyH * .48, .03,
                    CLOTH, pal.outfitTrim, light);
        }
        if (pal.pack) {
            part(out, fr, SLAB, 0, bodyH * .56, -bodyD * 1.05, 0, 0, -1, bodyW * 1.4, bodyH * .6, bodyD * .85,
                    CLOTH, pal.outfit, light);
        }
        if (pal.ribbon) {
            part(out, fr, SLAB, -.045, bodyH * .96, bodyD * .72, .4, 0, 1, .065, .045, .028, CLOTH, pal.outfitTrim, light);
            part(out, fr, SLAB, .045, bodyH * .96, bodyD * .72, -.4, 0, 1, .065, .045, .028, CLOTH, pal.outfitTrim, light);
        }
        if (pal.scar) {
            // Pantherlily red neck cloth + iron shoulder guards
            part(out, fr, SLAB, 0, bodyH * .95, 0, 0, 0, 1, bodyW * 2.0, .05, bodyD * 1.9, CLOTH, 0xB83038, light);
            for (int side = -1; side <= 1; side += 2) {
                part(out, fr, SLAB, side * bodyW * 1.15, bodyH * .88, 0, side * .3, .4, 0, .09, .06, .11,
                        METAL, 0x7E8796, light);
            }
        }
        if (pal.frogHood) {
            // Frosch pink tummy dots
            part(out, fr, BALL, -.04, bodyH * .60, bodyD * .86, 0, 0, 1, .028, .028, .02, BELLY, pal.outfitTrim, light);
            part(out, fr, BALL, .04, bodyH * .44, bodyD * .86, 0, 0, 1, .028, .028, .02, BELLY, pal.outfitTrim, light);
        }
        if (pal.vial) {
            part(out, fr, SPIKE, -bodyW * 1.0, bodyH * .38, .02, -.2, -.9, .2, .038, .038, .11,
                    CLOTH, pal.outfitTrim, light);
        }

        // Head
        double headY = bodyH * 1.18, headR = .145 * s;
        int headColor = pal.frogHood ? 0xFADEC8 : pal.coat;
        part(out, fr, BALL, 0, headY, .01, 0, 1, 0, headR * 1.12, headR, headR * 1.05, FUR, headColor, light);
        // Cute cat muzzle + eyes
        part(out, fr, BALL, 0, headY - headR * .24, headR * .84, 0, 0, 1, headR * .52, headR * .34, headR * .34,
                BELLY, pal.belly, light);
        part(out, fr, BALL, 0, headY - headR * .14, headR * 1.12, 0, 0, 1, .022, .016, .016, CLOTH, pal.earInner, light);
        for (int side = -1; side <= 1; side += 2) {
            part(out, fr, BALL, side * headR * .44, headY + .01, headR * .90, 0, 0, 1, .026, .032, .018,
                    CLOTH, pal.eye, light);
        }
        if (pal.scar) {
            // Gold scar streak across left eye
            part(out, fr, SLAB, headR * .44, headY + .02, headR * 1.0, .2, .9, 0, .02, .085, .015,
                    CLOTH, pal.outfitTrim, light);
        }

        // Ears OR Frog Hood OR Bomber Goggles
        if (pal.frogHood) {
            part(out, fr, BALL, 0, headY + .02, -.02, 0, 1, 0, headR * 1.24, headR * 1.12, headR * 1.12,
                    CLOTH, pal.coat, light);
            for (int side = -1; side <= 1; side += 2) {
                part(out, fr, BALL, side * headR * .65, headY + headR * 1.05, .04, 0, 1, 0, .052, .052, .052,
                        BELLY, 0xFFFCE0, light);
                part(out, fr, BALL, side * headR * .65, headY + headR * 1.07, .086, 0, 0, 1, .022, .024, .016,
                        CLOTH, 0x1A2018, light);
            }
        } else {
            double earSkew = "volt".equals(slug) ? .48 : .28;
            for (int side = -1; side <= 1; side += 2) {
                part(out, fr, SPIKE, side * headR * .62, headY + headR * .74, -.01, side * earSkew, 1.0, .05,
                        .052 * s, .052 * s, .11 * s, FUR, "volt".equals(slug) ? 0xFFE65A : pal.coat, light);
                part(out, fr, SPIKE, side * headR * .60, headY + headR * .74, .018, side * earSkew, 1.0, .08,
                        .030 * s, .026 * s, .075 * s, BELLY, pal.earInner, light);
            }
            if (pal.goggles) {
                part(out, fr, SLAB, 0, headY + headR * .58, .03, 0, 0, 1, headR * 2.15, .04, headR * 1.9,
                        CLOTH, pal.outfit, light);
                for (int side = -1; side <= 1; side += 2) {
                    part(out, fr, SLAB, side * headR * .48, headY + headR * .62, headR * .92, 0, 0, 1,
                            .072, .052, .032, METAL, 0xC8A038, light);
                    part(out, fr, SLAB, side * headR * .48, headY + headR * .62, headR * .97, 0, 0, 1,
                            .054, .036, .018, CLOTH, pal.outfitTrim, light);
                }
            }
        }

        // Forearms & Hind legs: reaching onto the Slayer's shoulders when carried, tucked cute when idle
        for (int side = -1; side <= 1; side += 2) {
            if (carry) {
                part(out, fr, BALL, side * bodyW * .95, bodyH * .76, bodyD * 1.25, 0, -.3, 1,
                        .046 * s, .042 * s, .11 * s, FUR, pal.coat, light);
                part(out, fr, BALL, side * bodyW * .78, bodyH * .08, .02, 0, -1, .2,
                        .044 * s, .078 * s, .046 * s, FUR, pal.coat, light);
            } else {
                part(out, fr, BALL, side * bodyW * .88, bodyH * .54, bodyD * .65, 0, -.6, .6,
                        .040 * s, .040 * s, .08 * s, FUR, pal.coat, light);
                part(out, fr, BALL, side * bodyW * .66, bodyH * .08, .02, 0, -1, .1,
                        .042 * s, .068 * s, .046 * s, FUR, pal.coat, light);
            }
        }

        // Tail (sways gently)
        double wag = Math.sin(age * (carry ? .36 : .18)) * .08;
        fr.at(0, bodyH * .24 * K, -bodyD * .88 * K, TAIL_A);
        fr.at(wag * K, bodyH * ("volt".equals(slug) ? .48 : .40) * K, -bodyD * 2.15 * K, TAIL_B);
        double[] diff = {TAIL_B[0] - TAIL_A[0], TAIL_B[1] - TAIL_A[1], TAIL_B[2] - TAIL_A[2]};
        double tLen = Math.sqrt(diff[0] * diff[0] + diff[1] * diff[1] + diff[2] * diff[2]);
        if (tLen > 1e-4) {
            POSE.origin(TAIL_A[0], TAIL_A[1], TAIL_A[2]).aim(diff[0], diff[1], diff[2]).scale(.034 * s * K, .034 * s * K, tLen);
            cel(out, Primitives.prism(5, .85), FUR, pal.coat, light);
            part(out, fr, BALL, wag, bodyH * ("volt".equals(slug) ? .48 : .40), -bodyD * 2.18, 0, 0, -1,
                    .042 * s, .042 * s, .052 * s, BELLY, pal.frogHood ? pal.outfitTrim : pal.belly, light);
        }

        // White feathered Aera wings on back! Large and flapping in flight; compact folded when idle
        // Aera: big when carrying (they lift a whole mage), open and fluttering while hovering idle.
        boolean open = carry || flying;
        double beat = open ? Math.sin(age * (flying ? .54 : .26)) * (flying ? .52 : .24) : .08;
        double span = carry ? .62 * s : flying ? .30 * s : .16 * s;
        double sweep = open ? -.28 : -.72;
        for (int side = -1; side <= 1; side += 2) {
            int feathers = carry ? 4 : open ? 3 : 2;
            for (int f = 0; f < feathers; f++) {
                double frac = f / (double) Math.max(1, feathers - 1);
                double wx = side * (.06 + frac * .04);
                double wy = bodyH * (.76 - frac * .12);
                double wz = -bodyD * .95;
                double dx = side * (open ? (.78 - frac * .20) : (.36 - frac * .08));
                double dy = open ? (beat + .36 - frac * .34) : (.20 - frac * .26);
                double dz = sweep - frac * .18;
                double len = span * (1.0 - frac * .22);
                double thick = carry ? .11 * s : open ? .07 * s : .048 * s;
                feather(out, fr, wx, wy, wz, dx, dy, dz, thick * 1.6, len, light);
            }
        }
    }

    /**
     * One Aera feather: a flat slab from its root along {@code (dx, dy, dz)}, drawn like the bird-wing feathers in
     * {@link Step218Shapes}. (The first cut posed a Y-long petal along Z, which squashed every feather into a sliver,
     * so carried Slayers showed no wings.)
     */
    private static void feather(FxTarget out, Frame fr, double x, double y, double z, double dx, double dy,
                                double dz, double width, double len, int light) {
        fr.at(x * K, y * K, z * K, P);
        fr.dir(dx, dy, dz, D);
        double l = Math.sqrt(D[0] * D[0] + D[1] * D[1] + D[2] * D[2]);
        if (l < 1e-6) return;
        double half = len * K / 2;
        for (int k = 0; k < 3; k++) D[k] /= l;
        POSE.origin(P[0] + D[0] * half, P[1] + D[1] * half, P[2] + D[2] * half)
                .aim(D[0], D[1], D[2]).scale(width * K, .028 * K, len * K);
        cel(out, SLAB, FEATHER, 0xFFFDF8, light);
    }

    private static void part(FxTarget out, Frame fr, FxMesh mesh, double x, double y, double z,
                             double dx, double dy, double dz, double w, double h, double d,
                             Material mat, int lit, int light) {
        fr.at(x * K, y * K, z * K, P);
        fr.dir(dx, dy, dz, D);
        POSE.origin(P[0], P[1], P[2]).aim(D[0], D[1], D[2]).scale(w * K, h * K, d * K);
        cel(out, mesh, mat, lit, light);
    }

    private static void cel(FxTarget out, FxMesh mesh, Material mat, int lit, int light) {
        MeshFx.body(mesh, POSE, mat.tile(), Materials.argb(1f, lit), Materials.argb(1f, Materials.darken(lit, .55f)),
                light, out.solid());
        MeshFx.outline(mesh, POSE, MeshFx.outlineWidth(mat.outline(), POSE), Materials.INK, out.ink());
    }
}
