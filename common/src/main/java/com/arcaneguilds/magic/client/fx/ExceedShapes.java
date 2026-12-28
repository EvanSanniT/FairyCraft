package com.arcaneguilds.magic.client.fx;

import com.arcaneguilds.magic.client.fx.Materials.Material;
import com.arcaneguilds.magic.client.fx.Materials.Tile;
import com.arcaneguilds.magic.client.fx.MoveShapes.Frame;
import com.arcaneguilds.magic.cosmetic.ExceedLook;
import com.arcaneguilds.magic.cosmetic.ExceedLook.Tint;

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
    private static final Frame BASE = new Frame(), BODY = new Frame(), HEAD = new Frame();
    private static final ExceedMotion PORTRAIT = new ExceedMotion(3);
    private static final ExceedMotion.Input ALONE = new ExceedMotion.Input();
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

    /** The Exceed as it came, with the colours and clothes its Slayer picked (Evan, Dec 25). */
    private static Palette dressed(String slug, ExceedLook look) {
        Palette own = palette(slug);
        if (look.equals(ExceedLook.DEFAULT)) return own;
        boolean suit = look.outfit().equals(ExceedLook.OWN), hat = look.hat().equals(ExceedLook.OWN);
        int cloth = look.rgb(Tint.CLOTHES, own.outfit);
        // Without its frog suit, a hooded Exceed shows the fur under it.
        boolean hood = own.frogHood && suit && hat || look.outfit().equals("frog");
        int coat = look.rgb(Tint.COAT, own.coat);
        if (look.outfit().equals("frog")) cloth = look.rgb(Tint.CLOTHES, 0x48A848);
        if (look.outfit().equals("bunny")) cloth = look.rgb(Tint.CLOTHES, 0xF6BFD2);
        return new Palette(coat, look.rgb(Tint.BELLY, own.belly), own.earInner, cloth,
                look.clothes() == 0 ? look.outfit().equals("frog") ? 0xE86898 : look.outfit().equals("bunny") ? 0xFFF6F2 : own.outfitTrim : Materials.lighten(cloth, .45f),
                look.rgb(Tint.EYES, own.eye), own.pack && suit || look.outfit().equals("pack"), own.ribbon && suit,
                own.scar && suit, own.waistcoat && suit || look.outfit().equals("waistcoat"), hood, own.goggles && hat, own.vial && suit);
    }

    /**
     * Whether picking {@code id} instead of the Exceed's own shows, with the rest of {@code look} on. Happy wears a travel
     * pack anyway, and most have no hat to take off.
     */
    public static boolean changes(String slug, ExceedLook look, ExceedLook.Slot slot, String id) {
        if (id.equals(ExceedLook.OWN)) return false;
        if (!id.equals(ExceedLook.NONE) && !(slot == ExceedLook.Slot.OUTFIT && (id.equals("pack") || id.equals("waistcoat")))) return true;
        ExceedLook own = look.with(slot, ExceedLook.OWN);
        Palette with = dressed(slug, own.with(slot, id)), without = dressed(slug, own);
        boolean bow = without.ribbon && own.hat().equals(ExceedLook.OWN), hood = own.outfit().equals("bunny") || without.frogHood;
        return with.pack != without.pack || with.scar != without.scar || with.vial != without.vial || with.frogHood != without.frogHood
                || with.goggles != without.goggles && !hood || (with.waistcoat || with.ribbon) != (without.waistcoat || without.ribbon)
                || bow && !hood;
    }

    /** Draws an Exceed on its own with its feet at {@code frame}, for the My Look page. */
    public static void portrait(FxTarget out, Frame frame, String slug, ExceedLook look, double age, int light) {
        PORTRAIT.step(slug, ALONE, age);
        portrait(out, frame, slug, look, PORTRAIT, age, light);
    }

    /** The same in the middle of any movement. */
    static void portrait(FxTarget out, Frame frame, String slug, ExceedLook look, ExceedMotion m, double age, int light) {
        // Only its turns and hops: where it would be beside its Slayer doesn't matter here.
        place(frame, BASE, 0, 0, Math.max(0, m.y - 1.17) * (1 - m.low()), 0, m.pitch + .06, m.yaw + .25, m.roll);
        drawBody(out, turned(BASE, slug, m), slug, dressed(slug, look), look, m, age, light);
    }

    /**
     * Draws one Exceed where {@code m} has it: behind its Slayer's shoulders, beside or round them, or on the ground.
     * {@code out}'s pose must already be the Slayer's body (or root), with {@code frame} in FairyCraft body coordinates
     * (+Y up from feet at 0, shoulder ~1.46, +Z forward).
     */
    public static void draw(FxTarget out, Frame frame, String slug, ExceedLook look, ExceedMotion m, double age, int light) {
        if (out == null || frame == null || slug == null) return;
        place(frame, BASE, 0, m.x, m.y, m.z, m.pitch, m.yaw, m.roll);
        drawBody(out, turned(BASE, slug, m), slug, dressed(slug, look), look, m, age, light);
        if (m.doze > .5) zs(out, BASE, m, age);
    }

    /** Flips, spins and rolls, about the middle of the body. */
    private static Frame turned(Frame at, String slug, ExceedMotion m) {
        if (m.flip == 0 && m.spin == 0 && m.tumble == 0) return at;
        return place(at, BODY, 6.5 * PX * size(slug) * K, 0, 0, 0, m.flip, m.spin, m.tumble);
    }

    /**
     * {@code src} moved by (x, y, z) and then turned about the point {@code pivot} above its new origin. Pitch lifts the
     * nose, yaw turns towards +x and roll lowers the +x side.
     */
    private static Frame place(Frame src, Frame out, double pivot, double x, double y, double z, double pitch, double yaw, double roll) {
        src.at(x, y + pivot, z, P);
        double cp = Math.cos(pitch), sp = Math.sin(pitch), cy = Math.cos(yaw), sy = Math.sin(yaw), cr = Math.cos(roll), sr = Math.sin(roll);
        for (int k = 0; k < 3; k++) {
            double r = src.r[k] * cy - src.f[k] * sy, f = src.f[k] * cy + src.r[k] * sy, u = src.u[k];
            double up = u * cp - f * sp;
            FZ[k] = f * cp + u * sp;
            RX[k] = r * cr - up * sr;
            UY[k] = up * cr + r * sr;
        }
        return out.set(P[0] - UY[0] * pivot, P[1] - UY[1] * pivot, P[2] - UY[2] * pivot, RX, UY, FZ);
    }

    /** Two little Zs that float up from one that sleeps. */
    private static void zs(FxTarget out, Frame fr, ExceedMotion m, double age) {
        double px = PX;
        thin = .4f;
        for (int i = 0; i < 2; i++) {
            double t = age / 70 + i * .5;
            t -= Math.floor(t);
            double s = Math.sin(Math.PI * Math.min(1, t * 1.15)) * (.9 + .9 * t) * Math.min(1, (m.doze - .5) * 4);
            if (s < .08) continue;
            double x = 4.2 + t * 2.4 + Math.sin(t * 7) * .6, y = 15 + t * 8, z = 2;
            for (int e = -1; e <= 1; e += 2) box(out, fr, px, x, y + e * 1.1 * s, z, 2.4 * s, .55 * s, .5 * s, BELLY, 0xDCEBFF, MeshFx.FULL_BRIGHT);
            limb(out, fr, px, x + .9 * s, y - .9 * s, z, -1, 1, 0, .55 * s, 2.5 * s, .5 * s, BELLY, 0xDCEBFF, MeshFx.FULL_BRIGHT);
        }
        thin = 1;
    }

    // ---- Evan (Dec 16): "more like Minecraft". Every part is a box in pixel units, like vanilla mob models
    // (cat, parrot, allay): a big cube head, cube body, stubby limbs, a jointed tail and flat feather wings. ----

    /** One model pixel before {@link #K}: a 16-pixel Exceed ends up about 0.68 blocks tall. */
    private static final double PX = .0243;
    private static final double[] AX = new double[3], AY = new double[3], AZ = new double[3], HINT = new double[3];

    private static double size(String slug) {
        return "pantherlily".equals(slug) ? 1.1 : 1.0;
    }

    private static void drawBody(FxTarget out, Frame fr, String slug, Palette pal, ExceedLook look, ExceedMotion m, double age, int light) {
        double px = PX * size(slug);
        // A frog or bunny suit covers the body in its own colour.
        boolean bunny = look.outfit().equals("bunny"), suited = bunny || look.outfit().equals("frog");
        int coat = suited ? pal.outfit : pal.coat, belly = pal.belly;
        String pattern = look.pattern();
        int mark = look.rgb(Tint.MARKING, contrast(coat));
        boolean socks = pattern.equals("socks") || pattern.equals("mask");

        // Legs (2x3x2), body (5x5x4) with a belly patch.
        for (int side = -1; side <= 1; side += 2) {
            int i = side < 0 ? 0 : 1;
            reach(m.legPitch[i], m.legSpread[i], side);
            limb(out, fr, px, side * 1.25, 3, 0, REACH[0], REACH[1], REACH[2], 2, 3, 2, FUR,
                    pattern.equals("patches") && side > 0 || pattern.equals("half") && side > 0 ? mark : coat, light);
            if (socks) tip(out, fr, px, side * 1.25, 3, 0, REACH[0], REACH[1], REACH[2], 2.2, 1.6, 3.1, 2.2, mark, light);
        }
        box(out, fr, px, 0, 5.5, 0, 5, 5, 4, FUR, coat, light);
        box(out, fr, px, 0, 5.2, 2.05, 3, 3.2, .2, BELLY, bunny ? pal.outfitTrim : belly, light);
        coatOnBody(out, fr, px, pattern, mark, light);

        // Outfits: Happy's pack, vests, Carla's bow, Lily's neck cloth and shoulder plates, Nox's satchel.
        clothes(out, fr, px, look, pal, light);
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

        // Arms (1.5x4x1.5), from the shoulders.
        for (int side = -1; side <= 1; side += 2) {
            int i = side < 0 ? 0 : 1, arm = pattern.equals("patches") && side < 0 || pattern.equals("half") && side > 0 ? mark : coat;
            double y = 7.8 - .2 * m.carry, z = .4 * m.carry;
            reach(m.armPitch[i], m.armSpread[i], side);
            limb(out, fr, px, side * 3.2, y, z, REACH[0], REACH[1], REACH[2], 1.5, 4, 1.5, FUR, arm, light);
            if (socks) tip(out, fr, px, side * 3.2, y, z, REACH[0], REACH[1], REACH[2], 1.7, 2.6, 4.1, 1.7, mark, light);
        }
        if (m.fish > 0) {
            // Held up to the mouth, tail to the side, and shorter with every bite.
            double left = 4.6 * m.fish, x = 2.3 - left / 2;
            box(out, fr, px, x, 8.3, 4.9, left, 1.9, 1, CLOTH, 0xF08A5A, light);
            box(out, fr, px, x, 7.8, 4.95, left * .9, .7, 1.05, BELLY, 0xF2F4EE, light);
            box(out, fr, px, 2.8, 8.3, 4.9, .9, 2.8, .7, CLOTH, 0xC8603C, light);
        }

        // Head (7x6x6), muzzle, nose, eyes.
        int headColor = suited ? pal.coat : pal.frogHood && look.coat() == 0 ? 0xFADEC8 : coat;
        double hy = 11, neck = 8.2 * px * K;
        Frame hd = place(fr, HEAD, neck, 0, 0, 0, m.headPitch, m.headYaw, m.headRoll);
        box(out, hd, px, 0, hy, 0, 7, 6, 6, FUR, headColor, light);
        box(out, hd, px, 0, hy - 1.6, 3.2, 3, 1.8, .9, BELLY, belly, light);
        box(out, hd, px, 0, hy - .8, 3.7, 1, .7, .3, CLOTH, pal.earInner, light);
        // Inside a hood only the face shows it.
        coatOnHead(out, hd, px, hy, pattern, suited ? look.rgb(Tint.MARKING, contrast(headColor)) : mark, light);
        for (int side = -1; side <= 1; side += 2) {
            // A shut eye is a line, a little lower.
            box(out, hd, px, side * 1.8, hy + .2 + .3 * m.eyes, 3.05, 1.2 + .3 * Math.max(0, .5 - m.eyes), Math.max(.4, 1.8 * m.eyes), .2, CLOTH,
                    m.eyes < .3 ? Materials.darken(pal.eye, .7f) : pal.eye, light);
            if (m.eyes > .55) box(out, hd, px, side * 1.6, hy + .4 + .6 * m.eyes, 3.12, .5, .5, .1, BELLY, 0xFFFFFF, light);
        }
        if (pal.scar) box(out, hd, px, 1.8, hy + .4, 3.2, .4, 2.8, .1, CLOTH, pal.outfitTrim, light);

        if (pal.frogHood) {
            // Frosch's frog suit: a hood box over the head with two frog eyes on top.
            box(out, hd, px, 0, hy + .7, -.4, 7.8, 6.4, 6, CLOTH, suited ? pal.outfit : pal.coat, light);
            for (int side = -1; side <= 1; side += 2) {
                box(out, hd, px, side * 2.2, hy + 4.4, 1, 2.2, 2, 2.2, BELLY, 0xFFFCE0, light);
                box(out, hd, px, side * 2.2, hy + 4.4, 2.15, 1, 1, .1, CLOTH, 0x1A2018, light);
            }
        } else if (bunny) {
            bunnyHood(out, hd, px, hy, look, pal, age, light);
        } else {
            // Ears (2x2x1), Volt's are taller, with a lighter inside.
            double earH = "volt".equals(slug) ? 3 : 2;
            int earColor = "volt".equals(slug) && look.coat() == 0 ? 0xFFE65A : coat;
            for (int side = -1; side <= 1; side += 2) {
                boolean marked = pattern.equals("mask") || (pattern.equals("patches") || pattern.equals("half")) && side > 0;
                int i = side < 0 ? 0 : 1;
                double lean = side * m.earOut[i], back = -m.earBack[i];
                limb(out, hd, px, side * 2.4, hy + 3, 0, lean, 1, back, 2, earH, 1.2, FUR, marked ? mark : earColor, light);
                limb(out, hd, px, side * 2.4, hy + 3.2, .65, lean, 1, back, 1, earH - .8, .1, BELLY, pal.earInner, light);
            }
            if (pal.goggles) {
                box(out, hd, px, 0, hy + 2.2, 0, 7.4, 1, 6.4, CLOTH, pal.outfit, light);
                for (int side = -1; side <= 1; side += 2) {
                    box(out, hd, px, side * 1.7, hy + 2.3, 3.2, 2, 1.6, .6, METAL, 0xC8A038, light);
                    box(out, hd, px, side * 1.7, hy + 2.3, 3.5, 1.3, 1, .1, CLOTH, pal.outfitTrim, light);
                }
            }
            if (pal.ribbon && look.hat().equals(ExceedLook.OWN)) {
                box(out, hd, px, 2.6, hy + 2.8, .6, 1.6, 1.2, .6, CLOTH, pal.outfitTrim, light);
                box(out, hd, px, 3.9, hy + 2.8, .6, 1.2, 1.4, .6, CLOTH, pal.outfitTrim, light);
            }
        }

        thin = .55f;
        hat(out, hd, px, hy, look, light);
        neck(out, fr, px, look, light);
        thin = .3f;
        face(out, hd, px, hy, look, light);
        thin = 1;

        // Tail: three 1x1 cubes curling up behind, the last one in the accent colour.
        double wag = Math.sin(m.tailPhase) * m.tailWag;
        if (bunny) box(out, fr, px, wag * .2, 4.2, -2.9, 2.6, 2.6, 2.2, BELLY, pal.outfitTrim, light);       // a cotton tail over its own
        for (int i = 0; i < 3 && !bunny; i++) {
            int c = i == 2 ? (pal.frogHood ? pal.outfitTrim : "volt".equals(slug) && look.coat() == 0 ? 0xFFE65A : belly) : coat;
            if (pattern.equals("mask") || pattern.equals("stripes") && i != 1 || pattern.equals("half") && i > 0) c = mark;
            // Each piece follows the one before it.
            box(out, fr, px, Math.sin(m.tailPhase - i * .5) * m.tailWag * i * .7, 4 + i * (1.3 + m.tailLift), -2.6 - i * (1.1 - .25 * Math.max(0, m.tailLift)), 1.1, 1.1, 1.6, FUR, c, light);
        }

        // Aera. Wide and beating when carrying, open and fluttering while hovering, folded on the ground.
        wings(out, fr, px, look, m, light);
    }

    private static final double[] REACH = new double[3];

    /** Which way an arm or a leg points: 0 hangs down, half pi is ahead, pi is up; spread goes out to its side. */
    private static void reach(double pitch, double spread, int side) {
        double c = Math.cos(spread);
        REACH[0] = side * Math.sin(spread);
        REACH[1] = -c * Math.cos(pitch);
        REACH[2] = c * Math.sin(pitch);
    }

    /** The hood of a bunny suit: two long ears, one with a fold in it, buttons down the front and big soft feet. */
    private static void bunnyHood(FxTarget out, Frame fr, double px, double hy, ExceedLook look, Palette pal, double age, int light) {
        int c = pal.outfit, pale = pal.outfitTrim;
        // the hood lies round the face, open at the front
        box(out, fr, px, 0, hy + .3, -.5, 7.9, 6.7, 5.9, CLOTH, c, light);
        box(out, fr, px, 0, hy + 3.3, 2.6, 7.9, .9, 1, CLOTH, pale, light);
        for (int side = -1; side <= 1; side += 2) {
            box(out, fr, px, side * 3.6, hy + .3, 2.6, .8, 5.6, 1, CLOTH, pale, light);
            box(out, fr, px, side * 1.3, .5, .6, 2.5, 1.2, 3.4, BELLY, pale, light);
        }
        for (int i = 0; i < 2; i++) box(out, fr, px, 0, 6.6 - i * 1.6, 2.25, .7, .7, .3, CLOTH, Materials.darken(c, .7f), light);
        // a hat sits between the ears
        double sway = Math.sin(age * .13) * .06, lean = look.hat().equals(ExceedLook.OWN) || look.hat().equals(ExceedLook.NONE) ? .12 : .4;
        int inside = Materials.lighten(Materials.darken(c, .82f), .2f);
        limb(out, fr, px, -1.9, hy + 3.4, -.4, -lean, 1, -.1 + sway, 1.9, 6.2, 1.1, CLOTH, c, light);
        limb(out, fr, px, -1.95, hy + 3.9, .16, -lean, 1, -.1 + sway, 1, 4.8, .3, BELLY, inside, light);
        limb(out, fr, px, 1.9, hy + 3.4, -.4, lean, 1, -.1 - sway, 1.9, 3.7, 1.1, CLOTH, c, light);
        limb(out, fr, px, 1.95, hy + 3.9, .16, lean, 1, -.1 - sway, 1, 2.9, .3, BELLY, inside, light);
        double tipX = 1.9 + lean * 3.4;
        limb(out, fr, px, tipX, hy + 6.9, -.6, .75, -.55, .35, 1.8, 2.8, 1.1, CLOTH, c, light);
    }

    private static void wings(FxTarget out, Frame fr, double px, ExceedLook look, ExceedMotion m, int light) {
        boolean grand = look.wings().equals("grand"), carry = m.wingSize > .5, open = m.wingOpen > .5;
        double o = Math.clamp(m.wingOpen, 0, 1), big = Math.clamp(m.wingSize, 0, 1), back = m.wingSweep, beat = m.beat(0) * o;
        double span = ExceedMotion.mix(5, ExceedMotion.mix(grand ? 11 : 9, 16, big), o);
        for (int side = -1; side <= 1; side += 2) {
            switch (look.wings()) {
                case "butterfly" -> {
                    // A tall upper wing and a round lower one, with a pale spot on each.
                    int c = look.rgb(Tint.WINGS, 0x8A6BE8), pale = Materials.lighten(c, .55f);
                    double up = .9 - .15 * o + beat * .8, out1 = .25 + .65 * o, z = -.4 - back, low = -.45 + m.beat(.6) * o * .6;
                    panel(out, fr, px, side, 8.5, out1, up, z, span * .5, span * .72, c, light);
                    panel(out, fr, px, side, 8.6, out1, up, z - .02, span * .2, span * .5, pale, light);
                    panel(out, fr, px, side, 7, out1, low, z, span * .4, span * .5, Materials.darken(c, .85f), light);
                    panel(out, fr, px, side, 7, out1, low, z - .02, span * .16, span * .34, pale, light);
                }
                case "dragonfly" -> {
                    int c = look.rgb(Tint.WINGS, 0xBFF3EE);
                    for (int f = 0; f < 2; f++)
                        panel(out, fr, px, side, 8 - f * 1.2, ExceedMotion.mix(.2, 1, o), ExceedMotion.mix(-.5, .35, o) - f * .55 + (f == 0 ? beat : -beat), ExceedMotion.mix(-1, -.3, o) - back,
                                carry ? 2.6 : 2, span * (1 - f * .18), f == 0 ? c : Materials.darken(c, .9f), light);
                }
                case "dragon" -> {
                    // Three fingers of bone with skin between them.
                    int c = look.rgb(Tint.WINGS, 0xA83240), bone = Materials.darken(c, .6f);
                    for (int f = 0; f < 3; f++) {
                        double dx = ExceedMotion.mix(.25, .95 - f * .12, o), dy = ExceedMotion.mix(-.2, .7, o) + m.beat(f * .35) * o - f * .55, dz = ExceedMotion.mix(-1, -.35, o) - back;
                        panel(out, fr, px, side, 8.4 - f * .5, dx, dy - .2, dz, (carry ? 5 : 3.4), span * (.86 - f * .14), c, light);
                        limb(out, fr, px, side * 1.2, 8.8 - f * .5, -2.35, side * dx, dy + .12, dz, .9, span * (1 - f * .14), .9, BELLY, bone, light);
                    }
                }
                default -> {
                    // Flat feather panels from the upper back, white unless coloured.
                    int c = look.rgb(Tint.WINGS, 0xFFFFFF), under = look.wingColour() == 0 ? 0xEDE7DE : Materials.darken(c, .88f);
                    int panels = (carry ? 3 : open ? 2 : 1) + (grand ? 2 : 0);
                    for (int f = 0; f < panels; f++) {
                        double frac = panels == 1 ? 0 : f / (double) (panels - 1);
                        double dx = side * ExceedMotion.mix(.25, .9 - frac * .25, o);
                        // The outer feathers follow the first.
                        double dy = ExceedMotion.mix(-.4 - (grand ? frac * .4 : 0), (grand ? .75 : .45) + m.beat(frac * .7) - frac * (grand ? 1.2 : .55), o);
                        double dz = ExceedMotion.mix(-1, -.35 - frac * .15, o) - back;
                        double len = span * (1 - frac * (grand ? .45 : .25)) * (grand ? 1.12 : 1);
                        feather(out, fr, px, side * 1.2, 8 - frac, -2.3, dx, dy, dz, (carry ? 4 : 3) - frac, len, f == 0 ? c : under, light);
                    }
                }
            }
        }
    }

    private static void panel(FxTarget out, Frame fr, double px, int side, double y, double dx, double dy, double dz,
                              double width, double len, int lit, int light) {
        feather(out, fr, px, side * 1.2, y, -2.3, side * dx, dy, dz, width, len, lit, light);
    }

    // ---- What a Slayer picks on the My Look page (Evan, Dec 25) ----

    /** A pattern colour that shows up on this coat. */
    private static int contrast(int coat) {
        double bright = (coat >> 16 & 255) * .3 + (coat >> 8 & 255) * .59 + (coat & 255) * .11;
        return bright > 90 ? Materials.darken(coat, .55f) : Materials.lighten(coat, .55f);
    }

    /** Fur of another colour lying flat on the coat: a box a little bigger than what it covers, without an ink line. */
    private static void fur(FxTarget out, Frame fr, double px, double x, double y, double z, double w, double h, double d, int lit, int light) {
        fr.at(x * px * K, y * px * K, z * px * K, P);
        orient(fr.f, fr.u);
        POSE.origin(P[0], P[1], P[2]).axes(AX, AY, AZ).scale(w * px * K, h * px * K, d * px * K);
        MeshFx.body(SLAB, POSE, FUR.tile(), Materials.argb(1f, lit), Materials.argb(1f, Materials.darken(lit, .55f)), light, out.solid());
    }

    /** The end of a limb, from pixel {@code from} to {@code to} along it, in another colour. */
    private static void tip(FxTarget out, Frame fr, double px, double x, double y, double z, double dx, double dy, double dz,
                            double w, double from, double to, double d, int lit, int light) {
        double l = Math.sqrt(dx * dx + dy * dy + dz * dz), k = from / l;
        limb(out, fr, px, x + dx * k, y + dy * k, z + dz * k, dx, dy, dz, w, to - from, d, FUR, lit, light);
    }

    private static void coatOnBody(FxTarget out, Frame fr, double px, String pattern, int c, int light) {
        switch (pattern) {
            case "stripes" -> {
                for (int i = 0; i < 3; i++) fur(out, fr, px, 0, 4 + i * 1.6, 0, 5.14, .7, 4.14, c, light);
            }
            case "spots" -> {
                double[][] at = {{-2.05, 6.9, .7}, {2.05, 5.1, -.5}, {-2.05, 4.3, -1.1}, {1.2, 7, -1.55}, {-1, 5.5, -1.55}, {1.4, 3.9, -1.55}};
                for (double[] s : at) fur(out, fr, px, s[0], s[1], s[2], 1.1, 1.1, 1.1, c, light);
            }
            case "patches" -> fur(out, fr, px, -1.4, 6.5, -.75, 2.4, 3.1, 2.7, c, light);
            case "half" -> fur(out, fr, px, 1.28, 5.5, 0, 2.6, 5.1, 4.08, c, light);
            case "star" -> star(out, fr, px, 0, 5.9, -2.05, c, light);
            default -> {}
        }
    }

    private static void coatOnHead(FxTarget out, Frame fr, double px, double hy, String pattern, int c, int light) {
        switch (pattern) {
            case "stripes" -> {
                for (int i = -1; i <= 1; i++) fur(out, fr, px, i * 1.5, hy + 2.35, 0, .7, i == 0 ? 1.9 : 1.4, 6.14, c, light);
                fur(out, fr, px, 0, hy - .4, -.6, 7.14, .7, 2.2, c, light);
                fur(out, fr, px, 0, hy - 1.9, -.6, 7.14, .7, 2.2, c, light);
            }
            case "spots" -> {
                double[][] at = {{-3.05, hy + .8, -1}, {3.05, hy - .9, .4}, {.2, hy + 2.55, .8}, {-1.5, hy + 2.55, -1.6}, {1.6, hy + .6, -2.55}, {-1.2, hy - 1, -2.55}};
                for (double[] s : at) fur(out, fr, px, s[0], s[1], s[2], 1.1, 1.1, 1.1, c, light);
            }
            case "patches" -> fur(out, fr, px, 1.8, hy + 1.35, 0, 3.55, 3.45, 6.14, c, light);
            case "mask" -> fur(out, fr, px, 0, hy - .3, 1.9, 5.4, 4.6, 2.35, c, light);
            case "blaze" -> {
                fur(out, fr, px, 0, hy + 1.2, 0, 1.3, 3.8, 6.14, c, light);
                fur(out, fr, px, 0, hy - 1.7, 1.9, 4.4, 2.2, 2.35, c, light);
            }
            case "half" -> fur(out, fr, px, 1.78, hy, 0, 3.6, 6.1, 6.1, c, light);
            case "star" -> star(out, fr, px, 0, hy + 1.9, 3.02, c, light);
            default -> {}
        }
    }

    /** A little four-pointed star lying on the fur. */
    private static void star(FxTarget out, Frame fr, double px, double x, double y, double z, int c, int light) {
        fur(out, fr, px, x, y, z, 2.4, .7, .12, c, light);
        fur(out, fr, px, x, y, z, .7, 2.4, .12, c, light);
        fur(out, fr, px, x, y, z, 1.3, 1.3, .14, c, light);
    }

    private static void clothes(FxTarget out, Frame fr, double px, ExceedLook look, Palette pal, int light) {
        switch (look.outfit()) {
            case "armour" -> {
                int steel = look.rgb(Tint.CLOTHES, 0x9AA6B8), gold = 0xDCA62E;
                box(out, fr, px, 0, 6.2, 0, 5.6, 3.8, 4.6, METAL, steel, light);
                box(out, fr, px, 0, 6.4, 2.35, 1.4, 1.4, .3, METAL, gold, light);
                box(out, fr, px, 0, 4, 0, 5.8, .8, 4.8, CLOTH, 0x5A3A28, light);
                for (int side = -1; side <= 1; side += 2) box(out, fr, px, side * 3.3, 7.9, 0, 2, 1.6, 3.2, METAL, steel, light);
            }
            case "sword" -> {
                int hilt = look.rgb(Tint.CLOTHES, 0x8A2840);
                limb(out, fr, px, -2.4, 9.4, -2.5, .62, -1, 0, 1.2, 8, .5, METAL, 0xD4DCE8, light);
                limb(out, fr, px, -3.2, 10.7, -2.5, .62, -1, 0, .8, 1.6, .8, CLOTH, hilt, light);
                limb(out, fr, px, -3.9, 9, -2.5, 1, .62, 0, .8, 3, .9, METAL, 0xDCA62E, light);
                limb(out, fr, px, -2.7, 8, 2.2, .72, -1, 0, .9, 5.6, .3, CLOTH, hilt, light);
            }
            case "fish" -> {
                int c = look.rgb(Tint.CLOTHES, 0x6FB4D8);
                box(out, fr, px, .3, 6.2, -2.9, 6.2, 2.2, 1.4, CLOTH, c, light);
                box(out, fr, px, .3, 5.6, -2.95, 5.4, .9, 1.44, BELLY, 0xF2F4EE, light);
                box(out, fr, px, -3.5, 6.2, -2.9, 1.2, 3.2, .8, CLOTH, Materials.darken(c, .75f), light);
                box(out, fr, px, 2.5, 6.6, -3.62, .6, .6, .1, CLOTH, 0x1E2634, light);
                limb(out, fr, px, -2.6, 8, 2.15, .62, -1, 0, .8, 5.4, .3, CLOTH, 0x7A5A3A, light);
            }
            case "mantle" -> {
                int c = look.rgb(Tint.CLOTHES, 0xA02838);
                box(out, fr, px, 0, 7.9, 0, 6, 1.4, 5, BELLY, 0xF7F3EA, light);
                for (int side = -1; side <= 1; side += 2)
                    limb(out, fr, px, side * 1.9, 7.6, -2.5, side * .12, -1, -.18, 2.6, 6.4, .5, CLOTH, c, light);
                for (int side = -1; side <= 1; side += 2)
                    limb(out, fr, px, side * 2.6, 1.8, -3.6, side * .12, -1, -.18, 2.8, .9, .7, BELLY, 0xF7F3EA, light);
                box(out, fr, px, 0, 7.6, 2.6, 1.3, 1.3, .4, METAL, 0xDCA62E, light);
            }
            default -> {}
        }
    }

    private static void hat(FxTarget out, Frame fr, double px, double hy, ExceedLook look, int light) {
        double top = hy + 3;
        switch (look.hat()) {
            case "straw" -> {
                int c = 0xE8C878;
                box(out, fr, px, 0, top + .5, 0, 10, .7, 9, BELLY, c, light);
                box(out, fr, px, 0, top + 1.8, 0, 5.4, 2.2, 5, BELLY, c, light);
                box(out, fr, px, 0, top + 1.2, 0, 5.7, .8, 5.3, CLOTH, look.rgb(Tint.CLOTHES, 0xC03038), light);
            }
            case "beanie" -> {
                int c = look.rgb(Tint.CLOTHES, 0x2FA7A0);
                box(out, fr, px, 0, top + .2, -.2, 7.5, 1.3, 6.6, CLOTH, Materials.lighten(c, .4f), light);
                box(out, fr, px, 0, top + 1.4, -.2, 5, 1.6, 5, CLOTH, c, light);
                box(out, fr, px, 0, top + 2.8, -.2, 1.6, 1.5, 1.6, BELLY, 0xFBF8F2, light);
            }
            case "bow" -> {
                int c = look.rgb(Tint.CLOTHES, 0xE0487C);
                for (int side = -1; side <= 1; side += 2) box(out, fr, px, side * 1.7, top + .9, 1, 2.2, 2, .9, CLOTH, c, light);
                box(out, fr, px, 0, top + .9, 1.1, 1.2, 1.2, 1.1, CLOTH, Materials.darken(c, .7f), light);
            }
            case "goggles" -> {
                box(out, fr, px, 0, hy + 2.2, 0, 7.4, 1, 6.4, CLOTH, look.rgb(Tint.CLOTHES, 0x5A3A28), light);
                for (int side = -1; side <= 1; side += 2) {
                    box(out, fr, px, side * 1.7, hy + 2.3, 3.2, 2, 1.6, .6, METAL, 0xC8A038, light);
                    box(out, fr, px, side * 1.7, hy + 2.3, 3.5, 1.3, 1, .1, CLOTH, 0x7FE4F4, light);
                }
            }
            case "flowers" -> {
                box(out, fr, px, 0, top + .1, 0, 7.4, .7, 6.4, CLOTH, 0x4CA858, light);
                int[] petals = {0xF29CC0, 0xFBF8F2, 0xF6CC48, 0xC3A2EA, 0xF29CC0, 0xFBF8F2};
                double[][] at = {{0, 3.3}, {-2.6, 3}, {2.6, 3}, {-3.7, 0}, {3.7, 0}, {0, -3.3}};
                for (int i = 0; i < at.length; i++) {
                    int c = look.clothes() == 0 ? petals[i] : i % 2 == 0 ? look.rgb(Tint.CLOTHES, 0) : 0xFBF8F2;
                    box(out, fr, px, at[i][0], top + .5, at[i][1], 1.5, 1.5, 1, BELLY, c, light);
                    box(out, fr, px, at[i][0], top + .5, at[i][1], .6, .6, 1.2, BELLY, 0xEE8E3A, light);
                }
            }
            case "wizard" -> {
                int c = look.rgb(Tint.CLOTHES, 0x4A3A9A);
                box(out, fr, px, 0, top + .5, 0, 9.6, .7, 8.8, CLOTH, c, light);
                box(out, fr, px, 0, top + 1.3, 0, 5.4, 1.1, 5.2, CLOTH, 0xDCA62E, light);
                box(out, fr, px, 0, top + 2.6, -.1, 4.8, 1.9, 4.6, CLOTH, c, light);
                box(out, fr, px, .3, top + 4.2, -.4, 3.2, 1.7, 3.1, CLOTH, c, light);
                box(out, fr, px, .9, top + 5.6, -.9, 1.8, 1.5, 1.8, CLOTH, c, light);
                box(out, fr, px, 1.8, top + 6.3, -1.4, 1.1, 1.1, 1.1, BELLY, 0xF6CC48, light);
            }
            case "top_hat" -> {
                int c = look.rgb(Tint.CLOTHES, 0x2A2C38);
                box(out, fr, px, 0, top + .5, 0, 7.8, .7, 7, CLOTH, c, light);
                box(out, fr, px, 0, top + 2.8, 0, 4.8, 4, 4.6, CLOTH, c, light);
                box(out, fr, px, 0, top + 1.4, 0, 5.1, .9, 4.9, CLOTH, 0xB52C38, light);
            }
            case "horns" -> {
                int c = look.rgb(Tint.CLOTHES, 0xE8DCC0);
                for (int side = -1; side <= 1; side += 2) {
                    limb(out, fr, px, side * 1.1, top - .3, 1, side * .35, 1, -.35, 1.3, 2.8, 1.3, BELLY, c, light);
                    limb(out, fr, px, side * 2, top + 2.1, .1, side * .1, .8, -1, .8, 2.4, .8, BELLY, Materials.lighten(c, .3f), light);
                }
            }
            case "crown" -> {
                int c = look.rgb(Tint.CLOTHES, 0xF0C040);
                box(out, fr, px, 0, top + .7, 0, 7.3, 1.5, 6.3, BELLY, c, light);
                for (int i = -1; i <= 1; i++) {
                    double high = i == 0 ? 2.4 : 1.8;
                    box(out, fr, px, i * 2.9, top + 1.4 + high / 2, 2.7, 1.3, high, .8, BELLY, c, light);
                    box(out, fr, px, i * 2.9, top + 1.4 + high / 2, -2.7, 1.3, high, .8, BELLY, c, light);
                    box(out, fr, px, i * 2.4, top + .7, 3.2, 1, 1, .3, BELLY, i == 0 ? 0xD8304A : 0x3F8FE0, light);
                }
            }
            case "halo" -> {
                int c = look.rgb(Tint.CLOTHES, 0xFFE68A);
                int bright = MeshFx.FULL_BRIGHT;
                for (int side = -1; side <= 1; side += 2) {
                    box(out, fr, px, 0, top + 4, side * 2.6, 4, .7, .8, BELLY, c, bright);
                    box(out, fr, px, side * 2.8, top + 4, 0, .8, .7, 3.6, BELLY, c, bright);
                    box(out, fr, px, side * 2.3, top + 4, 2.1, .8, .7, .8, BELLY, c, bright);
                    box(out, fr, px, side * 2.3, top + 4, -2.1, .8, .7, .8, BELLY, c, bright);
                }
            }
            default -> {}
        }
    }

    private static void face(FxTarget out, Frame fr, double px, double hy, ExceedLook look, int light) {
        double z = 3.4, y = hy + .5;
        switch (look.face()) {
            case "glasses" -> {
                int c = 0x3A2A20;
                for (int side = -1; side <= 1; side += 2) {
                    for (int e = -1; e <= 1; e += 2) {
                        box(out, fr, px, side * 1.8, y + e * 1.2, z, 2.6, .35, .3, METAL, c, light);
                        box(out, fr, px, side * 1.8 + e * 1.15, y, z, .35, 2.4, .3, METAL, c, light);
                    }
                    box(out, fr, px, side * 3.6, y + .3, 1.7, .3, .4, 3.6, METAL, c, light);
                }
                box(out, fr, px, 0, y + .3, z, 1.1, .35, .3, METAL, c, light);
            }
            case "shades" -> {
                box(out, fr, px, 0, y + .8, z, 6.6, .5, .3, CLOTH, 0x16181E, light);
                for (int side = -1; side <= 1; side += 2) {
                    box(out, fr, px, side * 1.8, y, z, 2.6, 1.9, .3, CLOTH, 0x16181E, light);
                    fur(out, fr, px, side * 1.8 - .5, y + .4, z + .17, .8, .4, .06, 0x8CA4C0, light);
                    box(out, fr, px, side * 3.6, y + .7, 1.7, .3, .4, 3.6, CLOTH, 0x16181E, light);
                }
            }
            case "eye_patch" -> {
                box(out, fr, px, 1.8, y, z - .1, 2.2, 2.2, .3, CLOTH, 0x1E1A22, light);
                box(out, fr, px, 0, y + 1.2, 0, 7.2, .5, 6.2, CLOTH, 0x1E1A22, light);
            }
            case "monocle" -> {
                for (int e = -1; e <= 1; e += 2) {
                    box(out, fr, px, -1.8, y + e * 1.2, z, 2.6, .4, .3, METAL, 0xDCA62E, light);
                    box(out, fr, px, -1.8 + e * 1.15, y, z, .4, 2.4, .3, METAL, 0xDCA62E, light);
                }
                box(out, fr, px, -3.1, y - 2.4, z - .2, .25, 2.6, .25, METAL, 0xDCA62E, light);
            }
            default -> {}
        }
    }

    private static void neck(FxTarget out, Frame fr, double px, ExceedLook look, int light) {
        switch (look.neck()) {
            case "scarf" -> {
                int c = look.rgb(Tint.CLOTHES, 0xF4EFE6);
                box(out, fr, px, 0, 7.9, .1, 6, 1.4, 5.2, CLOTH, c, light);
                limb(out, fr, px, 1.6, 7.6, 2.7, .1, -1, .12, 1.6, 3.6, .5, CLOTH, Materials.darken(c, .86f), light);
                limb(out, fr, px, -1.7, 7.7, -2.7, -.3, -1, -.5, 1.6, 4.4, .5, CLOTH, c, light);
            }
            case "bell" -> {
                box(out, fr, px, 0, 7.9, 0, 5.5, .8, 4.5, CLOTH, look.rgb(Tint.CLOTHES, 0xC03038), light);
                box(out, fr, px, 0, 7.1, 2.7, 1.5, 1.5, 1.2, METAL, 0xF0C040, light);
                box(out, fr, px, 0, 6.7, 3.32, .8, .3, .1, CLOTH, 0x4A3310, light);
            }
            case "bow_tie" -> {
                int c = look.rgb(Tint.CLOTHES, 0x3558C4);
                for (int side = -1; side <= 1; side += 2) box(out, fr, px, side * 1.2, 7.7, 2.5, 1.7, 1.5, .5, CLOTH, c, light);
                box(out, fr, px, 0, 7.7, 2.6, .8, .8, .6, CLOTH, Materials.darken(c, .7f), light);
            }
            case "medal" -> {
                int c = look.rgb(Tint.CLOTHES, 0x3558C4);
                for (int side = -1; side <= 1; side += 2) limb(out, fr, px, side * 1.8, 8.1, 2.3, side * -.55, -1, .05, .8, 2.7, .3, CLOTH, c, light);
                box(out, fr, px, 0, 5.3, 2.55, 1.8, 1.8, .4, METAL, 0xF0C040, light);
                fur(out, fr, px, 0, 5.3, 2.77, .8, .8, .06, 0xFFF3C0, light);
            }
            default -> {}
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

    /** Small things get a finer ink line, or the line would hide them. */
    private static float thin = 1;

    private static void cel(FxTarget out, FxMesh mesh, Material mat, int lit, int light) {
        MeshFx.body(mesh, POSE, mat.tile(), Materials.argb(1f, lit), Materials.argb(1f, Materials.darken(lit, .55f)),
                light, out.solid());
        MeshFx.outline(mesh, POSE, MeshFx.outlineWidth(mat.outline() * thin, POSE), Materials.INK, out.ink());
    }
}
