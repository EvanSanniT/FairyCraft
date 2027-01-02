package com.arcaneguilds.magic.client.fx;

import com.arcaneguilds.magic.client.fx.DragonFlames.Element;
import com.arcaneguilds.magic.client.fx.MoveShapes.Frame;

import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * The Dragon Slayers' transformations: Dragon Force in all seven elements, White Drive, Shadow Drive, Fire Dragon King
 * Mode and the three modes of two elements. Evan (Jan 2 2027): the players called them "lack luster", so he wants them
 * "damn near perfect, no imperfections".
 *
 * <p>The mage turns into the dragon: horns, a tail and claws of living fire, an aura that streams up behind them from
 * whichever side they are seen, and, as the form breaks out, the dragon itself rising over them. All of it is packed
 * pixel flames (his rule for Slayers), no glass shells or flat sheets. In a mode of two elements both always show, each
 * mode in its own way: fire and lightning wind round one another, iron plates lie inside a cloak of shadow, and White
 * Shadow is split down the middle.
 */
public final class DragonForms {
    private DragonForms() {}

    private static final double TAU = Math.PI * 2;
    /** Ticks the breaking out lasts. */
    public static final double ERUPT = 34;

    /** How two elements share a body. */
    private enum Mix { ONE, WOUND, CLOAKED, HALVED }

    /** One transformation: its elements, how they are mixed, how large it burns, and whether it has wings. */
    record Form(Element first, Element second, Mix mix, double size, boolean wings) {}

    /** The form behind a power-up's look id, or null for one that is not a Dragon Slayer's. */
    static Form of(String preset, String school) {
        return switch (preset) {
            case "arcaneguilds:dragon_force" -> {
                var e = DragonFlames.of(school);
                yield new Form(e, e, Mix.ONE, 1, false);
            }
            case "arcaneguilds:white_drive" -> new Form(DragonFlames.GOLD, DragonFlames.WHITE, Mix.WOUND, .95, false);
            case "arcaneguilds:shadow_drive" -> new Form(DragonFlames.SHADOW, DragonFlames.SHADOW, Mix.ONE, 1.05, false);
            case "arcaneguilds:fire_dragon_king_mode" -> new Form(DragonFlames.FIRE, DragonFlames.FIRE, Mix.ONE, 1.2, true);
            case "arcaneguilds:lightning_flame_mode" -> new Form(DragonFlames.FIRE, DragonFlames.LIGHTNING, Mix.WOUND, 1.12, true);
            case "arcaneguilds:iron_shadow_mode" -> new Form(DragonFlames.IRON, DragonFlames.SHADOW, Mix.CLOAKED, 1.12, true);
            case "arcaneguilds:white_shadow_mode" -> new Form(DragonFlames.WHITE, DragonFlames.SHADOW, Mix.HALVED, 1.12, true);
            default -> null;
        };
    }

    public static boolean is(String preset) { return of(preset, "") != null; }

    // ---- What is being drawn. Render thread only, like every effect. ----

    private static FxTarget out;
    private static Form form;
    private static Matrix4f body;
    private static float[] limbs;
    private static double age, erupt, windX, windY, windZ;
    /** Feet, and the directions of the body, in camera space. */
    private static double fx, fy, fz, awayX, awayZ;
    private static final double[] RIGHT = new double[3], UP = new double[3], FORE = new double[3], P = new double[3], Q = new double[3];
    private static boolean low;
    private static int lick;
    /** 1 for flames right before the eye, which get finer pixels. */
    private static int closer;
    private static final Vector3f V = new Vector3f();
    private static final Frame LOCAL = new Frame().set(0, 0, 0, new double[] {-1, 0, 0}, new double[] {0, 1, 0}, new double[] {0, 0, 1});
    private static final Frame ALONG = new Frame().set(0, 0, 0, new double[] {1, 0, 0}, new double[] {0, 1, 0}, new double[] {0, 0, 1});

    /**
     * Draws a held form round a mage.
     *
     * @param pose  the mage's posed body in camera space, feet at the origin, as the player layer captured it
     * @param limbs the head's and arms' own turns
     * @param sinceErupt ticks since the form broke out
     * @param wx    the wind in the body's own directions, blocks a tick: to the mage's right, and {@code wz} ahead
     */
    public static void draw(FxTarget target, Matrix4f pose, float[] bodyLimbs, String preset, String school, double time,
                            double sinceErupt, double wx, double wz, boolean fewer) {
        form = of(preset, school);
        if (form == null) return;
        out = target;
        body = pose;
        limbs = bodyLimbs;
        age = time;
        erupt = sinceErupt;
        lick = 0;
        point(0, 0, 0, P);
        fx = P[0];
        fy = P[1];
        fz = P[2];
        direction(1, 0, 0, RIGHT);
        direction(0, 1, 0, UP);
        direction(0, 0, 1, FORE);
        double far = Math.hypot(fx, fz);
        low = fewer || far > 26;
        awayX = far < 1e-4 ? 0 : fx / far;
        awayZ = far < 1e-4 ? 1 : fz / far;
        double strong = Math.min(1, Math.hypot(wx, wz) / .3), l = Math.max(1e-6, Math.hypot(wx, wz));
        windX = (RIGHT[0] * wx + FORE[0] * wz) / l * strong;
        windY = 0;
        windZ = (RIGHT[2] * wx + FORE[2] * wz) / l * strong;
        double grown = erupt < 0 ? 1 : Math.clamp((erupt - 4) / 14, 0, 1);
        grown = 1 - (1 - grown) * (1 - grown);
        aura(grown);
        tail(grown);
        if (form.wings) wings(grown);
        arms(grown);
        horns(grown);
        loose(grown);
        if (erupt >= 0 && erupt < ERUPT) breakOut(erupt);
    }

    /** The eyes of a form: in a split or wound one each has its own element. */
    public static void eyes(FxCanvas c, Frame f, float[] limbs, String preset, String school, double age) {
        var form = of(preset, school);
        for (int side = -1; side <= 1; side += 2) {
            Element e = form.mix == Mix.ONE || side < 0 ? form.first : form.second;
            boolean dark = e.kind() == DragonFlames.Kind.SHADE;
            Step37Shapes.eye(c, f, limbs, side, dark ? 0xE05CFF : Materials.lighten(e.glow(), .35f), dark ? 0xFFD6F4 : 0xFFFFFF, age);
        }
    }

    /** What the mage sees of their own form: flames running out over the ground as it breaks out, and a few motes drifting by. */
    public static void ownView(FxTarget target, double x, double y, double z, float yaw, String preset, String school, double time,
                               double sinceErupt, boolean fewer) {
        form = of(preset, school);
        out = target;
        age = time;
        erupt = sinceErupt;
        low = fewer;
        lick = 0;
        windX = windZ = 0;
        fx = x;
        fy = y;
        fz = z;
        double a = Math.toRadians(yaw);
        awayX = -Math.sin(a);
        awayZ = Math.cos(a);
        RIGHT[0] = -Math.cos(a);
        RIGHT[2] = -Math.sin(a);
        UP[0] = UP[2] = 0;
        UP[1] = 1;
        if (erupt >= 0 && erupt < 16) wave(erupt / 16, form.size);
        int n = low ? 4 : 10;
        for (int i = 0; i < n; i++) {
            double run = age * form.first.pace() / (26 + 14 * hash(i, 71)) + hash(i, 72), t = run - Math.floor(run), turn = Math.floor(run);
            double ang = TAU * hash(i * 31L + (long) turn, 73), r = 1.1 + .8 * hash(i * 31L + (long) turn, 74), px = Math.cos(ang) * r, pz = Math.sin(ang) * r;
            Element e = at(px * RIGHT[0] + pz * RIGHT[2], t, ang, i % 2 == 0);
            DragonBlaze.pixel(out.translucent(), fx + px, fy + .2 + 2 * t, fz + pz, .016, Materials.argb((float) (Math.sin(Math.PI * t) * .9), e.glow()));
        }
    }

    /**
     * The hand in the mage's own view while a form is held, burning like the rest of them. {@code spots} are points along
     * the arm in camera space, the fist first.
     */
    public static void hand(FxTarget target, List<Vector3f> spots, String preset, String school, boolean left, double time) {
        form = of(preset, school);
        out = target;
        age = time;
        lick = left ? 7 : 0;
        windX = windZ = 0;
        closer = 1;
        Element e = form.mix == Mix.HALVED && left ? form.second : form.first;
        for (int s = 0; s < spots.size(); s++) for (int i = 0; i < 5; i++) {
            var at = spots.get(s);
            int seed = s * 7 + i;
            double a = seed * 2.39996 + age * .05, r = .13, beat = 1 + .15 * Math.sin(age * .4 + seed * 1.7);
            Element one = form.mix == Mix.WOUND || form.mix == Mix.CLOAKED ? seed % 2 == 0 ? form.first : form.second : e;
            flame(one, at.x + Math.cos(a) * r, at.y - .04 + .05 * Math.sin(a * 1.7), at.z + Math.sin(a) * r, Math.cos(a) * .5, 1, Math.sin(a) * .3,
                    (.4 - .07 * s) * beat, .62, 0, .95);
        }
        closer = 0;
    }

    private static void point(double right, double up, double ahead, double[] to) {
        LOCAL.at(right, up, ahead, to);
        body.transformPosition((float) to[0], (float) to[1], (float) to[2], V);
        to[0] = V.x;
        to[1] = V.y;
        to[2] = V.z;
    }

    private static void direction(double right, double up, double ahead, double[] to) {
        LOCAL.dir(right, up, ahead, to);
        body.transformDirection((float) to[0], (float) to[1], (float) to[2], V).normalize();
        to[0] = V.x;
        to[1] = V.y;
        to[2] = V.z;
    }

    /** A point of a limb, in the model's own sixteenths: x to the mage's left, y down from the joint, z behind them. */
    private static void limb(int part, double x, double y, double z, double[] to) {
        MoveShapes.limbPoint(limbs, part, x, y, z, to);
        body.transformPosition((float) -to[0], (float) to[1], (float) to[2], V);
        to[0] = V.x;
        to[1] = V.y;
        to[2] = V.z;
    }

    // ---- One flame ----

    /** Which palette a flame burns in: mostly its own colours, with some white-hot and some cooled ones among them. */
    private static int[] palette(Element e, int heat, int n) {
        int h = heat != 0 ? heat : n % 4 == 2 ? 1 : n % 5 == 3 ? -1 : 0;
        return h > 0 ? e.hot() : h < 0 ? e.deep() : e.mid();
    }

    /**
     * A flame with its root at a point, leaning with the wind.
     *
     * @param heat 1 white-hot, -1 cooled, 0 whatever its place in the fire gives it
     */
    private static void flame(Element e, double x, double y, double z, double dx, double dy, double dz, double length, double wide,
                              int heat, double alpha) {
        int n = lick++;
        if (alpha < .04 || length < .05) return;
        dx += windX * .9;
        dz += windZ * .9;
        double l = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (l < 1e-5) return;
        dx /= l;
        dy /= l;
        dz /= l;
        int size = Math.min(3, DragonFlames.sizeFor(length) + closer), columns = DragonFlames.SIZES[size][0], rows = DragonFlames.SIZES[size][1];
        double pixel = length / columns;
        var at = Step33Shapes.PUFF_CENTER;
        at[0] = x + dx * length * .44;
        at[1] = y + dy * length * .44;
        at[2] = z + dz * length * .44;
        ALONG.f[0] = dx;
        ALONG.f[1] = dy;
        ALONG.f[2] = dz;
        int frame = (int) Math.floor(age * .7 * e.pace() + n * 2.3);
        Step33Shapes.drawPuff(out.translucent(), ALONG, DragonFlames.sprite(e.kind(), size, n, frame), palette(e, heat, n), 0,
                pixel * 16, wide * length / (rows * pixel), 0, (float) Math.min(1, alpha), MeshFx.FULL_BRIGHT);
    }

    /** The element at a place of the body: {@code side} -1 left to 1 right, {@code high} in blocks, {@code round} an angle. */
    private static Element at(double side, double high, double round, boolean inner) {
        return switch (form.mix) {
            case ONE -> form.first;
            case WOUND -> Math.sin(round + high * 2.6 - age * .11) > 0 ? form.first : form.second;
            case CLOAKED -> inner ? form.first : form.second;
            case HALVED -> side >= 0 ? form.first : form.second;
        };
    }

    // ---- The aura ----

    /** Where it stands: behind the mage from wherever they are looked at, so it frames them and never covers them. */
    private static void aura(double grown) {
        if (grown < .02) return;
        double sx = -awayZ, sz = awayX, k = form.size * grown;
        // The great tongues that hold the outline, from the outside in: knees, hips, elbows, shoulders, crown.
        double[][] tongues = {{.5, .1, .95, .45}, {.56, .5, 1.2, .5}, {.52, .95, 1.3, .5}, {.36, 1.35, 1.25, .52}, {.13, 1.5, 1.4, .55}};
        for (int layer = 0; layer < (low ? 2 : 3); layer++) {
            double in = layer * .1, less = 1 - .2 * layer;
            for (int i = 0; i < tongues.length; i++)
                for (int side = -1; side <= 1; side += 2) {
                    double[] t = tongues[i];
                    // The upper ones stand further back, clear of the horns, and of the wings where there are any.
                    double behind = (i < 3 ? .42 : .74) + (form.wings ? .7 : 0) - .1 * layer;
                    double beat = 1 + .13 * Math.sin(age * .33 * form.first.pace() + i * 2.1 + side + layer * 1.3);
                    double x = side * (t[0] - in) * k, high = t[1];
                    double px = fx + UP[0] * high + sx * x + awayX * behind, py = fy + UP[1] * high, pz = fz + UP[2] * high + sz * x + awayZ * behind;
                    double lean = side * (.34 - .1 * i) + .1 * Math.sin(age * .17 + i + side * 2);
                    double own = (sx * RIGHT[0] + sz * RIGHT[2]) * side;
                    // Seen from the side a split mode shows the half that faces the eye in front, the other round it.
                    double facing = Math.abs(own) > .3 ? own : layer == 0 ? RIGHT[0] * awayX + RIGHT[2] * awayZ : -(RIGHT[0] * awayX + RIGHT[2] * awayZ);
                    flame(at(facing, high, i * .5 + (side > 0 ? 0 : Math.PI), layer > 0), px, py, pz, sx * lean, 1, sz * lean,
                            t[2] * k * less * beat, t[3] * (layer == 0 ? 1.1 : 1), layer == 0 ? -1 : layer == 2 ? 1 : 0, 1);
                }
        }
        // Small flames that tear loose and stream up past the mage.
        int n = low ? 8 : 22;
        for (int i = 0; i < n; i++) {
            double life = (age * form.first.pace() / (15 + 9 * hash(i, 5)) + hash(i, 6)) % 1;
            int turn = (int) Math.floor(age * form.first.pace() / (15 + 9 * hash(i, 5)) + hash(i, 6));
            double angle = TAU * hash(i * 31L + turn, 7) + age * .02, r = .36 + .22 * hash(i, 8) + .12 * life;
            double x = Math.cos(angle), z = Math.sin(angle), toEye = -(x * awayX + z * awayZ);
            // In front of the mage they stay low and small, or the face and chest would be lost in them.
            double high = toEye > .2 ? .05 + .5 * life : .2 + 1.9 * life, size = (.28 + .3 * hash(i, 9)) * (toEye > .2 ? .7 : 1) * (1.1 - .6 * life) * k;
            double side = x * RIGHT[0] + z * RIGHT[2];
            flame(at(side, high, angle, i % 3 == 0), fx + UP[0] * high + x * r, fy + UP[1] * high, fz + UP[2] * high + z * r, x * .2, 1, z * .2, size, .6, 0,
                    Math.min(1, Math.min(life / .15, (1 - life) / .35)));
        }
        // And a low ring of them where the mage stands.
        int m = low ? 5 : 10;
        for (int i = 0; i < m; i++) {
            double a = i * TAU / m + age * .012, x = Math.cos(a), z = Math.sin(a);
            flame(at(x * RIGHT[0] + z * RIGHT[2], 0, a, i % 2 == 0), fx + x * .5 * k, fy - .03, fz + z * .5 * k, x * .55, 1, z * .55,
                    (.3 + .1 * Math.sin(age * .3 + i * 1.9)) * k, .7, i % 2 == 0 ? -1 : 0, .95);
        }
    }

    // ---- The dragon's body ----

    /** A tail of fire from the small of the back, swinging behind the mage and lifting when they run. */
    private static void tail(double grown) {
        int n = low ? 5 : 10;
        double x = 0, y = .78, z = -.16, pace = Math.hypot(windX, windZ);
        for (int i = 0; i < n; i++) {
            double t = i / (n - 1.0), swing = .34 * t * Math.sin(age * .13 - t * 2.6), step = .155 * (low ? 2 : 1) * grown * form.size;
            double dx = swing, dy = -.75 + 1.25 * t + .75 * pace, dz = -.95;
            double l = Math.sqrt(dx * dx + dy * dy + dz * dz);
            dx /= l;
            dy /= l;
            dz /= l;
            point(x, y, z, P);
            direction(dx, dy, dz, Q);
            double thick = .5 * (1 - .62 * t);
            Element e = form.mix == Mix.HALVED ? t < .5 ^ i == n / 2 ? form.first : form.second : at(0, t * 1.6, 0, i % 2 == 0);
            flame(e, P[0], P[1], P[2], Q[0], Q[1], Q[2], (thick + .14) * grown * (low ? 1.5 : 1), .72, t > .7 ? 1 : 0, grown);
            // Short flames standing up along it, like a dragon's spines.
            if (i % 2 == 1 && !low) flame(e, P[0], P[1] + .04, P[2], Q[0] * .6, 1, Q[2] * .6, .3 * (1.15 - .6 * t) * grown, .55, 1, grown);
            x += dx * step;
            y += dy * step;
            z += dz * step;
        }
    }

    /** Half-spread wings: a bone of hot flames along the top, and long ones hanging and streaming back from it. */
    private static void wings(double grown) {
        double beat = .09 * Math.sin(age * .12), pace = Math.hypot(windX, windZ);
        for (int side = -1; side <= 1; side += 2) {
            Element e = switch (form.mix) {
                case HALVED, WOUND -> side > 0 ? form.first : form.second;
                default -> form.first;
            }, skin = form.mix == Mix.CLOAKED ? form.second : e;
            double k = form.size * grown;
            // Shoulder, wrist, tip.
            double[][] bone = {{.14, 1.28, -.2}, {.62, 1.84 + beat, -.5}, {1.55, 1.7 + beat * 2.4, -.66 - .35 * pace}};
            int n = low ? 6 : 13;
            for (int i = 0; i < n; i++) {
                double t = (i + .5) / n, s = t < .42 ? t / .42 : (t - .42) / .58;
                double[] a = bone[t < .42 ? 0 : 1], b = bone[t < .42 ? 1 : 2];
                double x = side * (a[0] + (b[0] - a[0]) * s) * (.25 + .75 * k), y = a[1] + (b[1] - a[1]) * s, z = a[2] + (b[2] - a[2]) * s;
                point(x, y, z, P);
                // The skin: longest at the wrist, shorter at the tip and by the body.
                double hang = (.3 + .52 * Math.sin(Math.PI * Math.min(1, t * 1.05 + .08))) * k;
                direction(side * (.25 + .5 * t), -1 + .25 * t, -.32, Q);
                flame(skin, P[0], P[1], P[2], Q[0], Q[1], Q[2], hang * (1 + .07 * Math.sin(age * .25 + i)), .44, i % 3 == 0 ? -1 : 0, grown);
                direction(side * (b[0] - a[0]), b[1] - a[1], b[2] - a[2], Q);
                flame(e, P[0], P[1], P[2], Q[0], Q[1], Q[2], .34 * k * (low ? 1.7 : 1), .55, 1, grown);
            }
            // The claw at the wrist.
            point(side * bone[1][0] * (.25 + .75 * k), bone[1][1], bone[1][2], P);
            direction(side * .25, 1, .2, Q);
            flame(e, P[0], P[1], P[2], Q[0], Q[1], Q[2], .36 * k, .45, 1, grown);
        }
    }

    /** Burning forearms, with three claws of fire over the knuckles. */
    private static void arms(double grown) {
        for (int side = -1; side <= 1; side += 2) {
            int arm = side < 0 ? MoveShapes.RIGHT_ARM : MoveShapes.LEFT_ARM;
            Element e = form.mix == Mix.HALVED || form.mix == Mix.WOUND ? side < 0 ? form.first : form.second : form.first;
            int n = low ? 2 : 4;
            for (int i = 0; i < n; i++) {
                double y = 10 - i * (low ? 4 : 2.1);
                // On the outside of the arm, so the sleeve and the hand still show.
                limb(arm, side * 3.1, y, .6, P);
                limb(arm, side * 5.4, y - 5.5, 3.2, Q);
                double rise = .35;
                flame(i % 2 == 1 ? alternate(e) : e, P[0], P[1], P[2], (Q[0] - P[0]) * 1.6, (Q[1] - P[1]) * 1.6 + rise, (Q[2] - P[2]) * 1.6,
                        (.5 - .06 * i) * grown, .58, i == 0 ? 1 : 0, grown);
            }
            for (int c = -1; c <= 1; c++) {
                limb(arm, side + c * 1.5, 10.6, -1.6, P);
                limb(arm, side + c * 2.1, 15.2, -2.6, Q);
                double x = P[0], y = P[1], z = P[2], wx = windX, wz = windZ;
                windX = windZ = 0;   // claws stay where the hand points
                flame(e, x, y, z, Q[0] - x, Q[1] - y, Q[2] - z, .31 * grown, .3, 1, grown);
                windX = wx;
                windZ = wz;
            }
        }
    }

    private static Element alternate(Element e) {
        return form.mix != Mix.CLOAKED ? e : e == form.first ? form.second : form.first;
    }

    // ---- Horns: a few hundred burning pixels over a shape of their own for each element ----

    private static final double CELL = .6;

    /** One pixel of a horn in the head's own sixteenths (x outwards), how hot it is, and how far along it sits. */
    private record Bit(double x, double y, double z, int tone, double along) {}

    private static final Map<DragonFlames.Kind, Bit[]> HORNS = new EnumMap<>(DragonFlames.Kind.class);

    /** Corner points of one element's horns: x outwards, y up from the neck, z behind the head, thickness. */
    private static double[][][] curves(DragonFlames.Kind kind) {
        return switch (kind) {
            // Swept back and up, with a smaller pair below.
            case FIRE -> new double[][][] {{{3, 7.6, -0.375, 1.25}, {5.5, 9.8, 1.875, 1.1}, {6.85, 12, 4.5, 0.85}, {6.1, 15.2, 6.45, 0.45}},
                    {{4, 5, 0.75, 0.85}, {7, 5.9, 3, 0.65}, {8.5, 7.6, 5.25, 0.3}}};
            // Jagged bolts.
            case BOLT -> new double[][][] {{{3, 7.6, 0, 1}, {6.4, 10.2, 1.05, 0.85}, {4.45, 11.6, 2.25, 0.8}, {8.8, 14.6, 3.3, 0.65}, {7.3, 15.6, 4.35, 0.55}, {10.3, 18.6, 5.55, 0.25}},
                    {{4, 4.6, 0.75, 0.7}, {7.9, 5.6, 2.25, 0.6}, {7, 6.8, 3.15, 0.5}, {10.6, 8.6, 4.5, 0.25}}};
            // Short, straight and heavy, like blades.
            case SCALE -> new double[][][] {{{3, 7.4, -0.75, 1.5}, {5.8, 10.4, 1.95, 1.35}, {7.3, 13, 5.25, 0.4}},
                    {{4, 6, 0.375, 1.1}, {8.2, 7.4, 3, 0.9}, {10, 8.6, 5.55, 0.3}}, {{0, 8.2, -1.8, 1}, {0, 10.6, 0, 0.8}, {0, 12.2, 2.55, 0.3}}};
            // Long feathered sweeps.
            case GUST -> new double[][][] {{{3.6, 6.6, 0, 0.9}, {6.7, 8.4, 3, 0.85}, {9.1, 11.6, 5.55, 0.7}, {8.8, 15.4, 6.75, 0.25}},
                    {{4, 5, 0.75, 0.75}, {7.9, 6, 3.75, 0.7}, {10.6, 8.2, 6.75, 0.25}}, {{4, 3.2, 1.05, 0.6}, {7.3, 3.2, 3.75, 0.55}, {9.7, 4.4, 6.45, 0.2}}};
            // A ram's curl.
            case VENOM -> new double[][][] {{{3.2, 7.4, -0.75, 1.3}, {5.8, 9.6, 1.2, 1.25}, {8.2, 9.2, 3.6, 1.1}, {9.1, 6.2, 4.5, 0.9}, {9.1, 3.8, 3.15, 0.7}, {8.8, 3.4, 1.35, 0.3}}};
            // An upright crown of five points, standing clear of one another.
            case LIGHT -> new double[][][] {{{3.1, 7.6, -2.4, .7}, {4.1, 11.4, -2.2, .6}, {4.9, 16.4, -1, .2}}, {{4.2, 7.2, .8, .7}, {7, 10.2, 1.6, .55}, {9.4, 14, 3, .2}},
                    {{0, 7.9, -3.4, .7}, {0, 12.4, -3.2, .6}, {0, 18.2, -2, .2}}};
            // Long and thin, hooked forward at the tip.
            case SHADE -> new double[][][] {{{3, 7.6, 0, 1.15}, {6.4, 9.6, 2.7, 1}, {8.8, 13, 4.5, 0.8}, {8.2, 16.6, 4.2, 0.6}, {5.8, 19, 2.1, 0.25}},
                    {{4, 4.8, 0.75, 0.8}, {8.5, 5.2, 2.7, 0.65}, {11.2, 7.4, 3.75, 0.25}}};
        };
    }

    private static Bit[] carve(DragonFlames.Kind kind) {
        var all = new ArrayList<Bit>();
        var curves = curves(kind);
        for (double x = -1.8; x <= 13; x += CELL) for (double y = 2; y <= 20; y += CELL) for (double z = -5; z <= 11; z += CELL) {
            double best = 9, along = 0;
            for (var c : curves) for (int i = 0; i + 1 < c.length; i++) {
                double[] a = c[i], b = c[i + 1];
                double dx = b[0] - a[0], dy = b[1] - a[1], dz = b[2] - a[2];
                double t = Math.clamp(((x - a[0]) * dx + (y - a[1]) * dy + (z - a[2]) * dz) / (dx * dx + dy * dy + dz * dz), 0, 1);
                double d = Math.sqrt(sq(x - a[0] - dx * t) + sq(y - a[1] - dy * t) + sq(z - a[2] - dz * t)) - (a[3] + (b[3] - a[3]) * t) * 1.45;
                if (d < best) {
                    best = d;
                    along = (i + t) / (c.length - 1);
                }
            }
            if (best > 0 || best < -CELL * 1.1) continue; // the skin only
            // Dark at the root, so they stand out against the fire behind them, and white-hot at the point; ridged like horn.
            double ridge = Math.sin(along * 24) > .6 ? 1 : 0;
            int tone = (int) Math.round(.4 + 4.7 * Math.pow(along, 1.5) + ridge + .7 * (hash((long) (x * 131 + y * 733 + z * 977), 97) - .5));
            all.add(new Bit(x, y, z, Math.clamp(tone, 0, 5), along));
        }
        return all.toArray(Bit[]::new);
    }

    private static double sq(double v) { return v * v; }

    private static void horns(double grown) {
        if (grown < .05) return;
        limb(MoveShapes.HEAD, 0, 0, 0, P);
        double ox = P[0], oy = P[1], oz = P[2];
        limb(MoveShapes.HEAD, 1, 0, 0, Q);
        double lx = Q[0] - ox, ly = Q[1] - oy, lz = Q[2] - oz;
        limb(MoveShapes.HEAD, 0, -1, 0, Q);
        double ux = Q[0] - ox, uy = Q[1] - oy, uz = Q[2] - oz;
        limb(MoveShapes.HEAD, 0, 0, 1, Q);
        double bx = Q[0] - ox, by = Q[1] - oy, bz = Q[2] - oz;
        double k = .88 + .12 * form.size, half = CELL * .62 / 16 * k;
        for (int side = -1; side <= 1; side += 2) {
            Element e = form.mix == Mix.HALVED || form.mix == Mix.WOUND ? side < 0 ? form.first : form.second : form.first;
            Element tip = form.mix == Mix.CLOAKED ? form.second : e;
            var bits = HORNS.computeIfAbsent(e.kind(), DragonForms::carve);
            for (int i = 0; i < bits.length; i++) {
                var b = bits[i];
                if (low && i % 2 == 1 || b.along > grown) continue;
                double wave = Math.sin(b.along * 11 - age * .55 * e.pace() + side);
                int tone = Math.clamp(b.tone + (wave > .8 && b.along > .3 ? 1 : 0), 0, 5);
                int[] colours = (b.along > .6 ? tip : e).horn();
                double x = side * b.x * k, y = b.y * k, z = b.z * k;
                DragonBlaze.pixel(out.translucent(), ox + lx * x + ux * y + bx * z, oy + ly * x + uy * y + by * z, oz + lz * x + uz * y + bz * z,
                        half, Materials.argb(1, colours[tone]));
            }
            // A wisp burning off the point.
            var c = curves(e.kind())[0];
            double[] end = c[c.length - 1];
            double x = side * end[0] * k, y = (end[1] - .6) * k, z = end[2] * k;
            flame(tip, ox + lx * x + ux * y + bx * z, oy + ly * x + uy * y + by * z, oz + lz * x + uz * y + bz * z, ux * 8 + bx * 5, uy * 8 + by * 5 + .2, uz * 8 + bz * 5,
                    .26 * grown, .55, 1, grown);
        }
    }

    // ---- Each element's own loose bits ----

    private static void loose(double grown) {
        element(form.first, 0, grown);
        if (form.second != form.first) element(form.second, 40, grown);
    }

    private static void element(Element e, int salt, double grown) {
        int n = low ? 5 : 14;
        for (int i = 0; i < n; i++) {
            double period = (18 + 16 * hash(i, 31 + salt)) / e.pace(), run = age / period + hash(i, 32 + salt), t = run - Math.floor(run);
            long turn = (long) Math.floor(run);
            double angle = TAU * hash(i * 57L + turn, 33 + salt), r = .45 + .45 * hash(i * 57L + turn, 34 + salt), high, half = .026;
            switch (e.kind()) {
                case VENOM -> { // drops that fall and pop
                    high = 1.5 - 1.5 * t * t;
                    half = .034;
                }
                case SCALE -> { // filings that hang and turn
                    high = .4 + 1.4 * hash(i, 35) + .2 * Math.sin(run * TAU);
                    angle += t * 1.2;
                }
                case GUST -> { // carried round in a rising spiral
                    high = 2.3 * t;
                    angle += t * 7;
                    r = .5 + .35 * t;
                }
                case SHADE -> { // flakes of dark that sink and spread along the floor
                    high = 1.3 * (1 - t) * (1 - t);
                    r += .7 * t;
                    half = .036;
                }
                case BOLT -> { // sparks that jump, then are gone
                    high = .2 + 2 * hash(i * 91L + turn * 3 + (int) (t * 4), 36);
                    angle += TAU * hash(turn * 7 + (int) (t * 4) + i, 37);
                    half = .022;
                }
                default -> { // embers and motes of light
                    high = .1 + 2.6 * t;
                    angle += .5 * Math.sin(age * .1 + i);
                }
            }
            double x = Math.cos(angle) * r, z = Math.sin(angle) * r, side = x * RIGHT[0] + z * RIGHT[2];
            if (form.mix == Mix.HALVED && (side >= 0) != (e == form.first)) {
                x = -x;
                z = -z;
            }
            float alpha = (float) (Math.min(1, Math.min(t / .1, (1 - t) / .3)) * grown);
            DragonBlaze.pixel(out.translucent(), fx + UP[0] * high + x + windX * t * .8, fy + UP[1] * high, fz + UP[2] * high + z + windZ * t * .8, half,
                    Materials.argb(alpha, i % 3 == 0 ? e.hot()[e.kind() == DragonFlames.Kind.SHADE ? 0 : 5] : i % 3 == 1 ? e.glow() : e.mid()[e.kind() == DragonFlames.Kind.SHADE ? 0 : 3]));
        }
        if (e.kind() == DragonFlames.Kind.BOLT) { // small arcs that leap from the body to the ground and back
            int arcs = low ? 1 : 3;
            long step = (long) Math.floor(age / 3);
            for (int i = 0; i < arcs; i++) {
                if (hash(step * 13 + i, 41) < .3) continue;
                double a = TAU * hash(step * 7 + i, 42), h = .2 + 1.5 * hash(step * 5 + i, 43), x = Math.cos(a), z = Math.sin(a);
                if (x * awayX + z * awayZ < -.1) h *= .35; // never across the face
                flame(e, fx + x * .32, fy + h, fz + z * .32, x * .7, .9 - 1.8 * hash(step + i, 44), z * .7, .75 * grown, .5, 1, grown);
            }
        }
    }

    // ---- The breaking out ----

    private static final Frame HEAD = new Frame();
    private static final double[] MOUTH = new double[3];

    /** The first second and a half: the ground bursts, a pillar of fire goes up, and the dragon rises out of it and roars. */
    private static void breakOut(double e) {
        double k = form.size, up = 1 - Math.pow(1 - Math.min(1, e / 7), 3), fade = Math.clamp((ERUPT - e) / 12, 0, 1);
        // The pillar, all round the mage but open towards whoever is looking.
        int n = low ? 9 : 20;
        for (int i = 0; i < n; i++) {
            double a = i * TAU / n + e * .06, x = Math.cos(a), z = Math.sin(a), toEye = -(x * awayX + z * awayZ);
            double r = (.5 + .55 * up) * k, tall = (1.3 + 1.5 * hash(i, 51)) * up * k * (toEye > .35 ? .45 : 1) * (.55 + .45 * fade);
            flame(at(x * RIGHT[0] + z * RIGHT[2], i % 3, a, i % 2 == 0), fx + x * r, fy, fz + z * r, x * .18, 1, z * .18, tall, .42, 0, fade);
        }
        // A wave of flames running out over the ground.
        if (e < 16) wave(e / 16, k);
        // Sparks thrown up and out.
        int s = low ? 10 : 34;
        double t = e / 22;
        if (t < 1) for (int i = 0; i < s; i++) {
            double a = i * 2.39996, v = .5 + hash(i, 52), x = Math.cos(a) * v * 2.6 * t, z = Math.sin(a) * v * 2.6 * t, y = .6 + 4.4 * t * (.5 + hash(i, 53)) - 4.2 * t * t;
            Element el = at(x * RIGHT[0] + z * RIGHT[2], i % 3, a, i % 2 == 0);
            DragonBlaze.pixel(out.translucent(), fx + x, fy + y, fz + z, .04 * (1.2 - t), Materials.argb((float) Math.min(1, (1 - t) * 2), i % 2 == 0 ? el.glow() : el.hot()[el.kind() == DragonFlames.Kind.SHADE ? 0 : 4]));
        }
        boolean two = form.second != form.first && form.mix != Mix.ONE;
        if (two) {
            dragon(form.first, .85, e, k * .82);
            dragon(form.second, -.85, e, k * .82);
        } else dragon(form.first, 0, e, k);
    }

    private static void wave(double run, double k) {
        int m = low ? 10 : 26;
        double open = 1 - (1 - run) * (1 - run);
        for (int i = 0; i < m; i++) {
            double a = i * TAU / m + .1, x = Math.cos(a), z = Math.sin(a), r = (.6 + 2.9 * open) * k;
            flame(at(x * RIGHT[0] + z * RIGHT[2], 0, a, i % 2 == 0), fx + x * r, fy, fz + z * r, x * .8, 1, z * .8, (.85 - .45 * run) * k, .6,
                    i % 3 == 0 ? 1 : 0, Math.min(1, (1 - run) * 2.4));
        }
    }

    /** The dragon: a neck of flames climbing out of the ground behind the mage, and its head, jaws opening as it roars. */
    private static void dragon(Element e, double side, double t, double k) {
        double rise = Math.clamp(t / 11, 0, 1), there = Math.min(1, t / 4) * Math.clamp((ERUPT - 4 - t) / 9, 0, 1);
        if (there < .04) return;
        rise = 1 - Math.pow(1 - rise, 2.4);
        double roar = Math.clamp((t - 7) / 5, 0, 1), jaw = .08 + .62 * roar + .05 * Math.sin(t * 1.9);
        // The neck: up from behind the mage in a curve, and over their head.
        int n = low ? 6 : 13;
        double sway = .12 * Math.sin(t * .3 + side);
        for (int i = 0; i < n; i++) {
            double a = i / (double) (n - 1);
            if (a > rise - .08) break; // the last stretch is the head's
            neck(side, a, sway, k, P);
            neck(side, a + .12, sway, k, Q);
            double dx = Q[0] - P[0], dy = Q[1] - P[1], dz = Q[2] - P[2], keepX = windX, keepZ = windZ;
            windX = windZ = 0;
            flame(e, P[0], P[1], P[2], dx, dy, dz, (1.15 - .35 * a) * k * (low ? 1.4 : 1), .72, i % 3 == 0 ? -1 : 0, there);
            if (!low) flame(e, P[0] + awayX * .1, P[1], P[2] + awayZ * .1, dx + UP[0] * .1 - FORE[0] * .7, dy + .25, dz - FORE[2] * .7, (.6 - .2 * a) * k, .5, 1, there);
            windX = keepX;
            windZ = keepZ;
        }
        neck(side, rise, sway, k, MOUTH);
        double down = -.12 + .3 * (1 - roar);
        // It looks where the mage looks, a little down at whoever stands there.
        double[] f = {FORE[0] + RIGHT[0] * side * .22, down - .12, FORE[2] + RIGHT[2] * side * .22};
        double l = Math.sqrt(f[0] * f[0] + f[1] * f[1] + f[2] * f[2]);
        for (int i = 0; i < 3; i++) f[i] /= l;
        double h = Math.max(1e-5, Math.hypot(f[0], f[2]));
        double[] r = {-f[2] / h, 0, f[0] / h}, u = {-r[2] * f[1], r[2] * f[0] - r[0] * f[2], r[0] * f[1]};
        if (u[1] < 0) for (int i = 0; i < 3; i++) u[i] = -u[i];
        HEAD.set(MOUTH[0], MOUTH[1], MOUTH[2], r, u, f);
        double size = .92 * k * (.55 + .45 * rise);
        boolean dark = e.kind() == DragonFlames.Kind.SHADE;
        DragonBlaze.skull(out.translucent(), HEAD, MOUTH, size, jaw, (float) there, age, dark ? turned(e.mid()) : e.mid(), dark ? turned(e.hot()) : e.hot(), e.deep(), low);
        // Its breath, as the jaws open.
        if (roar > 0) for (int i = 0; i < (low ? 2 : 5); i++) {
            double g = ((age * .12 + i / 5.0) % 1);
            HEAD.at((hash(i, 61) - .5) * .2 * size, -.12 * size, (.75 + .55 * g) * size, P);
            flame(e, P[0], P[1], P[2], f[0], f[1], f[2], .5 * size * (1 - .5 * g), .7, 1, roar * there * (1 - g));
        }
    }

    private static int[] turned(int[] palette) {
        return new int[] {palette[5], palette[4], palette[3], palette[2], palette[1], palette[0]};
    }

    private static void neck(double side, double a, double sway, double k, double[] to) {
        double bend = Math.sin(Math.PI * Math.min(1.2, a)), out1 = side * (.35 + .65 * a);
        // Upright whatever way the mage lies: a swimmer's dragon still rises out of the water.
        double ahead = (-.55 - .75 * bend + .75 * a * a) * k, high = (.1 + 3.05 * a) * k, across = out1 * k + sway * a;
        to[0] = fx + RIGHT[0] * across + FORE[0] * ahead;
        to[1] = fy + high;
        to[2] = fz + RIGHT[2] * across + FORE[2] * ahead;
    }

    private static double hash(long i, int salt) { return MoveShapes.hash(i, salt); }

    /** How many pixels a form's horns are carved from, for the tests. */
    static int hornPixels(String preset, String school) {
        var f = of(preset, school);
        return f == null ? 0 : HORNS.computeIfAbsent(f.first.kind(), DragonForms::carve).length;
    }

    /** Every look id drawn here. */
    static List<String> all() {
        return List.of("arcaneguilds:dragon_force", "arcaneguilds:white_drive", "arcaneguilds:shadow_drive", "arcaneguilds:fire_dragon_king_mode",
                "arcaneguilds:lightning_flame_mode", "arcaneguilds:iron_shadow_mode", "arcaneguilds:white_shadow_mode");
    }
}
