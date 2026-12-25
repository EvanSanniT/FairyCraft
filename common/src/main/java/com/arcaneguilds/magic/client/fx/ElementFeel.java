package com.arcaneguilds.magic.client.fx;

/**
 * What a school's spells are made of, beyond their colour (Evan, Dec 22 2026: "each spell in the school needs to give
 * off the feel it's supposed to"). {@link SpellMotions} decides where the parts of a spell go; this class draws a part
 * as moving water instead of a stiff mesh, and the element's own particles: spray and foam, or snow, ice chips and mist.
 * Everything is streamed straight into the passes, so no meshes are built per frame. Render thread only.
 */
final class ElementFeel {
    private ElementFeel() {}

    /** How loose bits of an element move round the spell. */
    private enum Drift { SPRAY, FLOAT, RISE, TUMBLE, SWIRL, PULL, TWINKLE, JUMP, STREAK, GATHER, SCATTER }

    enum Feel {
        NONE(Drift.FLOAT, 0, 0), WATER(Drift.SPRAY, 22, .2), ICE(Drift.FLOAT, 22, .28), FIRE(Drift.RISE, 16, .15),
        WIND(Drift.SWIRL, 14, .24), LIGHTNING(Drift.JUMP, 12, .3), EARTH(Drift.TUMBLE, 16, .16), GRAVITY(Drift.PULL, 18, .16),
        STARS(Drift.TWINKLE, 18, .32), SPEED(Drift.STREAK, 9, .7), TIME(Drift.FLOAT, 9, .34), CRASH(Drift.SCATTER, 14, .2),
        CRAFT(Drift.GATHER, 12, .2), SIGILS(Drift.TWINKLE, 9, .3), MEMORY(Drift.GATHER, 11, .24), RUNES(Drift.FLOAT, 10, .32),
        LETTERS(Drift.FLOAT, 9, .3), SOULS(Drift.RISE, 9, .4), LINKS(Drift.PULL, 9, .26), BLINK(Drift.SCATTER, 16, .15),
        CARDS(Drift.FLOAT, 9, .3), GUNS(Drift.RISE, 7, .4), FEATHERS(Drift.FLOAT, 9, .34), DARK(Drift.RISE, 12, .2),
        POISON(Drift.RISE, 11, .24), METAL(Drift.JUMP, 8, .16), MOTES(Drift.FLOAT, 7, .16),
        // What clings to a creature: tufts of fur, leaves, blown sand (the Take Overs, FormAura).
        FUR(Drift.FLOAT, 9, .24), LEAVES(Drift.SWIRL, 10, .2), SAND(Drift.SWIRL, 18, .3);

        final Drift drift;
        final int count;
        final double size;

        Feel(Drift drift, int count, double size) {
            this.drift = drift;
            this.count = count;
            this.size = size;
        }

        /** True when a school's shapes are the element itself, running and swaying, not things made of it. */
        boolean flows() {
            return this == WATER || this == WIND || this == FIRE;
        }
    }

    /** The stuff a spell is made of decides first, then its school. Slayers have their own flames and get none of this. */
    static Feel of(String school, String style) {
        ownColour = style.equals("ember");
        if (school.endsWith("_slayer")) return Feel.NONE;
        String id = school.substring(school.indexOf(':') + 1);
        if (id.equals("high_speed")) return Feel.SPEED;
        if (id.equals("gravity_sword")) return Feel.GRAVITY;
        Feel stuff = switch (style) {
            case "water" -> Feel.WATER;
            case "ice", "black_ice" -> Feel.ICE;
            case "fire", "crimson", "ember", "god_fire" -> Feel.FIRE;
            case "wind", "god_wind" -> Feel.WIND;
            case "lightning", "fire_lightning", "god_lightning", "spark" -> Feel.LIGHTNING;
            case "poison" -> Feel.POISON;
            case "feather" -> Feel.FEATHERS;
            case "stone", "shell" -> Feel.EARTH;
            case "iron", "iron_shadow" -> Feel.METAL;
            default -> null;
        };
        if (stuff != null) return stuff;
        return switch (id) {
            case "heavenly_body", "celestial_spirit" -> Feel.STARS;
            case "arc_of_time" -> Feel.TIME;
            case "crash" -> Feel.CRASH;
            case "arc_of_embodiment" -> Feel.CRAFT;
            case "edolas_staves" -> Feel.SIGILS;
            case "memory_make" -> Feel.MEMORY;
            case "script_magic" -> Feel.RUNES;
            case "solid_script" -> Feel.LETTERS;
            case "seith_magic" -> Feel.SOULS;
            case "sensory_link" -> Feel.LINKS;
            case "teleport" -> Feel.BLINK;
            case "card_magic" -> Feel.CARDS;
            case "guns_magic" -> Feel.GUNS;
            case "demon" -> Feel.DARK;
            default -> style.equals("dark") || style.equals("gloom") ? Feel.DARK : Feel.MOTES;
        };
    }

    private static final double TAU = Math.PI * 2;

    // ---- Pixel sprites: one digit a pixel, a tone of the palette it is drawn with ----

    record Run(int x0, int x1, int y, int tone) {}

    record Sprite(Run[] runs, int size) {}

    static Sprite sprite(String... rows) {
        var runs = new java.util.ArrayList<Run>();
        int w = 0;
        for (String row : rows) w = Math.max(w, row.length());
        for (int y = 0; y < rows.length; y++)
            for (int x = 0; x < rows[y].length();) {
                char c = rows[y].charAt(x);
                int end = x + 1;
                while (end < rows[y].length() && rows[y].charAt(end) == c) end++;
                if (c != '.') runs.add(new Run(x, end, y, c - '1'));
                x = end;
            }
        return new Sprite(runs.toArray(Run[]::new), Math.max(w, rows.length));
    }

    private static final Sprite DROP = sprite(
            "...2...",
            "...3...",
            "..232..",
            ".23432.",
            ".24542.",
            ".23332.",
            "..222..");
    private static final Sprite FOAM = sprite(
            "...444....",
            ".4455544..",
            "4555555544",
            "4555455554",
            "3455555543",
            ".34455443.",
            "..333333..");
    private static final Sprite FLAKE = sprite(
            "....4....",
            ".4..5..4.",
            "..4.5.4..",
            "...455...",
            "455555554",
            "...554...",
            "..4.5.4..",
            ".4..5..4.",
            "....4....");
    private static final Sprite CHIP = sprite(
            "..5..",
            ".454.",
            "45443",
            ".433.",
            "..3..");
    private static final Sprite MIST = sprite(
            "....4444....",
            "..44555544..",
            ".4555555554.",
            "455555555554",
            ".4555555554.",
            "..44555544..",
            "....4444....");

    private static final Sprite DOT = sprite("454", "555", "454"), EMBER = sprite(".4.", "454", ".3."), DUST = sprite("..2222..", ".233332.", "23333332", ".233332.", "..222...");
    private static final Sprite CURL = sprite(
            "...4444...",
            ".44....4..",
            "4...44..4.",
            "4..4..4.4.",
            "4...3...4.",
            ".4.....4..",
            "..44444..3",
            ".......33.");
    private static final Sprite LEAF = sprite("...33", ".3443", "34543", "3443.", "23...");
    private static final Sprite SPARK = sprite("...5..", "..54..", ".555..", "...55.", "..54..", ".5....");
    private static final Sprite PEBBLE = sprite(".33.", "3442", "3332", ".22.");
    private static final Sprite TWINKLE = sprite("...4...", "...5...", "..555..", "4555554", "..555..", "...5...", "...4...");
    private static final Sprite DASH = sprite("455555555554", "............");
    private static final Sprite GEAR = sprite("..3.3..", ".34443.", "344.443", ".4...4.", "344.443", ".34443.", "..3.3..");
    private static final Sprite GLASS = sprite("33333", ".454.", "..5..", ".444.", "33333");
    private static final Sprite CRACK = sprite("44...", "4554.", ".4553", "..43.", "...3.");
    private static final Sprite HOOP = sprite(".444.", "4...4", "4.5.4", "4...4", ".444.");
    private static final Sprite PAGE = sprite("4444.", "45544", "44454", "45554", "44444");
    private static final Sprite[] RUNE = {
            sprite("4...4", ".4.4.", "..5..", "..4..", "..4.."), sprite("444..", "4..4.", "5554.", "4....", "4...."),
            sprite("..4..", ".4.4.", "4.5.4", ".4.4.", "4...4"), sprite("4..4.", "4.4..", "55...", "4.4..", "4..4.")};
    private static final Sprite[] LETTER = {
            sprite(".44.", "4..4", "4554", "4..4", "4..4"), sprite("4444", "4...", "455.", "4...", "4444"),
            sprite("4..4", "4.4.", "55..", "4.4.", "4..4"), sprite(".444", "4...", ".55.", "...4", "444.")};
    private static final Sprite[] SUIT = {
            sprite(".4.4.", "45554", "45554", ".454.", "..4.."), sprite("..3..", ".343.", "34443", "..3..", ".333."),
            sprite("..4..", ".454.", "45554", ".454.", "..4.."), sprite("..3..", ".333.", "33433", "..3..", ".333.")};
    private static final Sprite SOUL = sprite("...4...", "..44...", ".4554..", "4555544", "45.5.54", "4555554", ".44544.");
    private static final Sprite PIXEL = sprite("45", "54");
    private static final Sprite FEATHER = sprite("......4", "...4454", "..4554.", ".4554..", "455.4..", ".4.....", "3......");
    private static final Sprite GRAIN = sprite("3...4.", "..3...", ".....3", ".4..2.", "...3..", "2....4");
    private static final Sprite TUFT = sprite("4...4..", ".4.34.4", ".33433.", "..3233.", "...22..");
    private static final Sprite BUBBLE = sprite(".444.", "4.5.4", "4...4", "4...4", ".444.");

    /** The picture of loose bit number {@code i}. */
    private static Sprite bit(Feel feel, int i) {
        return switch (feel) {
            case WATER -> DROP;
            case ICE -> i % 5 < 3 ? FLAKE : CHIP;
            case FIRE -> EMBER;
            case WIND -> i % 3 == 0 ? CURL : LEAF;
            case LIGHTNING, METAL -> SPARK;
            case EARTH -> PEBBLE;
            case GRAVITY -> i % 3 == 0 ? CHIP : PIXEL;
            case STARS -> TWINKLE;
            case SPEED -> DASH;
            case TIME -> i % 2 == 0 ? GEAR : GLASS;
            case CRASH -> CRACK;
            case CRAFT, MOTES -> i % 2 == 0 ? PIXEL : EMBER;
            case SIGILS, LINKS -> HOOP;
            case MEMORY -> PAGE;
            case RUNES -> RUNE[i & 3];
            case LETTERS -> LETTER[i & 3];
            case SOULS -> SOUL;
            case BLINK -> PIXEL;
            case SAND -> GRAIN;
            case FUR -> TUFT;
            case LEAVES -> LEAF;
            case CARDS -> SUIT[i & 3];
            case GUNS -> DUST;
            case FEATHERS -> FEATHER;
            case DARK -> EMBER;
            case POISON -> BUBBLE;
            case NONE -> PIXEL;
        };
    }

    private static final int[] TONES = new int[5];

    /** Set while a coloured fire (style "ember": violet, blue, yellow) draws: its flames take the spell's colour. */
    private static boolean ownColour;

    /** Deep to foam-white shades of the spell's colour. */
    private static int[] tones(Feel feel, int tint) {
        if (feel == Feel.ICE) {
            TONES[0] = 0x3F86C4;
            TONES[1] = 0x6FB7E6;
            TONES[2] = 0x9FD8F6;
            TONES[3] = 0xCFF0FF;
            TONES[4] = 0xFFFFFF;
        } else if (feel == Feel.FIRE && !ownColour) {
            TONES[0] = 0xB52A16;
            TONES[1] = 0xE64A1C;
            TONES[2] = 0xFF7F24;
            TONES[3] = 0xFFB63C;
            TONES[4] = 0xFFF0A8;
        } else if (feel == Feel.LIGHTNING || feel == Feel.METAL) {
            TONES[0] = 0x6A3FA8;
            TONES[1] = 0x9C6AD0;
            TONES[2] = 0xFFC23C;
            TONES[3] = 0xFFE25A;
            TONES[4] = 0xFFFFDC;
        } else if (feel == Feel.DARK) {
            TONES[0] = 0x20152D;
            TONES[1] = 0x38214E;
            TONES[2] = 0x5A3680;
            TONES[3] = 0x8A5AB8;
            TONES[4] = 0xC79AE8;
        } else if (feel == Feel.EARTH || feel == Feel.GUNS) {
            // Earth and dust, or grey gun smoke.
            boolean smoke = feel == Feel.GUNS;
            TONES[0] = smoke ? 0x6E6E78 : 0x5E4630;
            TONES[1] = smoke ? 0x9A9AA4 : 0x8A6A48;
            TONES[2] = smoke ? 0xBCBCC6 : 0xB08C60;
            TONES[3] = smoke ? 0xD6D6DE : 0xD2B184;
            TONES[4] = smoke ? 0xEEEEF2 : 0xEBD6AE;
        } else if (feel != Feel.WATER) {
            TONES[0] = Materials.darken(tint, .45f);
            TONES[1] = Materials.darken(tint, .7f);
            TONES[2] = tint;
            TONES[3] = Materials.lighten(tint, .35f);
            TONES[4] = Materials.lighten(tint, .8f);
        } else {
            int deep = vivid(tint);
            TONES[0] = Materials.darken(deep, .5f);
            TONES[1] = Materials.darken(deep, .76f);
            TONES[2] = deep;
            TONES[3] = Materials.lighten(deep, .45f);
            TONES[4] = 0xF6FEFF;
        }
        return TONES;
    }

    /** The spell's colour, pulled toward a clear blue so pale and grey tints still read as water. */
    private static int vivid(int rgb) {
        int r = ((rgb >> 16 & 255) + 0x22) / 2, g = ((rgb >> 8 & 255) + 0x96) / 2, b = ((rgb & 255) + 0xF2) / 2;
        return r << 16 | g << 8 | b;
    }

    static void billboard(MeshFx.Sink sink, Sprite sprite, int[] tones, double px, double py, double pz,
                                  double size, double angle, float alpha) {
        double flat = Math.hypot(px, pz), dist = Math.hypot(flat, py);
        if (dist < .06 || size < .02) return;
        double rx = flat > 1e-5 ? -pz / flat : 1, rz = flat > 1e-5 ? px / flat : 0;
        double ux = -py * rz / dist, uy = (px * rz - pz * rx) / dist, uz = py * rx / dist;
        double c = Math.cos(angle), s = Math.sin(angle), pixel = size / sprite.size;
        double ax = (rx * c + ux * s) * pixel, ay = uy * s * pixel, az = (rz * c + uz * s) * pixel;
        double bx = (ux * c - rx * s) * pixel, by = uy * c * pixel, bz = (uz * c - rz * s) * pixel;
        double half = sprite.size / 2.0;
        float u = Materials.Tile.WHITE.u(.5f), v = Materials.Tile.WHITE.v(.5f);
        for (Run run : sprite.runs) {
            int color = Materials.argb(alpha, tones[run.tone]);
            double x0 = run.x0 - half, x1 = run.x1 - half, y0 = half - run.y - 1, y1 = y0 + 1;
            corner(sink, px, py, pz, ax, ay, az, bx, by, bz, x0, y0, color, u, v);
            corner(sink, px, py, pz, ax, ay, az, bx, by, bz, x1, y0, color, u, v);
            corner(sink, px, py, pz, ax, ay, az, bx, by, bz, x1, y1, color, u, v);
            corner(sink, px, py, pz, ax, ay, az, bx, by, bz, x0, y1, color, u, v);
        }
    }

    private static void corner(MeshFx.Sink sink, double px, double py, double pz, double ax, double ay, double az,
                               double bx, double by, double bz, double x, double y, int color, float u, float v) {
        sink.vertex((float) (px + ax * x + bx * y), (float) (py + ay * x + by * y), (float) (pz + az * x + bz * y),
                color, u, v, MeshFx.FULL_BRIGHT);
    }

    /** One loose bit of an element at a point, for shapes that place their own. */
    static void bit(FxTarget out, Feel feel, int tint, double x, double y, double z, double size, double angle, float alpha, int i) {
        billboard(out.translucent(), bit(feel, i), tones(feel, tint), x, y, z, size, angle, alpha);
    }

    /** Whether a feel swaps {@link SpellMotions}' pixel flames for its own trail. Fire, lightning and smoke keep flames. */
    static boolean trails(Feel feel) {
        return feel == Feel.WATER || feel == Feel.ICE || feel == Feel.WIND || feel == Feel.EARTH;
    }

    /** One bit of the trail behind a moving part: foam and drops, snow and cold mist, curls of air, or dust. */
    static void puff(FxTarget out, Feel feel, int tint, double x, double y, double z, double size, double age, int i) {
        int[] tones = tones(feel, tint);
        var sink = out.translucent();
        switch (feel) {
            case WATER -> {
                if (i % 3 == 0) billboard(sink, FOAM, tones, x, y, z, size * .62, Math.sin(age * .2 + i) * .3, .85f);
                else billboard(sink, DROP, tones, x, y, z, size * .42, Math.sin(age * .15 + i) * .5, .95f);
            }
            case ICE -> {
                if (i % 3 == 0) billboard(sink, MIST, tones, x, y, z, size * 1.25, 0, .3f);
                else billboard(sink, i % 3 == 1 ? FLAKE : CHIP, tones, x, y, z, size * (i % 3 == 1 ? .5 : .3), age * .06 + i, .95f);
            }
            case WIND -> billboard(sink, CURL, tones, x, y, z, size * .75, age * .3 + i, .6f);
            default -> {
                if (i % 3 == 2) billboard(sink, PEBBLE, tones, x, y, z, size * .3, age * .2 + i, 1f);
                else billboard(sink, DUST, tones, x, y, z, size * .9, 0, .5f);
            }
        }
    }

    /** A rolling mass of the element, for breaths, clouds and cyclones: these have to fill space, not sprinkle it. */
    static void billow(FxTarget out, Feel feel, int tint, double x, double y, double z, double size, double age, int i) {
        int[] tones = tones(feel, tint);
        Sprite sprite = switch (feel) {
            case WATER -> FOAM;
            case WIND -> CURL;
            case EARTH -> DUST;
            default -> MIST;
        };
        billboard(out.translucent(), sprite, tones, x, y, z, size * (feel == Feel.WATER ? .5 : 1.15), feel == Feel.WIND ? age * .3 + i : 0, feel == Feel.WATER ? .9f : .55f);
    }

    // ---- Where the spell's parts are this frame, so the particles float round the spell itself ----

    private static final int MAX_SPOTS = 40;
    private static final double[] SPOTS = new double[MAX_SPOTS * 4];
    private static int spots;

    static void begin() {
        spots = 0;
        links = 0;
    }

    /** How many places the loose bits have to start from this frame, and where each is: x, y, z and its reach. */
    static int spots() {
        return spots;
    }

    static double spot(int i, int part) {
        return SPOTS[i * 4 + part];
    }

    static void spot(FxPose p, double lz, double reach) {
        if (spots >= MAX_SPOTS) return;
        int k = spots++ * 4;
        SPOTS[k] = p.ox + p.z[0] * lz * p.sz;
        SPOTS[k + 1] = p.oy + p.z[1] * lz * p.sz;
        SPOTS[k + 2] = p.oz + p.z[2] * lz * p.sz;
        SPOTS[k + 3] = Math.clamp(reach, .1, 1.6);
    }

    /** Loose bits of the element round the whole spell. {@code fade} runs 1 to 0 at the end of the spell. */
    static void ambient(FxTarget out, Feel feel, int tint, double age, double fade, boolean low) {
        if (feel == Feel.NONE || spots == 0 || fade <= 0) return;
        int n = low ? feel.count / 3 : feel.count;
        int[] tones = tones(feel, tint);
        var sink = out.translucent();
        for (int i = 0; i < n; i++) {
            int k = i * 7 % spots * 4;
            double reach = SPOTS[k + 3], a = hash(i, 201) * TAU, t = (age * (.035 + .03 * hash(i, 202)) + hash(i, 203)) % 1;
            double grow = Math.min(1, t * 6) * Math.min(1, (1 - t) * 3) * fade, d, up, angle = 0;
            switch (feel.drift) {
                case SPRAY -> { // thrown up off the surface, then falling back
                    d = reach * .6 + t * (.5 + .5 * hash(i, 204));
                    up = reach * .3 + 1.5 * t - 2.6 * t * t;
                    angle = Math.cos(a) * t;
                }
                case RISE -> { // carried up by heat, smoke or a soul's own lightness
                    d = reach * (.3 + .6 * hash(i, 204)) + .12 * Math.sin(age * .2 + i);
                    up = reach * .2 + 1.5 * t;
                    a += t * .8;
                }
                case TUMBLE, SCATTER -> { // knocked loose: heavy bits drop, broken space just flies apart
                    d = reach * .6 + t * (.6 + .7 * hash(i, 204));
                    up = feel.drift == Drift.TUMBLE ? .3 + .9 * t - 2.4 * t * t : (hash(i, 206) - .5) * (.6 + 1.6 * t);
                    angle = age * .25 + i;
                }
                case SWIRL -> { // caught in the wind, racing round
                    a += age * .22;
                    d = reach * .6 + .3 + .5 * hash(i, 204);
                    up = (hash(i, 206) - .4) * 1.4 + .15 * Math.sin(age * .3 + i);
                    angle = -a;
                }
                case PULL, GATHER -> { // drawn in toward the spell; gravity also drags it down
                    d = (reach + .5 + hash(i, 204)) * (1 - t);
                    a += t * t * 2.4;
                    up = (hash(i, 206) - .3) * 1.6 * (1 - t) - (feel == Feel.GRAVITY ? .5 * t : 0);
                    angle = age * .1 + i;
                }
                case JUMP -> { // here, then there
                    int hop = (int) (age / 2.5) + i * 13;
                    a = hash(hop, 207) * TAU;
                    d = reach * .5 + .55 * hash(hop, 208);
                    up = (hash(hop, 209) - .4) * 1.3;
                    angle = hop;
                    grow = fade * (.5 + .5 * hash(hop, 210));
                }
                case STREAK -> { // lines of speed, level with the ground
                    d = reach * .5 + .3 + .5 * hash(i, 204);
                    up = (hash(i, 206) - .4) * 1.5;
                }
                case TWINKLE -> { // hangs still and blinks
                    d = reach * .6 + .2 + .8 * hash(i, 204);
                    up = (hash(i, 206) - .35) * 1.6;
                    grow *= .45 + .55 * Math.abs(Math.sin(age * .35 + i * 1.7));
                    angle = feel == Feel.STARS ? 0 : age * .08;
                }
                default -> { // floating in the air, turning slowly and sinking a little
                    a += age * .02;
                    d = reach * .7 + .25 + .6 * hash(i, 204);
                    up = (hash(i, 206) - .35) * 1.4 - .4 * t;
                    angle = feel == Feel.ICE || feel == Feel.TIME ? age * .05 + i : Math.sin(age * .1 + i) * .35;
                }
            }
            boolean press = feel == Feel.GRAVITY && i % 2 == 1;
            if (press) { // the weight itself: short lines coming straight down
                a = hash(i, 201) * TAU;
                d = reach * .4 + .9 * hash(i, 204);
                up = 1.5 - 2.4 * t * t;
                angle = Math.PI / 2;
            }
            double x = SPOTS[k] + Math.cos(a) * d, y = SPOTS[k + 1] + up, z = SPOTS[k + 2] + Math.sin(a) * d;
            if (feel == Feel.LIGHTNING && i % 2 == 0) { // an arc snapping from the spell to somewhere near it
                arc(sink, tones, SPOTS[k], SPOTS[k + 1], SPOTS[k + 2], x, y, z, (int) (age / 2.5) + i * 13, (float) grow);
                continue;
            }
            boolean haze = i % 5 == 4 && (feel == Feel.ICE || feel == Feel.EARTH);
            if (haze) billboard(sink, feel == Feel.ICE ? MIST : DUST, tones, x, y - .3, z, .7 + .7 * t, 0, (float) (.28 * grow));
            else billboard(sink, press ? DASH : bit(feel, i), tones, x, y, z, (press ? .5 : feel.size) * (.7 + .6 * hash(i, 205)) * grow, angle,
                    feel == Feel.GUNS ? .45f : feel == Feel.SPEED ? .7f : .95f);
        }
    }

    /** A thin jagged arc of pixels between two points, a new one every few ticks. */
    private static void arc(MeshFx.Sink sink, int[] tones, double x0, double y0, double z0, double x1, double y1, double z1, int seed, float alpha) {
        int n = 14;
        double ox = 0, oy = 0, oz = 0, tx = 0, ty = 0, tz = 0;
        for (int i = 0; i <= n; i++) {
            if (i % 3 == 0) { // the next kink
                ox = tx;
                oy = ty;
                oz = tz;
                tx = (hash(seed + i, 221) - .5) * .5;
                ty = (hash(seed + i, 222) - .5) * .5;
                tz = (hash(seed + i, 223) - .5) * .5;
            }
            double t = i / (double) n, k = i % 3 / 3.0;
            billboard(sink, DOT, tones, x0 + (x1 - x0) * 1.5 * t + ox + (tx - ox) * k, y0 + (y1 - y0) * 1.5 * t + oy + (ty - oy) * k,
                    z0 + (z1 - z0) * 1.5 * t + oz + (tz - oz) * k, .1 * (1.2 - .7 * t), 0, alpha);
        }
    }

    private static double hash(int i, int salt) {
        return MoveShapes.hash(i, salt);
    }

    // ---- Elements that run: water, wind and flame ----

    /** The shapes a stream can take: they stand in for the meshes of the solid schools. */
    enum Flow { JET, BALL, SHEET, LOOP, ARC }

    private static final int MAX_RINGS = 24, MAX_SIDES = 8;
    private static final double[] TUBE = new double[(MAX_RINGS + 1) * MAX_SIDES * 3], CENTRE = new double[(MAX_RINGS + 1) * 3];
    private static final double[] Q = new double[3], KEY = new double[3];

    /**
     * One body of the element in the pose set: a tube that sways and bulges as it runs, with bright streaks sliding
     * along it and foam, or the hottest part of the flame, at its tips. {@code from}..{@code to} is its extent along local Z for jets, or half its angle for arcs.
     */
    static void stream(FxTarget out, Feel feel, FxPose p, Flow flow, double from, double to, double thickX, double thickY,
                      int tint, boolean second, double age, int seed, boolean low) {
        boolean loop = flow == Flow.LOOP, round = loop || flow == Flow.ARC;
        double span = round ? (loop ? TAU : 2 * to) * Math.max(Math.abs(p.sx), Math.abs(p.sz)) : (to - from) * p.sz;
        int rings = Math.clamp((int) (span / (Math.max(.08, Math.min(thickX, thickY)) * 1.1)), 5, low ? 8 : loop ? MAX_RINGS : 16);
        int sides = low ? 5 : MAX_SIDES;
        if (feel == Feel.WIND) { // air: thin ribbons, further apart
            thickX *= .6;
            thickY *= .6;
        }
        double quick = feel == Feel.WATER ? 1 : 1.7;
        age *= quick;
        double thin = Math.min(thickX, thickY) * (feel == Feel.WIND ? 1.8 : 1), sway = flow == Flow.BALL ? 0 : Math.min(thin * .75, span * .09);
        for (int i = 0; i <= rings; i++) {
            double t = i / (double) rings, wave = Math.sin(t * TAU * (loop ? 3 : 1.3) - age * .55 + seed * 1.9);
            double swell = 1 + .2 * Math.sin(t * TAU * (loop ? 5 : 2.4) - age * .8 + seed);
            double fat = switch (flow) {
                case JET -> Math.pow(Math.sin(Math.PI * (.06 + .9 * t)), .75);
                case BALL -> Math.sqrt(Math.max(.004, 1 - Math.pow(t * 1.96 - .98, 2)));
                case SHEET -> .55 + .45 * Math.sin(Math.PI * Math.min(1, t + .25));
                case LOOP -> .85;
                case ARC -> Math.pow(Math.sin(Math.PI * (.03 + .94 * t)), .8);
            } * swell;
            if (!loop && (i == 0 || i == rings)) fat = .02; // closed ends
            // The centre of this ring, and the two directions across the stream (all in world units along the pose).
            double cx, cy, cz, nx, ny, nz, bx, by, bz;
            if (loop) {
                double a = t * TAU;
                nx = Math.cos(a);
                ny = Math.sin(a);
                nz = 0;
                double r = 1 + .06 * wave;
                cx = nx * p.sx * r;
                cy = ny * p.sy * r;
                cz = wave * sway;
                bx = by = 0;
                bz = 1;
            } else if (flow == Flow.ARC) {
                double a = (t * 2 - 1) * to;
                nx = Math.sin(a);
                ny = 0;
                nz = Math.cos(a);
                cx = nx * p.sx;
                cy = wave * sway;
                cz = (nz - 1) * p.sz;
                bx = bz = 0;
                by = 1;
            } else if (flow == Flow.SHEET) {
                cx = 0;
                cy = (from + (to - from) * t) * p.sy;
                cz = wave * sway;
                nx = 1;
                bz = 1;
                ny = nz = bx = by = 0;
            } else {
                cx = wave * sway * (.35 + t * .65);
                cy = Math.cos(t * TAU * 1.1 - age * .45 + seed) * sway * .7;
                cz = (from + (to - from) * t) * p.sz;
                nx = 1;
                by = 1;
                ny = nz = bx = bz = 0;
            }
            put(p, cx, cy, cz, CENTRE, i * 3);
            for (int j = 0; j < sides; j++) {
                double a = j * TAU / sides, w = 1 + .09 * Math.sin(a * 2 + age * .6 + i);
                double e = Math.cos(a) * thickX * fat * w, f = Math.sin(a) * thickY * fat * w;
                put(p, cx + nx * e + bx * f, cy + ny * e + by * f, cz + nz * e + bz * f, TUBE, (i * sides + j) * 3);
            }
        }
        paint(out, feel, p, flow, rings, sides, tint, second, age, seed, low);
    }

    private static final int MAX_LINKS = 48;
    private static final double[] LINKS = new double[MAX_LINKS * 4];
    private static int links;

    /** Adds one joint of a long body (a whip, a serpent, a coil), to be drawn as one unbroken stream by {@link #rope}. */
    static void joint(FxPose p, double r) {
        if (links == MAX_LINKS) return;
        LINKS[links * 4] = p.ox;
        LINKS[links * 4 + 1] = p.oy;
        LINKS[links * 4 + 2] = p.oz;
        LINKS[links++ * 4 + 3] = r;
    }

    /** Draws the joints collected this frame as one stream running through all of them. */
    static void rope(FxTarget out, Feel feel, FxPose p, int tint, double age, boolean low) {
        int n = links;
        links = 0;
        if (n < 2) return;
        int rings = Math.clamp(n * 2L, 8, MAX_RINGS), sides = low ? 5 : MAX_SIDES;
        double thick = feel == Feel.WIND ? .55 : 1;
        for (int i = 0; i <= rings; i++) {
            double t = i / (double) rings, at = t * (n - 1);
            int a = Math.min(n - 2, (int) at);
            double k = at - a, r = 0;
            for (int q = 0; q < 4; q++) { // a smooth curve through the joints
                double p0 = LINKS[Math.max(0, a - 1) * 4 + q], p1 = LINKS[a * 4 + q], p2 = LINKS[(a + 1) * 4 + q], p3 = LINKS[Math.min(n - 1, a + 2) * 4 + q];
                double value = .5 * (2 * p1 + (p2 - p0) * k + (2 * p0 - 5 * p1 + 4 * p2 - p3) * k * k + (3 * p1 - p0 - 3 * p2 + p3) * k * k * k);
                if (q < 3) CENTRE[i * 3 + q] = value;
                else r = value;
            }
            RADII[i] = i == 0 || i == rings ? .02 : Math.max(.03, r * thick * (1 + .16 * Math.sin(t * 14 - age * .9)) * Math.min(1, .55 + 3 * Math.min(t, 1 - t)));
        }
        for (int i = 0; i <= rings; i++) {
            int a = Math.max(0, i - 1) * 3, b = Math.min(rings, i + 1) * 3;
            double dx = CENTRE[b] - CENTRE[a], dy = CENTRE[b + 1] - CENTRE[a + 1], dz = CENTRE[b + 2] - CENTRE[a + 2], l = Math.max(1e-6, Math.sqrt(dx * dx + dy * dy + dz * dz));
            dx /= l;
            dy /= l;
            dz /= l;
            double sx = -dz, sz = dx, flat = Math.max(1e-6, Math.hypot(sx, sz)); // sideways, then the direction across both
            sx /= flat;
            sz /= flat;
            double ux = -dy * sz, uy = dx * sz - dz * sx, uz = dy * sx;
            if (dy * dy > .98) {
                sx = 1;
                sz = 0;
                ux = 0;
                uy = 0;
                uz = 1;
            }
            for (int j = 0; j < sides; j++) {
                double w = j * TAU / sides, c = Math.cos(w) * RADII[i], d = Math.sin(w) * RADII[i];
                int o = (i * sides + j) * 3;
                TUBE[o] = CENTRE[i * 3] + sx * c + ux * d;
                TUBE[o + 1] = CENTRE[i * 3 + 1] + uy * d;
                TUBE[o + 2] = CENTRE[i * 3 + 2] + sz * c + uz * d;
            }
        }
        paint(out, feel, p, Flow.JET, rings, sides, tint, false, age, 3, low);
    }

    private static final double[] RADII = new double[MAX_RINGS + 1];

    /** Colours the tube laid out in {@link #TUBE}: light and shade, running streaks, and foam at the tips. */
    private static void paint(FxTarget out, Feel feel, FxPose p, Flow flow, int rings, int sides, int tint, boolean second,
                              double age, int seed, boolean low) {
        MeshFx.keyLight(p, KEY);
        int[] tones = tones(feel, tint);
        boolean flip = inward(sides);
        var body = out.translucent();
        double stream = age * (flow == Flow.BALL ? .25 : .7);
        for (int i = 0; i < rings; i++)
            for (int j = 0; j < sides; j++) {
                int j1 = (j + 1) % sides;
                double lit = facing(i, j, j1, sides);
                // Two bright lines wind slowly round the stream and slide along it in dashes; the tips break into foam.
                double t = (i + .5) / rings, wind = (j + .5) / sides * TAU + t * 2.2 - age * .12 + seed;
                boolean dash = Math.sin(i * 1.05 - stream + seed) > -.35;
                boolean tip = flow == Flow.SHEET ? i == rings - 1 && seed % 2 == 0 : flow == Flow.JET ? i == rings - 1 || i == 0 : flow == Flow.ARC && (i == 0 || i == rings - 1);
                boolean crest = flow == Flow.ARC && Math.cos((j + .5) / sides * TAU) > .72;
                int tone = tip || crest && dash ? 4 : dash && Math.cos(wind) > .84 ? flow == Flow.SHEET ? 3 : 4 : Math.cos(wind + 2.6) > .84 ? 3
                        : lit > .15 ? 2 : lit > -.45 ? 1 : 0;
                if (second && tone < 3) tone++;
                int color = Materials.argb(feel == Feel.WIND ? tone >= 3 ? .88f : .55f : tone == 4 ? .96f : .86f, tones[tone]);
                quad(body, i * sides + j, (i + 1) * sides + j, (i + 1) * sides + j1, i * sides + j1, flip, 0, sides, color);
            }
        if (low || feel == Feel.WIND) return;
        // A soft dark line of the same colour round it, not the hard black ink of solid things.
        int ink = Materials.argb(1f, Materials.darken(tones[0], .6f));
        double wide = MeshFx.outlineWidth(.016f, p);
        for (int i = 0; i < rings; i++)
            for (int j = 0; j < sides; j++) {
                int j1 = (j + 1) % sides;
                quad(out.ink(), i * sides + j, (i + 1) * sides + j, (i + 1) * sides + j1, i * sides + j1, !flip, wide, sides, ink);
            }
    }

    private static void put(FxPose p, double x, double y, double z, double[] to, int at) {
        for (int k = 0; k < 3; k++)
            to[at + k] = (k == 0 ? p.ox : k == 1 ? p.oy : p.oz) + p.x[k] * x + p.y[k] * y + p.z[k] * z;
    }

    /** How much the face at ring i, side j looks at the light. */
    private static double facing(int i, int j, int j1, int sides) {
        double l = 1e-9, d = 0;
        for (int k = 0; k < 3; k++) {
            Q[k] = (TUBE[(i * sides + j) * 3 + k] + TUBE[(i * sides + j1) * 3 + k]) / 2 - CENTRE[i * 3 + k];
            l += Q[k] * Q[k];
            d += Q[k] * KEY[k];
        }
        return d / Math.sqrt(l);
    }

    /** True when the faces are wound facing the inside of the tube (depends on the pose and the kind of stream). */
    private static boolean inward(int sides) {
        int a = sides, b = 2 * sides, c = 2 * sides + 1;
        double ux = TUBE[b * 3] - TUBE[a * 3], uy = TUBE[b * 3 + 1] - TUBE[a * 3 + 1], uz = TUBE[b * 3 + 2] - TUBE[a * 3 + 2];
        double vx = TUBE[c * 3] - TUBE[a * 3], vy = TUBE[c * 3 + 1] - TUBE[a * 3 + 1], vz = TUBE[c * 3 + 2] - TUBE[a * 3 + 2];
        double nx = uy * vz - uz * vy, ny = uz * vx - ux * vz, nz = ux * vy - uy * vx;
        return nx * (TUBE[a * 3] - CENTRE[3]) + ny * (TUBE[a * 3 + 1] - CENTRE[4]) + nz * (TUBE[a * 3 + 2] - CENTRE[5]) < 0;
    }

    private static void quad(MeshFx.Sink sink, int a, int b, int c, int d, boolean flip, double push, int sides, int color) {
        for (int n = 0; n < 4; n++) {
            int m = flip ? 3 - n : n, v = m == 0 ? a : m == 1 ? b : m == 2 ? c : d, o = v / sides * 3;
            double x = TUBE[v * 3], y = TUBE[v * 3 + 1], z = TUBE[v * 3 + 2];
            if (push > 0) {
                double dx = x - CENTRE[o], dy = y - CENTRE[o + 1], dz = z - CENTRE[o + 2], l = Math.max(1e-6, Math.sqrt(dx * dx + dy * dy + dz * dz));
                x += dx / l * push;
                y += dy / l * push;
                z += dz / l * push;
            }
            sink.vertex((float) x, (float) y, (float) z, color, Materials.Tile.WHITE.u(.5f), Materials.Tile.WHITE.v(.5f), MeshFx.FULL_BRIGHT);
        }
    }
}
