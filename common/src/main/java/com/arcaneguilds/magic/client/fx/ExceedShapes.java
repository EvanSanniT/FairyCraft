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
            FZ = new double[3];

    private static final FxMesh SLAB = Primitives.slab(1, 1, 1);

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

    // ---- Evan (Dec 16): "more like Minecraft". Every part is a box in pixel units, like vanilla mob models
    // (cat, parrot, allay): a big cube head, cube body, stubby limbs, a jointed tail and flat feather wings. ----

    /** One model pixel before {@link #K}: a 16-pixel Exceed ends up about 0.68 blocks tall. */
    private static final double PX = .0243;
    private static final double[] AX = new double[3], AY = new double[3], AZ = new double[3], HINT = new double[3];

    private static void drawBody(FxCanvas out, Frame fr, String slug, Palette pal, boolean carry, boolean flying,
                                 double age, int light) {
        double s = "pantherlily".equals(slug) ? 1.1 : 1.0;
        double px = PX * s;
        int coat = pal.coat, belly = pal.belly;

        // Legs (2x3x2), body (5x5x4) with a belly patch.
        double legSwing = carry ? .35 : 0;
        for (int side = -1; side <= 1; side += 2) {
            limb(out, fr, px, side * 1.25, 3, 0, side * .1, -1, carry ? -legSwing : 0, 2, 3, 2, FUR, coat, light);
        }
        box(out, fr, px, 0, 5.5, 0, 5, 5, 4, FUR, coat, light);
        box(out, fr, px, 0, 5.2, 2.05, 3, 3.2, .2, BELLY, belly, light);

        // Outfits: Happy's pack, vests, Carla's bow, Lily's neck cloth and shoulder plates, Nox's satchel.
        if (pal.waistcoat || pal.ribbon) {
            box(out, fr, px, 0, 6.2, 0, 5.4, 3.6, 4.4, CLOTH, pal.outfit, light);
            box(out, fr, px, 0, 6.2, 2.25, 1, 3.6, .2, CLOTH, pal.outfitTrim, light);
        }
        if (pal.pack) {
            box(out, fr, px, 0, 6, -2.6, 4, 3.6, 1.4, CLOTH, pal.outfit, light);
            box(out, fr, px, 0, 7.3, -2.6, 4.2, .8, 1.6, CLOTH, pal.outfitTrim, light);
        }
        if (pal.scar) {
            box(out, fr, px, 0, 7.9, 0, 5.4, 1, 4.4, CLOTH, 0xB83038, light);
            for (int side = -1; side <= 1; side += 2)
                box(out, fr, px, side * 3.1, 7.6, 0, 1.8, 1.4, 3.2, METAL, 0x9098A8, light);
        }
        if (pal.vial) {
            box(out, fr, px, 0, 8.1, 0, 5.6, 1.1, 4.6, CLOTH, pal.outfit, light);
            box(out, fr, px, 2.9, 4.6, 1, 1.4, 2, 1.4, CLOTH, pal.outfitTrim, light);
        }
        if (pal.frogHood) {
            box(out, fr, px, -1, 6.2, 2.1, 1, 1, .2, BELLY, pal.outfitTrim, light);
            box(out, fr, px, 1, 4.6, 2.1, 1, 1, .2, BELLY, pal.outfitTrim, light);
        }

        // Arms (1.5x4x1.5): reach forward over the Slayer's shoulders when carrying, hang when not.
        double armSwing = Math.sin(age * .2) * .12;
        for (int side = -1; side <= 1; side += 2) {
            if (carry) limb(out, fr, px, side * 3.2, 7.6, .4, side * .05, .15, 1, 1.5, 4, 1.5, FUR, coat, light);
            else limb(out, fr, px, side * 3.2, 7.8, 0, side * .15, -1, armSwing * side, 1.5, 4, 1.5, FUR, coat, light);
        }

        // Head (7x6x6), muzzle, nose, eyes.
        int headColor = pal.frogHood ? 0xFADEC8 : coat;
        double hy = 11;
        box(out, fr, px, 0, hy, 0, 7, 6, 6, FUR, headColor, light);
        box(out, fr, px, 0, hy - 1.6, 3.2, 3, 1.8, .9, BELLY, belly, light);
        box(out, fr, px, 0, hy - .8, 3.7, 1, .7, .3, CLOTH, pal.earInner, light);
        for (int side = -1; side <= 1; side += 2) {
            box(out, fr, px, side * 1.8, hy + .5, 3.05, 1.2, 1.8, .2, CLOTH, pal.eye, light);
            box(out, fr, px, side * 1.6, hy + 1, 3.12, .5, .5, .1, BELLY, 0xFFFFFF, light);
        }
        if (pal.scar) box(out, fr, px, 1.8, hy + .4, 3.2, .4, 2.8, .1, CLOTH, pal.outfitTrim, light);

        if (pal.frogHood) {
            // Frosch's frog suit: a hood box over the head with two frog eyes on top.
            box(out, fr, px, 0, hy + .7, -.4, 7.8, 6.4, 6, CLOTH, pal.coat, light);
            for (int side = -1; side <= 1; side += 2) {
                box(out, fr, px, side * 2.2, hy + 4.4, 1, 2.2, 2, 2.2, BELLY, 0xFFFCE0, light);
                box(out, fr, px, side * 2.2, hy + 4.4, 2.15, 1, 1, .1, CLOTH, 0x1A2018, light);
            }
        } else {
            // Ears (2x2x1), Volt's are taller, with a lighter inside.
            double earH = "volt".equals(slug) ? 3 : 2;
            int earColor = "volt".equals(slug) ? 0xFFE65A : coat;
            for (int side = -1; side <= 1; side += 2) {
                box(out, fr, px, side * 2.4, hy + 3 + earH / 2, 0, 2, earH, 1.2, FUR, earColor, light);
                box(out, fr, px, side * 2.4, hy + 3 + earH / 2 - .2, .65, 1, earH - .8, .1, BELLY, pal.earInner, light);
            }
            if (pal.goggles) {
                box(out, fr, px, 0, hy + 2.2, 0, 7.4, 1, 6.4, CLOTH, pal.outfit, light);
                for (int side = -1; side <= 1; side += 2) {
                    box(out, fr, px, side * 1.7, hy + 2.3, 3.2, 2, 1.6, .6, METAL, 0xC8A038, light);
                    box(out, fr, px, side * 1.7, hy + 2.3, 3.5, 1.3, 1, .1, CLOTH, pal.outfitTrim, light);
                }
            }
            if (pal.ribbon) {
                box(out, fr, px, 2.6, hy + 2.8, .6, 1.6, 1.2, .6, CLOTH, pal.outfitTrim, light);
                box(out, fr, px, 3.9, hy + 2.8, .6, 1.2, 1.4, .6, CLOTH, pal.outfitTrim, light);
            }
        }

        // Tail: three 1x1 cubes curling up behind, the last one in the accent colour.
        double wag = Math.sin(age * (carry ? .36 : .18)) * .6;
        for (int i = 0; i < 3; i++) {
            int c = i == 2 ? (pal.frogHood ? pal.outfitTrim : "volt".equals(slug) ? 0xFFE65A : belly) : coat;
            box(out, fr, px, wag * i * .5, 4 + i * 1.3, -2.6 - i * 1.1, 1.1, 1.1, 1.6, FUR, c, light);
        }

        // Aera: flat white feather panels from the upper back. Wide and beating when carrying, open and fluttering
        // while hovering, folded when walking.
        boolean open = carry || flying;
        double beat = open ? Math.sin(age * (carry ? .5 : .3)) * (carry ? .45 : .3) : 0;
        int panels = carry ? 3 : open ? 2 : 1;
        double span = carry ? 16 : open ? 9 : 5;
        for (int side = -1; side <= 1; side += 2) {
            for (int f = 0; f < panels; f++) {
                double frac = panels == 1 ? 0 : f / (double) (panels - 1);
                double dx = side * (open ? .9 - frac * .25 : .25);
                double dy = open ? .45 + beat - frac * .55 : -.4;
                double dz = open ? -.35 - frac * .15 : -1;
                double len = span * (1 - frac * .25);
                double width = (carry ? 4 : 3) - frac;
                feather(out, fr, px, side * 1.2, 8 - frac, -2.3, dx, dy, dz, width, len,
                        f == 0 ? 0xFFFFFF : 0xEDE7DE, light);
            }
        }
    }

    /** A box centred at pixel {@code (x, y, z)} on the body, square to the Exceed's frame. */
    private static void box(FxTarget out, Frame fr, double px, double x, double y, double z,
                            double w, double h, double d, Material mat, int lit, int light) {
        fr.at(x * px * K, y * px * K, z * px * K, P);
        orient(fr.f, fr.u);
        POSE.origin(P[0], P[1], P[2]).axes(AX, AY, AZ).scale(w * px * K, h * px * K, d * px * K);
        cel(out, SLAB, mat, lit, light);
    }

    /** A limb hanging from the joint at pixel {@code (x, y, z)} along {@code (dx, dy, dz)} in the body frame. */
    private static void limb(FxTarget out, Frame fr, double px, double x, double y, double z,
                             double dx, double dy, double dz, double w, double len, double d,
                             Material mat, int lit, int light) {
        fr.dir(dx, dy, dz, D);
        normalise(D);
        fr.at(x * px * K, y * px * K, z * px * K, P);
        double half = len * px * K / 2;
        // Long axis = local Y: aim Y along the limb, keep Z as close to the body's forward as possible.
        orient(fr.f, D);
        POSE.origin(P[0] + D[0] * half, P[1] + D[1] * half, P[2] + D[2] * half).axes(AX, AY, AZ)
                .scale(w * px * K, len * px * K, d * px * K);
        cel(out, SLAB, mat, lit, light);
    }

    /** One flat Aera feather panel: long along its direction, thin across the wing's plane. */
    private static void feather(FxTarget out, Frame fr, double px, double x, double y, double z, double dx,
                                double dy, double dz, double width, double len, int lit, int light) {
        fr.dir(dx, dy, dz, D);
        normalise(D);
        fr.at(x * px * K, y * px * K, z * px * K, P);
        double half = len * px * K / 2;
        // Width runs across the wing (local X), thin axis faces the body's forward so the panel reads as a flat
        // wing from behind and in front.
        orient(fr.f, D);
        POSE.origin(P[0] + D[0] * half, P[1] + D[1] * half, P[2] + D[2] * half).axes(AX, AY, AZ)
                .scale(width * px * K, len * px * K, .5 * px * K);
        cel(out, SLAB, FEATHER, lit, light);
    }

    /** Right-handed axes: local Y along {@code up}, local Z as near {@code forward} as possible, X = Y x Z. */
    private static void orient(double[] forward, double[] up) {
        System.arraycopy(up, 0, AY, 0, 3);
        normalise(AY);
        double dot = forward[0] * AY[0] + forward[1] * AY[1] + forward[2] * AY[2];
        for (int k = 0; k < 3; k++) HINT[k] = forward[k] - AY[k] * dot;
        if (HINT[0] * HINT[0] + HINT[1] * HINT[1] + HINT[2] * HINT[2] < 1e-8) {
            // Limb parallel to forward: fall back to the body's up so the basis stays defined.
            for (int k = 0; k < 3; k++) HINT[k] = -AY[(k + 1) % 3];
        }
        normalise(HINT);
        System.arraycopy(HINT, 0, AZ, 0, 3);
        AX[0] = AY[1] * AZ[2] - AY[2] * AZ[1];
        AX[1] = AY[2] * AZ[0] - AY[0] * AZ[2];
        AX[2] = AY[0] * AZ[1] - AY[1] * AZ[0];
    }

    private static void normalise(double[] v) {
        double l = Math.sqrt(v[0] * v[0] + v[1] * v[1] + v[2] * v[2]);
        if (l < 1e-9) { v[0] = 0; v[1] = 1; v[2] = 0; return; }
        v[0] /= l; v[1] /= l; v[2] /= l;
    }

    private static void cel(FxTarget out, FxMesh mesh, Material mat, int lit, int light) {
        MeshFx.body(mesh, POSE, mat.tile(), Materials.argb(1f, lit), Materials.argb(1f, Materials.darken(lit, .55f)),
                light, out.solid());
        MeshFx.outline(mesh, POSE, MeshFx.outlineWidth(mat.outline(), POSE), Materials.INK, out.ink());
    }
}
