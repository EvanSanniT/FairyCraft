package com.arcaneguilds.magic.client.fx;

import com.arcaneguilds.magic.client.fx.MoveShapes.Frame;
import com.arcaneguilds.magic.kit.ArsenalEntry.Kind;
import net.minecraft.world.phys.Vec3;

/**
 * Step 3.9a: the Legendary items' signature looks, built from Evan's favourite pieces: the Roars' pixel flames
 * (Step33Shapes.risingPuff) and the step 3.8b weapon looks (slash ribbons, star flashes, drawn blades).
 */
public final class Step39Shapes {
    private static final FxPose POSE = new FxPose();
    private static final FxMesh RING = Primitives.ring(1, .05, 32, 3);
    private static final FxMesh CARD = Primitives.slab(1, 1, 1);
    private static final double TAU = Math.PI * 2;
    private static final int HOT = 0xFFFDF2;
    private static final double[] A = new double[3], B = new double[3];
    private static final int ARC_POINTS = 14;
    private static final double[] ARC = new double[3 * (ARC_POINTS + 1)];

    private Step39Shapes() {}

    private static Vec3 at(Frame fr, double x, double y, double z) {
        fr.at(x, y, z, A);
        return new Vec3(A[0], A[1], A[2]);
    }

    /**
     * Nakagami Starlight (Requip, Legendary): one enormous crescent of starlight sweeping out along the lane, white at
     * its heart and violet at its rim, shedding white pixel sparks. {@code z} is how far the front has gone.
     */
    public static void nakagamiStarlight(FxCanvas c, Frame fr, double z, double age, int rgb, boolean low) {
        double front = Math.max(1, z);
        float fade = (float) Math.clamp(1.5 - age / 20, 0, 1);
        double half = 3.4 + .08 * front;
        for (int k = 0; k <= ARC_POINTS; k++) {
            double t = k / (double) ARC_POINTS, side = (t - .5) * 2 * half;
            // A crescent: the tips trail behind the middle.
            Vec3 p = at(fr, side, .9 + .6 * Math.sin(Math.PI * t), front - 1.4 * (1 - Math.sin(Math.PI * t)));
            ARC[k * 3] = p.x;
            ARC[k * 3 + 1] = p.y;
            ARC[k * 3 + 2] = p.z;
        }
        int rim = Materials.lighten(rgb, .1f);
        Trails.ribbon(ARC, ARC_POINTS + 1, 1.8, 0xB89CFF, fade * .45f, c.glow());
        Trails.ribbon(ARC, ARC_POINTS + 1, 1.2, rim, fade * .6f, c.glow());
        // Both directions from the middle, so the ribbon tapers to both tips.
        ribbonFromMiddle(c, .7, HOT, fade * .95f);
        int sparks = low ? 10 : 26;
        for (int i = 0; i < sparks; i++) {
            double t = frac(i * .618 + age * .02), side = (t - .5) * 2 * half;
            double back = front - 1 - frac(i * .37 + age * .07) * Math.min(front, 6);
            Vec3 p = at(fr, side * .85, .7 + (i % 4) * .3, Math.max(.5, back));
            Step33Shapes.risingPuff(c, i % 2 == 0 ? "white" : "fairy", i % 2 == 0 ? rgb : 0xB89CFF, i % 3 == 0, p.x, p.y, p.z,
                    .42 + .16 * (i % 2), Math.PI, fade * .9f);
        }
        if (age < 8) star(c, at(fr, 0, 1.1, .8), fr.f, 2.0, (float) (1 - age / 8), rim);
    }

    private static void ribbonFromMiddle(FxCanvas c, double width, int rgb, float alpha) {
        int mid = ARC_POINTS / 2;
        double[] half = new double[3 * (mid + 1)];
        for (int side = -1; side <= 1; side += 2) {
            for (int k = 0; k <= mid; k++) System.arraycopy(ARC, (mid + side * k) * 3, half, k * 3, 3);
            Trails.ribbon(half, mid + 1, width, rgb, alpha, c.glow());
        }
    }

    /**
     * Royal Judgement (Guns, Legendary): a charged royal beam, gold with a white core, crowned by spinning seal rings
     * along its length and gold pixel sparks where it runs.
     */
    public static void royalJudgement(FxCanvas c, Frame fr, double z, double age, int rgb, boolean low) {
        double front = Math.max(1, z);
        float fade = (float) Math.clamp(1.5 - age / 12, 0, 1);
        Vec3 a = at(fr, 0, 0, .6), b = at(fr, 0, 0, front);
        Trails.layeredBeam(a.x, a.y, a.z, b.x, b.y, b.z, .36 * fade + .06, Materials.argb(fade, HOT),
                Materials.lighten(rgb, .1f), false, 0, 8, c.glow());
        int rings = low ? 2 : 4;
        for (int i = 0; i < rings; i++) {
            double along = .8 + (front - .8) * (i + .5) / rings;
            Vec3 p = at(fr, 0, 0, along);
            POSE.origin(p.x, p.y, p.z).aim(fr.f[0], fr.f[1], fr.f[2]).roll(age * .3 + i).scale(.85 + .2 * i);
            MeshFx.glow(RING, POSE, Materials.argb(fade * .75f, rgb), c.glow());
        }
        int sparks = low ? 8 : 20;
        for (int i = 0; i < sparks; i++) {
            double along = .8 + (front - .8) * frac(i * .618 + age * .05);
            double ang = i * 2.4 + age * .3;
            Vec3 p = at(fr, Math.cos(ang) * .55, Math.sin(ang) * .55, along);
            Step33Shapes.risingPuff(c, i % 3 == 0 ? "white" : "gold", rgb, i % 2 == 0, p.x, p.y, p.z, .36, Math.PI, fade * .9f);
        }
        if (age < 8) star(c, a, fr.f, 1.8, (float) (1 - age / 8), rgb);
    }

    /**
     * Armadura Fairy: Fairy Blade Rain (Requip, Legendary): glowing swords fall point-first over the area in waves
     * and land in bursts of pink and white pixel flames. The frame sits on the target ground; {@code size} = radius.
     */
    public static void fairyBladeRain(FxCanvas c, Frame fr, double size, double age, int duration, int rgb, boolean low) {
        int blades = low ? 8 : 20;
        double fallTicks = 6;
        for (int i = 0; i < blades; i++) {
            double start = (i % 5) * 4 + 2 * frac(i * .37);
            double t = (age - start) / fallTicks;
            if (t < 0 || t > 2.2) continue;
            double ang = i * 2.39996, r = size * Math.sqrt(frac(i * .618 + .1));
            double x = Math.cos(ang) * r, zz = Math.sin(ang) * r;
            if (t <= 1) {
                Vec3 tip = at(fr, x, 7 * (1 - t * t), zz);
                Vec3 down = new Vec3(-fr.u[0], -fr.u[1], -fr.u[2]);
                Step38bShapes.weapon(c, Kind.SWORD, tip.subtract(down.scale(1.3)), down, rgb, 1.8);
                Vec3 trailTop = at(fr, x, 7 * (1 - t * t) + 2.6, zz);
                Trails.layeredBeam(trailTop.x, trailTop.y, trailTop.z, tip.x, tip.y, tip.z, .09, HOT, rgb, false, 0, 3,
                        c.glow());
            } else {
                double b = (t - 1) / 1.2;
                float fade = (float) (1 - b);
                Vec3 ground = at(fr, x, .1, zz);
                Step38bShapes.weapon(c, Kind.SWORD, ground.add(0, 1.1, 0), new Vec3(0, -1, 0), rgb, 1.8);
                for (int k = 0; k < (low ? 2 : 4); k++) {
                    double a = k * TAU / 4 + i;
                    Vec3 p = ground.add(Math.cos(a) * (.2 + .6 * b), .1 + b * .7, Math.sin(a) * (.2 + .6 * b));
                    Step33Shapes.risingPuff(c, k % 2 == 0 ? "white" : "fairy", rgb, k == 0, p.x, p.y, p.z,
                            .42 + .14 * Math.sin(Math.PI * b), Math.PI, fade);
                }
            }
        }
        // Overhead, a slowly turning crown of pink and white pixel flames where the swords come from (no flat ring).
        float ring = (float) Math.clamp(Math.min(age / 4, (duration - age) / 6), 0, 1);
        int crown = low ? 10 : 22;
        for (int k = 0; k < crown; k++) {
            double a = k * TAU / crown + age * .05;
            Vec3 p = at(fr, Math.cos(a) * (size + .3), 7.4 + .25 * Math.sin(age * .2 + k), Math.sin(a) * (size + .3));
            Step33Shapes.risingPuff(c, k % 2 == 0 ? "fairy" : "white", rgb, k % 3 == 0, p.x, p.y, p.z, .5, Math.PI, ring * .9f);
        }
    }

    /**
     * Card Magic: World Deal (Cards, Legendary): every suit at once. A ring of glowing cards fans out round the mage
     * and flips, each bursting in its suit's pixel flames (fire, ice, lightning, wind); a star flashes at the centre.
     */
    public static void worldDeal(FxCanvas c, Frame fr, double size, boolean tell, double age, int duration, int rgb,
                                 boolean low) {
        String[] suits = {"fire", "ice", "lightning", "wind"};
        int[] suitRgb = {0xFF7A3A, 0x9AD8F8, 0xF2E65A, 0xA8E8C8};
        int cards = low ? 8 : 16;
        double u = Math.clamp(age / Math.max(1, duration), 0, 1);
        double spread = tell ? 1.2 : 1.2 + (size - 1.2) * Math.min(1, u * 2.2);
        for (int i = 0; i < cards; i++) {
            double ang = i * TAU / cards + age * (tell ? .05 : .12);
            Vec3 p = at(fr, Math.cos(ang) * spread, 1.3 + .3 * Math.sin(age * .3 + i), Math.sin(ang) * spread);
            int suit = i % 4;
            float alpha = tell ? .6f : (float) Math.clamp(1.3 - u, 0, 1);
            POSE.origin(p.x, p.y, p.z).aim(Math.cos(ang), 0, Math.sin(ang)).roll(age * .4 + i).scale(.55, .8, .03);
            MeshFx.body(CARD, POSE, Materials.CARD.tile(), Materials.argb(alpha, 0xFFF8E8),
                    Materials.argb(alpha, suitRgb[suit]), MeshFx.FULL_BRIGHT, c.translucent());
            MeshFx.outline(CARD, POSE, MeshFx.outlineWidth(.018f, POSE), Materials.argb(alpha, Materials.INK), c.ink());
            POSE.scale(.64, .9, .04);
            MeshFx.glow(CARD, POSE, Materials.argb(alpha * .5f, suitRgb[suit]), c.glow());
            if (!tell && u > .35)
                Step33Shapes.risingPuff(c, suits[suit], suitRgb[suit], i % 2 == 0, p.x, p.y + (u - .35) * .8, p.z,
                        .55 + .2 * Math.sin(Math.PI * u), Math.PI, (float) Math.clamp(1.2 - u, 0, 1));
        }
        if (!tell && u < .4) {
            Vec3 centre = at(fr, 0, 1.1, 0);
            star(c, centre, new double[] {-centre.x, -centre.y, -centre.z}, 2.6 * (1 - u), (float) (1 - u / .4), rgb);
        }
    }

    /** A four-point flash facing along {@code aim}. */
    private static void star(FxCanvas c, Vec3 at, double[] aim, double length, float alpha, int halo) {
        Vec3 f = new Vec3(aim[0], aim[1], aim[2]);
        if (f.lengthSqr() < 1e-6) f = new Vec3(0, 0, 1);
        f = f.normalize();
        Vec3 up = Math.abs(f.y) > .9 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
        Vec3 r = f.cross(up).normalize(), u = r.cross(f).normalize();
        for (int i = 0; i < 4; i++) {
            double ang = i * Math.PI / 2 + .4;
            Vec3 end = at.add(r.scale(Math.cos(ang) * length)).add(u.scale(Math.sin(ang) * length));
            Trails.beam(at.x, at.y, at.z, end.x, end.y, end.z, .16, Materials.argb(alpha * .6f, halo), c.glow());
            Trails.beam(at.x, at.y, at.z, end.x, end.y, end.z, .06, Materials.argb(alpha, HOT), c.glow());
        }
    }

    private static double frac(double n) { return n - Math.floor(n); }
}
