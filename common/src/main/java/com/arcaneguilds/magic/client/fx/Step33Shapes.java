package com.arcaneguilds.magic.client.fx;

import com.arcaneguilds.magic.client.fx.MoveShapes.Frame;

/** Client geometry for Dragon Slayer Roars, elemental fists and Iron Dragon’s Club. */
public final class Step33Shapes {
    private Step33Shapes() {}

    private static final FxPose POSE = new FxPose();
    private static final double[] A = new double[3], B = new double[3], C = new double[3], D = new double[3];
    private static final double TAU = Math.PI * 2;

    public static final Materials.Material DRAGON_FIRE = new Materials.Material(
            "dragon_fire", Materials.Tile.FLAME, 0xFF8A2B, 0xB8321A, 0xFFE9A0, 1f, .03f);
    private static final int FIRE_CORE = 0xFFF6C8, FIRE_HOT = 0xFFD45A, FIRE_MID = 0xFF8A2B, FIRE_EDGE = 0xD8381A,
            BOLT_CORE = 0xFFFFFF;

    private static final FxMesh BALL = Primitives.sphere(1, 1), SLAB = Primitives.slab(1, 1, 1),
            FLAME = Primitives.lance(1, .3, 6, .2), RING = Primitives.ring(1, .09, 24, 4), SHAFT = Primitives.prism(8, 1), STUD = Primitives.prism(6, .4);
    private static final FxMesh FANG = Primitives.crescent(.8, 1.12, .32, .18, 8);

    /** White Claw sends the Stigma-bearing light forward; Twin Fang closes two poison blades around a foe. */
    public static void waveTwoStrike(FxTarget out, Frame frame, boolean poison, boolean tell, double reach,
                                     double age, double phase, int rgb, int light) {
        float fade = (float) Math.clamp((1 - phase) * 3, 0, 1);
        double travel = tell ? .48 : Math.max(.48, reach * HeroShapes.snap(age, 3));
        if (poison) {
            double open = tell ? .42 : .72 - .49 * HeroShapes.snap(age, 3);
            for (int side = -1; side <= 1; side += 2) {
                frame.at(side * open, -.13, travel, A);
                POSE.origin(A[0], A[1], A[2]).axes(frame.r, frame.u, frame.f)
                        .roll(side * (tell ? .8 : 1.14)).scale(.88, .88, 1.65);
                cel(out, FANG, Materials.PURPLE_FLAME, rgb, light, fade, true);
                glow(FANG, .21f * fade, 0xDBF5A7, out);
            }
        } else {
            frame.at(tell ? .37 : 0, -.12, travel, A);
            double size = tell ? .26 + .2 * phase : .52;
            POSE.origin(A[0], A[1], A[2]).aim(frame.f[0], frame.f[1], frame.f[2]).scale(size);
            cel(out, BALL, Materials.SENSORY_RAY, rgb, light, fade, true);
            glow(BALL, .3f * fade, 0xFFFFEA, out);
            POSE.origin(A[0], A[1], A[2]).aim(frame.f[0], frame.f[1], frame.f[2])
                    .roll(age * .18).scale(size * 1.25);
            glow(RING, .63f * fade, rgb, out);
        }
    }

    // ---- helpers ----

    private static void cel(FxTarget out, FxMesh mesh, Materials.Material mat, int lit, int light, float alpha,
                            boolean ink) {
        float a = Math.min(alpha, mat.alpha());
        if (a <= .02f) return;
        boolean clear = a < .999f;
        MeshFx.body(mesh, POSE, mat.tile(), Materials.argb(a, lit), Materials.argb(a, Materials.darken(lit, .55f)), light,
                clear ? out.translucent() : out.solid());
        if (ink && a > .4f) MeshFx.outline(mesh, POSE, MeshFx.outlineWidth(mat.outline(), POSE), Materials.INK, out.ink());
    }

    private static void glow(FxMesh mesh, float alpha, int rgb, FxTarget out) {
        if (alpha > .01f) MeshFx.glow(mesh, POSE, Materials.argb(Math.min(1f, alpha), rgb), out.glow());
    }

    /** A glowing bar from a to b. */
    private static void bar(FxTarget out, double[] a, double[] b, double width, float alpha, int rgb) {
        double dx = b[0] - a[0], dy = b[1] - a[1], dz = b[2] - a[2];
        double len = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (len < 1e-4) return;
        POSE.origin((a[0] + b[0]) / 2, (a[1] + b[1]) / 2, (a[2] + b[2]) / 2).aim(dx, dy, dz).scale(width, width, len);
        glow(SLAB, alpha, rgb, out);
    }

    /** A solid inked bar from a to b (a lightning stroke) with a white-hot glow core. */
    private static void stroke(FxTarget out, double[] a, double[] b, double width, int lit, int light, float alpha) {
        double dx = b[0] - a[0], dy = b[1] - a[1], dz = b[2] - a[2];
        double len = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (len < 1e-4 || alpha <= .02f) return;
        POSE.origin((a[0] + b[0]) / 2, (a[1] + b[1]) / 2, (a[2] + b[2]) / 2).aim(dx, dy, dz).scale(width, width, len);
        cel(out, SLAB, Materials.LIGHTNING, lit, light, alpha, true);
        bar(out, a, b, width * .4, alpha, BOLT_CORE);
    }

    private static double h(long i, int salt) {
        return MoveShapes.hash(i, salt);
    }

    private static double frac(double v) {
        return v - Math.floor(v);
    }

    // ---- Roars ----

    private static final double MOUTH_DROP = .24, MOUTH_Z = .36;
    private static final int PUFF_COUNT = 14;
    private static final double PUFF_INTERVAL = .52;
    private static final double STREAM_STRETCH = 1.36;
    private static final double[] PUFF_CENTER = new double[3];
    private static final float WHITE_U = Materials.Tile.WHITE.u(.5f), WHITE_V = Materials.Tile.WHITE.v(.5f);
    private static final int[] GOD_FIRE = {0x88112E, 0x2D101B, 0x170910, 0x0C080C, 0xC51F45, 0xED4267};
    private static final int[] GOD_WIND = {0x42685F, 0x192421, 0x0C1715, 0x0C1012, 0x527F72, 0x80B9AA};
    private static final int[] GOD_LIGHTNING = {0x603988, 0x241531, 0x150C1F, 0x0D0712, 0x8654BC, 0xB489E3};
    private static final int[] ICE = {0x295B9A, 0x488AC1, 0x70A9E6, 0x8FC0FF, 0xB9DEFF, 0xE9F8FF};
    private static final int[] FIRE = {0xBD321C, 0xEB501C, 0xFF8525, 0xFFBF42, 0xFFE775, 0xFFF8CC};
    private static final int[] BLUE_FIRE = {0x0B1E59, 0x123C9E, 0x1F6BFF, 0x45A8FF, 0x8CD8FF, 0xE6F8FF};
    private static final int[] IRON = {0x293344, 0x48566B, 0x8395AD, 0xBBCADB, 0xE2EBF5, 0xFFFFFF};
    private static final int[] LIGHTNING = {0x553BA3, 0x7F65D8, 0xB9A9FF, 0xFFC952, 0xFFF08D, 0xFFFFEA};
    private static final int[] SHADOW = {0x20152D, 0x332049, 0x503268, 0x694588, 0x9262B8, 0xBB8CDB};
    private static final int[] POISON = {0x38441B, 0x576829, 0x79A73A, 0xA3CB50, 0xCDE779, 0xE9F5B5};

    private static final PixelRun[] FIRE_TONGUE = sprite(
            "................",
            ".........11.....",
            "........1231....",
            "....1...13421...",
            "....1212345421..",
            "...123234455321.",
            "..12334455654321",
            "1233444556665432",
            ".123445566665432",
            "..12334455554321",
            "....12334444321.",
            "...1..12333321..",
            ".......12221....",
            ".........1......",
            "......1.........",
            "................");
    private static final PixelRun[] FIRE_BILLOW = sprite(
            "................",
            "..........2.....",
            ".........132....",
            "....1..123432...",
            ".....123445432..",
            "...123344554432.",
            "..12334455655431",
            ".123344566665432",
            "1233455666665432",
            ".123445566655432",
            "..12334455554321",
            "....12334444321.",
            "...1..12333321..",
            ".......12221....",
            "............1...",
            "................");
    private static final PixelRun[] IRON_FLAKES = sprite(
            "................",
            "..........2.....",
            ".........145....",
            "....2...135541..",
            ".......1345532..",
            "...23.134553221.",
            "....123455421...",
            ".12223455421123.",
            "..1234554321234.",
            "123455432212341.",
            ".1235432111231..",
            "..123211...12...",
            "...121..........",
            "......2..13.....",
            "................",
            "................");
    private static final PixelRun[] IRON_HEAD = sprite(
            "................",
            ".........13.....",
            "........1451....",
            "......1345531...",
            ".....135554321..",
            "...123455432321.",
            "..12345554323451",
            ".123455543345521",
            "1234555433454321",
            ".12345433544321.",
            "..123433544321..",
            "....12344321....",
            ".....12221..2...",
            ".........2......",
            "................",
            "................");
    private static final PixelRun[] ARC = sprite(
            "................",
            "...........2....",
            ".....2....132...",
            "....123...23....",
            "......234343.2..",
            "...2...3454323..",
            "..1233345665432.",
            ".123455666665432",
            "1234566655554432",
            ".12345554333432.",
            ".....3422...231.",
            "..2..23......2..",
            "...23...2.......",
            "................",
            "................",
            "................");
    private static final PixelRun[] ARC_HEAD = sprite(
            "................",
            "..........2.....",
            "......2..132....",
            ".....132.234.2..",
            "...2..23434532..",
            "....12334555432.",
            "..12334456665432",
            ".123455666665432",
            "1234566666554321",
            ".12344556554323.",
            "..123334554323..",
            "....2323432231..",
            "...2....232.....",
            ".........2......",
            "................",
            "................");

    record PixelRun(int x0, int x1, int y, int tone) {}

    /** Converts original pixel silhouettes to colored horizontal spans once, outside the render loop. */
    private static PixelRun[] sprite(String... rows) {
        var runs = new java.util.ArrayList<PixelRun>();
        for (int row = 0; row < rows.length; row++) {
            String pixels = rows[row];
            for (int start = 0; start < pixels.length();) {
                char value = pixels.charAt(start);
                int end = start + 1;
                while (end < pixels.length() && pixels.charAt(end) == value) end++;
                if (value != '.') runs.add(new PixelRun(start - 8, end - 8, 7 - row, value - '1'));
                start = end;
            }
        }
        return runs.toArray(PixelRun[]::new);
    }

    /**
     * The second element of the caster's dual mode for the next {@link #roar} call, or null. Set and cleared
     * round the call by the Roar preset (client render thread only).
     */
    public static String dualSecond;

    /** One breath stream for all elements. Age and range are visual inputs from the existing Roar preset. */
    public static void roar(FxTarget out, Frame fr, String element, boolean god, double range, double halfDeg, double u, double age,
                            int tint, int light, boolean low) {
        double phase = u * 16;
        if (phase < 0 || phase >= 16) return;
        boolean iron = element.equals("iron"), lightning = element.equals("lightning");
        int[] palette = switch (element) {
            case "fire" -> god ? GOD_FIRE : FIRE;
            case "wind" -> god ? GOD_WIND : null;
            case "ice" -> ICE;
            case "blue_fire" -> BLUE_FIRE;
            case "iron" -> IRON;
            case "lightning" -> god ? GOD_LIGHTNING : LIGHTNING;
            case "dark" -> SHADOW;
            case "poison" -> POISON;
            default -> null;
        };
        PixelRun[] plume = iron ? IRON_FLAKES : lightning ? ARC : FIRE_TONGUE;
        PixelRun[] head = iron ? IRON_HEAD : lightning ? ARC_HEAD : FIRE_BILLOW;
        // Evan's pick 1 after step 3.8 (Dec 14): in a dual mode every other puff of the breath is the second
        // element (Lightning Flame breathes fire and lightning together).
        String second = dualSecond;
        boolean iron2 = "iron".equals(second), lightning2 = "lightning".equals(second);
        int[] palette2 = second == null ? null : switch (second) {
            case "lightning" -> LIGHTNING;
            case "iron" -> IRON;
            case "dark" -> SHADOW;
            case "white" -> WHITE_LIGHT;
            default -> FIRE;
        };
        PixelRun[] plume2 = iron2 ? IRON_FLAKES : lightning2 ? ARC : FIRE_TONGUE;
        PixelRun[] head2 = iron2 ? IRON_HEAD : lightning2 ? ARC_HEAD : FIRE_BILLOW;
        double width = Math.clamp(Math.tan(Math.toRadians(halfDeg)) / .445, .55, 1.35);
        double tipWidth = (iron ? 1.58 : lightning ? 1.7 : 1.89) * width;
        var body = out.translucent();

        // Older puffs travel ahead. Close spacing overlaps their pixel edges into a stream.
        for (int i = 0; i < PUFF_COUNT; i++) {
            double elapsed = phase - i * PUFF_INTERVAL;
            double t = elapsed / 9.3;
            if (t < 0 || t >= 1) continue;
            double travel = t * (1.18 - .18 * t);
            double z = MOUTH_Z + Math.max(0, range - MOUTH_Z) * travel;
            double drift = low ? 0 : .17 * travel;
            double x = (h(i, 96) - .5) * drift;
            double y = -MOUTH_DROP + (iron ? .055 : lightning ? .09 : .33) * travel
                    + (h(i, 83) - .5) * drift;
            fr.at(x, y, z, PUFF_CENTER);
            double size = .35 + (tipWidth - .35) * travel * (.76 + .24 * travel);
            float alpha = (float) (.95 * Math.clamp((1 - t) / .16, 0, 1));
            boolean billow = t > .67 || i % 3 == 0;
            double tilt = low ? 0 : (h(i, 39) - .5) * .18 + .04 * Math.sin(age * .75 + i);
            boolean other = palette2 != null && i % 2 == 1;
            if (palette == FIRE && !other)
                DragonBlaze.lick(out, fr, t < .25 ? "dragon_hot" : t > .8 && i % 2 == 0 ? "dragon_deep" : "dragon_fire", billow,
                        size * STREAM_STRETCH, (billow ? 1 : .79) / STREAM_STRETCH, tilt, alpha);
            else drawPuff(body, fr, other ? (billow ? head2 : plume2) : billow ? head : plume, other ? palette2 : palette,
                    tint, size * STREAM_STRETCH, (billow ? 1 : .79) / STREAM_STRETCH, tilt, alpha,
                    (other ? iron2 : iron) ? light : MeshFx.FULL_BRIGHT);

            // Evan (Dec 11) touch-up: a soft glow round the stream, like the other spells' glow parts, so the
            // breath also shines at night. Every other puff keeps it cheap; none on low settings.
            if (!low && i % 2 == 0) {
                POSE.origin(PUFF_CENTER[0], PUFF_CENTER[1], PUFF_CENTER[2]).scale(size * (iron ? .5 : .62));
                glow(BALL, alpha * (iron || god ? .12f : .2f), palette == null ? tint : palette[iron || god ? 4 : 3], out);
            }
        }

        // Evan (Dec 11) touch-up: the magic circle every cast shows, here as rings round the mouth while the
        // breath starts, in the element's colour, turning as it opens.
        if (phase < 7.5) {
            float ringFade = (float) Math.clamp((7.5 - phase) / 1.5, 0, 1);
            double open = Math.min(1, phase / 2.5);
            int ringRgb = palette == null ? tint : palette[4];
            fr.at(0, -MOUTH_DROP, MOUTH_Z + .08, A);
            fr.dir(0, 0, 1, D);
            POSE.origin(A[0], A[1], A[2]).aim(D[0], D[1], D[2]).roll(age * .2).scale(.28 + .3 * open);
            glow(RING, .75f * ringFade, ringRgb, out);
            POSE.origin(A[0], A[1], A[2]).aim(D[0], D[1], D[2]).roll(-age * .3).scale(.18 + .18 * open);
            glow(RING, .6f * ringFade, palette == null ? FIRE[5] : palette[5], out);
            for (int k = 0; k < 6; k++) {
                double ang = k * TAU / 6 + age * .2, r0 = (.2 + .22 * open), r1 = r0 + .09;
                fr.at(Math.cos(ang) * r0, -MOUTH_DROP + Math.sin(ang) * r0, MOUTH_Z + .08, B);
                fr.at(Math.cos(ang) * r1, -MOUTH_DROP + Math.sin(ang) * r1, MOUTH_Z + .08, C);
                bar(out, B, C, .03, .7f * ringFade, ringRgb);
            }
        }

        if (phase < 6.8) {
            fr.at(0, -MOUTH_DROP, MOUTH_Z - .04, PUFF_CENTER);
            drawPuff(body, fr, plume, palette, tint,
                    .36, .65, 0, (float) (.83 * Math.clamp((6.8 - phase) / .7, 0, 1)), MeshFx.FULL_BRIGHT);
        }
    }

    static void drawPuff(MeshFx.Sink sink, Frame cast, PixelRun[] sprite, int[] palette, int tint,
                                 double size, double aspect, double tilt, float alpha, int light) {
        size *= Swell.place(PUFF_CENTER);
        alpha *= Swell.fade();
        double px = PUFF_CENTER[0], py = PUFF_CENTER[1], pz = PUFF_CENTER[2];
        double horizontal = Math.hypot(px, pz), distance = Math.hypot(horizontal, py);
        if (distance < .06) return;
        // Horizontal right, then projected up. Their cross product faces the camera, even for a vertical cast.
        double rx = horizontal > 1e-5 ? -pz / horizontal : 1;
        double rz = horizontal > 1e-5 ? px / horizontal : 0;
        double ux = -py * rz / distance, uy = (px * rz - pz * rx) / distance, uz = py * rx / distance;
        double along = cast.f[0] * rx + cast.f[2] * rz;
        double above = cast.f[0] * ux + cast.f[1] * uy + cast.f[2] * uz;
        double angle = Math.hypot(along, above) < .08 ? tilt : Math.atan2(above, along) + tilt;
        double cos = Math.cos(angle), sin = Math.sin(angle), pixel = size / 16;
        double ax = (rx * cos + ux * sin) * pixel;
        double ay = uy * sin * pixel;
        double az = (rz * cos + uz * sin) * pixel;
        double bx = (ux * cos - rx * sin) * pixel * aspect;
        double by = uy * cos * pixel * aspect;
        double bz = (uz * cos - rz * sin) * pixel * aspect;
        for (PixelRun run : sprite) {
            int rgb = palette != null ? palette[run.tone] : tintedTone(tint, run.tone);
            int color = Materials.argb(alpha, rgb);
            double x = px + ax * run.x0 + bx * run.y;
            double y = py + ay * run.x0 + by * run.y;
            double z = pz + az * run.x0 + bz * run.y;
            int span = run.x1 - run.x0;
            quad(sink, x, y, z, ax * span, ay * span, az * span, bx, by, bz, color, light);
        }
    }

    private static final int[] WHITE_LIGHT = {0x8E8AC4, 0xBAB6E6, 0xDAD8FA, 0xEFEEFF, 0xFAF9FF, 0xFFFFFF};
    private static final int[] FAIRY_PINK = {0xB0508A, 0xD06AA8, 0xE88AC4, 0xF8B0DA, 0xFFD8EE, 0xFFFFFF};
    private static final int[] GOLD_LIGHT = {0xA8681E, 0xD08A26, 0xF0B53A, 0xFFD86B, 0xFFEFA8, 0xFFFDF2};
    /** Upward frame for {@link #risingPuff}: the sprites' long axis points up, so the tongues climb. */
    private static final Frame UP = new Frame().set(0, 0, 0, new double[] {1, 0, 0}, new double[] {0, 0, -1},
            new double[] {0, 1, 0});

    /**
     * Evan (Dec 13): the dual modes shed the same pixel flames as the Slayers' Roars. One rising puff at a
     * camera-relative point: {@code element} picks the sprite and palette like a Roar ("fire", "lightning",
     * "iron", "dark", plus "white" for White Shadow); {@code billow} uses the Roar's rounder head sprite.
     */
    public static void risingPuff(FxTarget out, String element, boolean billow, double x, double y, double z,
                                  double size, double tilt, float alpha) {
        risingPuff(out, element, 0, billow, x, y, z, size, tilt, alpha);
    }

    /**
     * Evan (Dec 14): the single power-ups shed the same pixel flames over their aura. Adds the other Roar palettes
     * ("ice", "poison", "gold" for White Drive, "god_fire" / "god_lightning" / "god_wind" for the God Slayers'
     * black flame); "wind" has no palette and is shaded from {@code tint}, as the Sky Roar is.
     */
    public static void risingPuff(FxTarget out, String element, int tint, boolean billow, double x, double y,
                                  double z, double size, double tilt, float alpha) {
        if (DragonBlaze.knows(element)) {
            PUFF_CENTER[0] = x;
            PUFF_CENTER[1] = y;
            PUFF_CENTER[2] = z;
            DragonBlaze.lick(out, UP, element, billow, size, 1, tilt, alpha);
            return;
        }
        boolean iron = element.equals("iron"), lightning = element.endsWith("lightning");
        int[] palette = palette(element);
        PixelRun[] sprite = iron ? (billow ? IRON_HEAD : IRON_FLAKES) : lightning ? (billow ? ARC_HEAD : ARC)
                : billow ? FIRE_BILLOW : FIRE_TONGUE;
        PUFF_CENTER[0] = x;
        PUFF_CENTER[1] = y;
        PUFF_CENTER[2] = z;
        drawPuff(out.translucent(), UP, sprite, palette, tint, size, billow ? 1 : .8, tilt, alpha, MeshFx.FULL_BRIGHT);
    }

    private static final Frame FLOW = new Frame().set(0, 0, 0, new double[] {1, 0, 0}, new double[] {0, 1, 0},
            new double[] {0, 0, 1});

    /**
     * One puff streaming along a camera-space direction, stretched like the Roar's so a row of them overlaps into one
     * flame. Evan (Dec 22): build a spell's shape out of these, not out of solid 3D parts.
     */
    public static void flowPuff(FxTarget out, String element, int tint, boolean billow, double x, double y, double z,
                                double size, double stretch, double dx, double dy, double dz, float alpha) {
        double l = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (l < 1e-6 || size < .03) return;
        FLOW.f[0] = dx / l;
        FLOW.f[1] = dy / l;
        FLOW.f[2] = dz / l;
        PUFF_CENTER[0] = x;
        PUFF_CENTER[1] = y;
        PUFF_CENTER[2] = z;
        if (DragonBlaze.knows(element)) {
            DragonBlaze.lick(out, FLOW, element, billow, size * stretch, 1 / stretch, 0, alpha);
            return;
        }
        boolean iron = element.equals("iron"), lightning = element.endsWith("lightning");
        PixelRun[] sprite = iron ? (billow ? IRON_HEAD : IRON_FLAKES) : lightning ? (billow ? ARC_HEAD : ARC)
                : billow ? FIRE_BILLOW : FIRE_TONGUE;
        drawPuff(out.translucent(), FLOW, sprite, palette(element), tint, size * stretch,
                (billow ? 1 : .8) / stretch, 0, alpha, MeshFx.FULL_BRIGHT);
    }

    private static int[] palette(String element) {
        return switch (element) {
            case "lightning" -> LIGHTNING;
            case "iron" -> IRON;
            case "dark" -> SHADOW;
            case "white" -> WHITE_LIGHT;
            case "gold" -> GOLD_LIGHT;
            case "fairy" -> FAIRY_PINK;
            case "ice" -> ICE;
            case "blue_fire" -> BLUE_FIRE;
            case "poison" -> POISON;
            case "god_fire" -> GOD_FIRE;
            case "god_lightning" -> GOD_LIGHTNING;
            case "god_wind" -> GOD_WIND;
            case "wind", "water", "tinted_fire" -> null;
            default -> FIRE;
        };
    }

    private static int tintedTone(int tint, int tone) {
        return tone == 5 ? 0xFFF8EE : Materials.darken(tint, .43f + tone * .19f);
    }

    /** White uses a straight, mouth-height beam for its lane rather than the cone's expanding breath. */
    public static void whiteRoar(FxTarget out, Frame frame, double front, double phase, int rgb, int light) {
        double length = front - MOUTH_Z;
        if (length <= 0) return;
        float alpha = (float) Math.clamp((1 - phase) * 3, 0, 1);
        frame.at(0, -MOUTH_DROP, MOUTH_Z, A);
        frame.at(0, -MOUTH_DROP, front, B);
        frame.at(0, -MOUTH_DROP, MOUTH_Z + length / 2, C);
        POSE.origin(C[0], C[1], C[2]).aim(frame.f[0], frame.f[1], frame.f[2]).scale(.32, .32, length);
        cel(out, SHAFT, Materials.SENSORY_RAY, rgb, light, alpha, true);
        bar(out, A, B, .14, alpha, 0xFFFFF2);
    }

    /** Dark solid geometry with a narrow element-colored edge. Also used for the ice burst. */
    public static void slayerShape(FxTarget out, Frame frame, String preset, String element, boolean tell, boolean low,
                                   double front, double radius, double age, double phase,
                                   int body, int edge, int light) {
        float fade = (float) Math.clamp((1 - phase) * 3, 0, 1);
        double travel = tell ? .55 : front * HeroShapes.snap(age, 3);
        var material = element.equals("ice") ? Materials.ICE : Materials.PURPLE_FLAME;
        switch (preset) {
            case "arcaneguilds:ice_devil_sword" -> {
                double diagonal = tell ? .22 : .68 - phase * 1.1;
                frame.at(.28, -.32, travel, A);
                frame.dir(diagonal, .85, .18, D);
                POSE.origin(A[0], A[1], A[2]).aim(D[0], D[1], D[2]).scale(.13, .14, .46);
                edged(out, SHAFT, material, 0x396B9C, edge, light, fade);
                frame.at(.28 + diagonal * .3, -.07, travel + .05, B);
                frame.dir(.85, -diagonal, 0, C);
                POSE.origin(B[0], B[1], B[2]).aim(C[0], C[1], C[2]).scale(.12, .12, .65);
                edged(out, SLAB, material, body, edge, light, fade);
                frame.at(.28 + diagonal, .7, travel + .19, B);
                POSE.origin(B[0], B[1], B[2]).aim(D[0], D[1], D[2]).scale(.48, .48, 1.65);
                edged(out, FLAME, material, body, edge, light, fade);
            }
            case "arcaneguilds:fire_god_jaws" -> {
                double open = tell ? .62 : .88 - .46 * HeroShapes.snap(age, 3);
                for (int side = -1; side <= 1; side += 2) {
                    frame.at(0, side * open - .12, travel, A);
                    POSE.origin(A[0], A[1], A[2]).axes(frame.r, frame.u, frame.f)
                            .roll(side * Math.PI / 2).scale(1.3, .96, 1.5);
                    edged(out, FANG, material, body, edge, light, fade);
                }
            }
            case "arcaneguilds:fire_god_scythe" -> {
                frame.at(.15, -.1, travel, A);
                POSE.origin(A[0], A[1], A[2]).axes(frame.r, frame.u, frame.f)
                        .roll(.6 - phase * 2).scale(1.35, 1.35, .75);
                edged(out, FANG, material, body, edge, light, fade);
            }
            case "arcaneguilds:god_slayer_lane" -> {
                if (element.equals("wind")) {
                    int bands = low ? 2 : 3;
                    for (int n = 0; n < bands; n++) {
                        double angle = age * .22 + n * TAU / bands;
                        double z = Math.max(.2, travel - n * .54);
                        frame.at(.32 * Math.cos(angle), .32 * Math.sin(angle), z, A);
                        POSE.origin(A[0], A[1], A[2]).axes(frame.r, frame.u, frame.f)
                                .roll(angle + .4).scale(.82, .82, 1.75);
                        edged(out, FANG, material, body, edge, light, fade);
                    }
                } else {
                    double length = tell ? .65 : Math.min(3.4, Math.max(.3, travel));
                    int segments = low ? 3 : 5;
                    frame.at(0, 0, travel - length, A);
                    for (int n = 1; n <= segments; n++) {
                        double side = n == segments ? 0 : (n % 2 == 0 ? -.22 : .22);
                        frame.at(side, side * .65, travel - length * (1 - n / (double) segments), B);
                        POSE.origin((A[0] + B[0]) / 2, (A[1] + B[1]) / 2, (A[2] + B[2]) / 2)
                                .aim(B[0] - A[0], B[1] - A[1], B[2] - A[2])
                                .scale(.35, .35, Math.max(.18, length / segments * 1.7));
                        edged(out, SHAFT, material, body, edge, light, fade);
                        System.arraycopy(B, 0, A, 0, 3);
                    }
                }
            }
            case "arcaneguilds:god_slayer_ball" -> {
                frame.at(0, 0, tell ? .55 : front, A);
                POSE.origin(A[0], A[1], A[2]).scale(.55);
                edged(out, BALL, material, body, edge, light, fade);
            }
            default -> {
                boolean armor = preset.endsWith("_armour");
                int count = low ? 6 : 12;
                double ring = armor ? .65 : tell ? .55 : radius * HeroShapes.snap(age, 5);
                for (int i = 0; i < count; i++) {
                    double angle = i * TAU / count + age * .15;
                    frame.at(Math.cos(angle) * ring, armor ? .95 + .45 * Math.sin(2 * angle) : .15,
                            Math.sin(angle) * ring, A);
                    frame.dir(Math.cos(angle) * .45, 1, Math.sin(angle) * .45, B);
                    POSE.origin(A[0], A[1], A[2]).aim(B[0], B[1], B[2]).scale(.46, .45, armor ? .65 : 1.35);
                    edged(out, FLAME, material, body, edge, light, fade);
                }
            }
        }
    }

    private static void edged(FxTarget out, FxMesh mesh, Materials.Material material,
                              int body, int edge, int light, float fade) {
        if (fade <= .02f) return;
        cel(out, mesh, material, body, light, fade, true);
        MeshFx.outline(mesh, POSE, MeshFx.outlineWidth(.025f, POSE), Materials.argb(fade, edge), out.ink());
    }

    static void quad(MeshFx.Sink sink, double x, double y, double z, double dx, double dy, double dz,
                             double ux, double uy, double uz, int color, int light) {
        sink.vertex((float) x, (float) y, (float) z, color, WHITE_U, WHITE_V, light);
        sink.vertex((float) (x + dx), (float) (y + dy), (float) (z + dz), color, WHITE_U, WHITE_V, light);
        sink.vertex((float) (x + dx + ux), (float) (y + dy + uy), (float) (z + dz + uz), color, WHITE_U, WHITE_V, light);
        sink.vertex((float) (x + ux), (float) (y + uy), (float) (z + uz), color, WHITE_U, WHITE_V, light);
    }

    // ---- Fists and the club ----

    /**
     * Fire Dragon's Iron Fist, Lightning Dragon's Breakdown Fist and Jaw: the mage's fist punches out wrapped in
     * its element. Frame as {@code giant_fist}: right shoulder at x .38, +Z forward.
     */
    public static void dragonFist(FxTarget out, Frame fr, String element, boolean tell, double reach, double age,
                                  double duration, int tint, int light, boolean low) {
        boolean bolt = element.equals("lightning");
        Materials.Material mat = bolt ? Materials.LIGHTNING : DRAGON_FIRE;
        double u = Math.min(1, age / Math.max(1, duration));
        if (tell) {
            // The fist pulled back at the shoulder, catching its element.
            double s = .5 + .5 * u;
            fr.at(.42, -.1, -.1, A);
            fistAt(out, mat, tint, light, A, fr.f, .32 * s);
            wrap(out, fr, bolt, A, .4 * s, age, u, light, low, 1f);
            return;
        }
        double snap = HeroShapes.snap(age, 3);
        double punch = Math.max(1.2, Math.min(reach, 4.5)) * snap;
        float fade = (float) Math.clamp(1 - Math.max(0, u - .6) / .4, 0, 1);
        if (fade <= .02f) return;
        // Arm streak from the shoulder and the fist at the end.
        fr.at(.38, -.1, 0, A);
        fr.at(.3, -.06, punch, B);
        if (bolt) stroke(out, A, B, .22, Materials.LIGHTNING.lit(), light, .6f * fade);
        else {
            POSE.origin((A[0] + B[0]) / 2, (A[1] + B[1]) / 2, (A[2] + B[2]) / 2).aim(B[0] - A[0], B[1] - A[1], B[2] - A[2])
                    .scale(.3, .3, Math.max(.05, punch));
            cel(out, FLAME, DRAGON_FIRE, FIRE_MID, light, .55f * fade, false);
        }
        fistAt(out, mat, tint, light, B, fr.f, .38);
        wrap(out, fr, bolt, B, .55, age, u, light, low, fade);
        // Impact burst at the knuckles.
        double hit = Math.clamp((age - 2) / 6, 0, 1);
        if (hit > 0 && hit < 1) {
            fr.at(.3, -.06, punch + .3, C);
            POSE.origin(C[0], C[1], C[2]).aim(fr.f[0], fr.f[1], fr.f[2]).scale(.4 + 1.6 * hit);
            glow(RING, (float) (1 - hit), bolt ? BOLT_CORE : FIRE_HOT, out);
            POSE.origin(C[0], C[1], C[2]).scale(.5 * (1 - hit));
            glow(BALL, (float) (1 - hit), bolt ? BOLT_CORE : FIRE_CORE, out);
        }
    }

    private static void fistAt(FxTarget out, Materials.Material mat, int tint, int light, double[] at, double[] fwd,
                               double s) {
        POSE.origin(at[0], at[1], at[2]).aim(fwd[0], fwd[1], fwd[2]).scale(s, s * .85, s * 1.1);
        cel(out, BALL, mat, tint, light, 1f, true);
        POSE.origin(at[0], at[1], at[2]).scale(s * 1.5);
        glow(BALL, .35f, mat.glow(), out);
    }

    /** Flames streaming back off the fist, or arcs crackling round it. */
    private static void wrap(FxTarget out, Frame fr, boolean bolt, double[] at, double size, double age, double u,
                             int light, boolean low, float fade) {
        if (bolt) {
            long beat = (long) (age / 2);
            int arcs = low ? 4 : 8;
            for (int i = 0; i < arcs; i++) {
                long seed = beat * 11 + i;
                double a = h(seed, 71) * TAU;
                System.arraycopy(at, 0, A, 0, 3);
                for (int s = 1; s <= 3; s++) {
                    double r = size * (.5 + .45 * s), j = (h(seed + s, 72) - .5) * 1.2;
                    double[] d = fr.dir(Math.cos(a + j) * r, Math.sin(a + j) * r, -.25 * s, D);
                    B[0] = at[0] + d[0];
                    B[1] = at[1] + d[1];
                    B[2] = at[2] + d[2];
                    stroke(out, A, B, .09, Materials.LIGHTNING.lit(), light, fade);
                    System.arraycopy(B, 0, A, 0, 3);
                }
            }
            return;
        }
        int flames = low ? 6 : 14;
        for (int i = 0; i < flames; i++) {
            double k = frac(h(i, 81) + age * .12);
            double a = h(i, 82) * TAU + age * .2;
            double r = size * (.35 + .4 * h(i, 83));
            double[] d = fr.dir(Math.cos(a) * r, Math.sin(a) * r + .15 * k, -k * 1.2 * size * 2, D);
            C[0] = at[0] + d[0];
            C[1] = at[1] + d[1];
            C[2] = at[2] + d[2];
            fr.dir(Math.cos(a) * .4, Math.sin(a) * .4 + .3, -1, B);
            double len = size * (1.2 + 1.2 * h(i, 84)) * (1 - k * .4);
            POSE.origin(C[0], C[1], C[2]).aim(B[0], B[1], B[2]).scale(len * .5, len * .5, len * 1.3);
            cel(out, FLAME, DRAGON_FIRE, k < .35 ? FIRE_HOT : i % 2 == 0 ? FIRE_MID : FIRE_EDGE, light,
                    fade * (float) (1 - k * .7), true);
        }
    }

    /**
     * Iron Dragon's Club: the arm becomes an iron pillar that shoots out along the lane, banded and riveted, with a
     * blunt head. Frame as {@code giant_fist}.
     */
    public static void ironClub(FxTarget out, Frame fr, boolean tell, double reach, double age, double duration,
                                int tint, int light) {
        var mat = Materials.IRON;
        double u = Math.min(1, age / Math.max(1, duration));
        if (tell) {
            // Iron plates closing over the forearm.
            double s = .4 + .6 * u;
            fr.at(.42, -.1, -.1, A);
            POSE.origin(A[0], A[1], A[2]).aim(fr.f[0], fr.f[1], fr.f[2]).scale(.26 * s, .26 * s, .7 * s);
            cel(out, SHAFT, mat, tint, light, 1f, true);
            return;
        }
        double snap = HeroShapes.snap(age, 3);
        double len = Math.max(1.5, reach) * snap;
        float fade = (float) Math.clamp(1 - Math.max(0, u - .6) / .4, 0, 1);
        if (fade <= .02f) return;
        // The pillar: an octagonal iron shaft from the shoulder.
        fr.at(.38, -.1, 0, A);
        POSE.origin(A[0], A[1], A[2]).aim(fr.f[0], fr.f[1], fr.f[2]).scale(.24, .24, len);
        cel(out, SHAFT, mat, tint, light, fade, true);
        // Dark bands and rivets every 0.8 blocks.
        for (double z = .6; z < len - .4; z += .8) {
            fr.at(.38, -.1, z, B);
            POSE.origin(B[0], B[1], B[2]).aim(fr.f[0], fr.f[1], fr.f[2]).scale(.29, .29, .12);
            cel(out, SHAFT, mat, 0x5C5E6E, light, fade, true);
            for (int i = 0; i < 4; i++) {
                double a = i * TAU / 4 + Math.PI / 4;
                fr.at(.38 + Math.cos(a) * .29, -.1 + Math.sin(a) * .29, z + .06, C);
                fr.dir(Math.cos(a), Math.sin(a), 0, D);
                POSE.origin(C[0], C[1], C[2]).aim(D[0], D[1], D[2]).scale(.05, .05, .06);
                cel(out, STUD, mat, 0xDEE5F5, light, fade, false);
            }
        }
        // The blunt head, wider than the shaft, with a hot glint on its face.
        fr.at(.38, -.1, len, B);
        POSE.origin(B[0], B[1], B[2]).aim(fr.f[0], fr.f[1], fr.f[2]).scale(.42, .42, .5);
        cel(out, SHAFT, mat, 0xC9CEDC, light, fade, true);
        fr.at(.38, -.1, len + .5, C);
        POSE.origin(C[0], C[1], C[2]).aim(fr.f[0], fr.f[1], fr.f[2]).scale(.36, .36, .02);
        glow(SHAFT, .5f * fade, 0xFFFFFF, out);
        // Dust and a shock ring where the head lands.
        double hit = Math.clamp((age - 2) / 6, 0, 1);
        if (hit > 0 && hit < 1) {
            POSE.origin(C[0], C[1], C[2]).aim(fr.f[0], fr.f[1], fr.f[2]).scale(.5 + 1.5 * hit);
            glow(RING, (float) (1 - hit) * .8f, 0xDDE3EE, out);
            for (int i = 0; i < 5; i++) {
                double a = i * TAU / 5;
                fr.at(.38 + Math.cos(a) * hit * 1.1, -.1 + Math.sin(a) * hit * 1.1, len + .5, D);
                POSE.origin(D[0], D[1], D[2]).scale(.15 + .25 * hit);
                glow(BALL, (float) (1 - hit) * .35f, 0xC8C3B8, out);
            }
        }
    }
}
