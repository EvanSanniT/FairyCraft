package com.arcaneguilds.magic.client.fx;

import com.arcaneguilds.magic.client.fx.Materials.Material;
import com.arcaneguilds.magic.client.fx.ElementFeel.Feel;
import com.arcaneguilds.magic.client.fx.MoveShapes.Frame;
import com.arcaneguilds.magic.kit.SlayerLookTable.Look;

import java.util.Set;

/**
 * Phase 4 Part 7: the shared motions spell looks are made of (jaws snapping shut, a drill, a dragon's tail, a ring of
 * pillars...), drawn in the spell's element. Which spell gets which motion is in
 * {@link com.arcaneguilds.magic.kit.SpellLookTables}.
 *
 * <p><b>Slayer spells are made of particles, not models</b> (Evan, Dec 22 2026: the solid 3D version "looks tacky";
 * the same thing was fixed once before on the Roars and Iron Fist). A motion places parts, and for a Slayer
 * {@link #part} fills each part's outline with overlapping pixel flames; only iron, ice and a few recognisable
 * objects keep a thin solid core inside them. Every other school draws the parts as cel-shaded shapes with an ink
 * outline and pixel particles round them, the style Evan likes there.
 *
 * <p>Forward motions run along +Z from the hand to where the spell ends. Ground motions stand on the floor with +Y
 * up, round the caster (bursts, guards), an aimed spot (rains) or the target (binds and hits). No warning circles,
 * no terrain, no per-frame mesh building; {@code low} draws about half the flames.
 */
public final class SpellMotions {
    private SpellMotions() {}

    private static final double TAU = Math.PI * 2;

    /** Motions that stand on the floor. Every other motion flies forward from the caster. */
    public static final Set<String> GROUND = Set.of("rain", "pillar", "tornado", "ring", "nova", "bloom", "orbit",
            "wall", "mantle", "shell", "eclipse", "cage", "coil", "whirl", "halo", "crown", "heal", "galaxy", "cloud",
            "wingburst", "tesla", "spokes", "drop", "volley", "maw", "sash", "palm", "kite", "grip", "swift", "mirage", "foam",
            "statue", "deck", "deal", "sign", "stars", "runes", "array", "totems");

    /** Motions that last while a guard or a hold does: they loop by age instead of playing once. */
    private static final Set<String> HELD = Set.of("orbit", "wall", "mantle", "shell", "cage", "coil", "crown", "heal",
            "galaxy", "tesla", "sash", "kite", "grip", "shield", "swift", "mirage", "foam", "statue", "deck", "hand", "sign", "runes", "totems");

    public static final Set<String> FORWARD = Set.of("fist", "rake", "cross", "jaws", "spear", "drill", "helix",
            "sword", "wave", "upper", "slam", "tail", "flail", "wings", "ball", "needles", "cannon", "breath", "dive",
            "chain", "serpent", "spikes", "fan", "bolt", "ghosts", "comet", "wheel", "shards", "seal", "gate",
            "phoenix", "sinking", "fork", "flask", "pulse", "cloudshot", "shield",
            "paw", "flock", "bubbles", "toss", "horns", "turtle", "gaze", "mound",
            "cards", "hand", "shot", "star", "word", "circles", "dolls");

    /** How a school's element looks: its pixel flames (a second kind for dual modes), its solid material, its glow. */
    private record Style(String puff, String puff2, Material hard, Material accent, int glow) {
        Style(String puff, Material hard, int glow) { this(puff, puff, hard, hard, glow); }
    }

    private static Material mat(String id, Materials.Tile tile, int lit, int shade, int glow) {
        return new Material(id, tile, lit, shade, glow, 1f, .024f);
    }

    static final Material FLAME = mat("slayer_flame", Materials.Tile.FLAME, 0xFF9A3A, 0xC93A1A, 0xFFE9A0),
            CRIMSON = mat("slayer_crimson", Materials.Tile.FLAME, 0xF0502E, 0x8E1616, 0xFFB08A),
            BLACK_FLAME = mat("slayer_black_flame", Materials.Tile.FLAME, 0x4A1A2C, 0x1A0B14, 0xED4267),
            EMBER = mat("slayer_ember", Materials.Tile.FLAME, 0xE03A5E, 0x7A1230, 0xFF9DB0),
            DEVIL_ICE = mat("slayer_ice", Materials.Tile.ICE, 0xBFE4FF, 0x4C86CC, 0xE9F8FF),
            BLACK_ICE = mat("slayer_black_ice", Materials.Tile.ICE, 0x4A6FB0, 0x1B2C5C, 0xB9DEFF),
            VOLT = mat("slayer_volt", Materials.Tile.LIGHTNING, 0xFFE25A, 0xC98A1E, 0xFFFFEA),
            BLACK_VOLT = mat("slayer_black_volt", Materials.Tile.LIGHTNING, 0x4B2F66, 0x190F26, 0xB489E3),
            VIOLET = mat("slayer_violet", Materials.Tile.LIGHTNING, 0x9C6AD0, 0x553088, 0xE2C8FF),
            VENOM = mat("slayer_venom", Materials.Tile.EARTH, 0xA9D24E, 0x55752A, 0xE9F5B5),
            VENOM_DARK = mat("slayer_venom_dark", Materials.Tile.DEMON, 0x7A4A8C, 0x3F2350, 0xCDE779),
            SHADE = mat("slayer_shade", Materials.Tile.DEMON, 0x6E4A92, 0x281A3A, 0xBB8CDB),
            GALE = mat("slayer_gale", Materials.Tile.WIND, 0xCFFFEE, 0x6FBFA6, 0xF2FFFA),
            BLACK_GALE = mat("slayer_black_gale", Materials.Tile.WIND, 0x3E6A60, 0x14231F, 0x80B9AA),
            HOLY = mat("slayer_holy", Materials.Tile.PORCELAIN, 0xFFFDF2, 0xCFC4EC, 0xFFFFFF),
            GRIP = mat("spell_dagger_grip", Materials.Tile.HIDE, 0x7A4A2C, 0x4C2B1A, 0xB07A50),
            GOLD = mat("slayer_gold", Materials.Tile.PORCELAIN, 0xFFE08A, 0xC8912E, 0xFFFDF2),
            FANG_BONE = mat("slayer_fang", Materials.Tile.BONE, 0xFFF8E6, 0xCDBB98, 0xFFFFFF);

    private static final Material[] PRISM = {
            mat("prism_red", Materials.Tile.PORCELAIN, 0xFF7B7B, 0xC04A5A, 0xFFFFFF),
            mat("prism_gold", Materials.Tile.PORCELAIN, 0xFFD95C, 0xC8912E, 0xFFFFFF),
            mat("prism_green", Materials.Tile.PORCELAIN, 0x86E88C, 0x3E9C5A, 0xFFFFFF),
            mat("prism_blue", Materials.Tile.PORCELAIN, 0x7CC4FF, 0x3A72C4, 0xFFFFFF),
            mat("prism_violet", Materials.Tile.PORCELAIN, 0xC79BFF, 0x7B4CC0, 0xFFFFFF)};

    private static Style style(String id) {
        return switch (id) {
            case "crimson" -> CRIMSON_STYLE;
            case "god_fire" -> GOD_FIRE;
            case "ice" -> ICE;
            case "black_ice" -> DARK_ICE;
            case "iron" -> IRON;
            case "iron_shadow" -> IRON_SHADOW;
            case "lightning" -> LIGHTNING;
            case "fire_lightning" -> FIRE_LIGHTNING;
            case "god_lightning" -> GOD_LIGHTNING;
            case "poison" -> POISON;
            case "dark" -> DARK;
            case "wind" -> WIND;
            case "god_wind" -> GOD_WIND;
            case "white" -> WHITE;
            case "white_dark" -> WHITE_DARK;
            case "prism" -> PRISM_STYLE;
            case "fire" -> FIRE;
            default -> tinted(id);
        };
    }

    private record Tinted(String id, int tint) {}

    private static final java.util.Map<Tinted, Style> TINTED = new java.util.HashMap<>();

    /** Schools of many creatures and elements: the style names the stuff it is made of, the spell's tint colours it. */
    private static Style tinted(String id) {
        if (TINTED.size() > 400) TINTED.clear(); // colour-cycling tints
        return TINTED.computeIfAbsent(new Tinted(id, tint), k -> {
            Materials.Tile tile = switch (id) {
                case "fur" -> Materials.Tile.FUR;
                case "feather" -> Materials.Tile.SILK;
                case "water" -> Materials.Tile.WATER;
                case "scale" -> Materials.Tile.CHITIN;
                case "shell" -> Materials.Tile.HIDE;
                case "stone" -> Materials.Tile.EARTH;
                case "ember" -> Materials.Tile.FLAME;
                case "gloom" -> Materials.Tile.DEMON;
                case "bone" -> Materials.Tile.BONE;
                case "spark" -> Materials.Tile.LIGHTNING;
                case "brass" -> Materials.Tile.STEEL;
                default -> Materials.Tile.PORCELAIN;
            };
            String puff = switch (id) {
                case "ember" -> "tinted_fire";    // a coloured fire: its flames take the spell's colour
                case "gloom" -> "dark";
                case "spark" -> "lightning";
                default -> "wind";  // shaded from the tint
            };
            int c = k.tint;
            return new Style(puff, puff, mat(id + "_" + c, tile, c, Materials.darken(c, .55f), Materials.lighten(c, .6f)),
                    mat(id + "_light_" + c, tile, Materials.lighten(c, .5f), Materials.darken(c, .85f), 0xFFFFFF),
                    Materials.lighten(c, .55f));
        });
    }

    private static final Style FIRE = new Style("fire", "fire", FLAME, CRIMSON, 0xFFC24A),
            DRAGON = new Style("dragon_fire", "dragon_fire", FLAME, CRIMSON, 0xFFC24A),
            DRAGON_CRIMSON = new Style("dragon_fire", "dragon_deep", CRIMSON, FLAME, 0xFF8A4A),
            CRIMSON_STYLE = new Style("fire", "fire", CRIMSON, FLAME, 0xFF8A4A),
            GOD_FIRE = new Style("god_fire", "god_fire", BLACK_FLAME, EMBER, 0xED4267),
            ICE = new Style("ice", "ice", DEVIL_ICE, BLACK_ICE, 0xB9DEFF),
            DARK_ICE = new Style("ice", "ice", BLACK_ICE, DEVIL_ICE, 0x8FC0FF),
            IRON = new Style("iron", Materials.IRON, 0xE2EBF5),
            IRON_SHADOW = new Style("iron", "dark", Materials.IRON, SHADE, 0xBB8CDB),
            LIGHTNING = new Style("lightning", "lightning", VOLT, VIOLET, 0xFFF08D),
            FIRE_LIGHTNING = new Style("dragon_fire", "lightning", CRIMSON, VOLT, 0xFFC24A),
            GOD_LIGHTNING = new Style("god_lightning", "god_lightning", BLACK_VOLT, VIOLET, 0xB489E3),
            POISON = new Style("poison", "dark", VENOM, VENOM_DARK, 0xCDE779),
            DARK = new Style("dark", "dark", SHADE, VENOM_DARK, 0xBB8CDB),
            WIND = new Style("wind", "wind", GALE, HOLY, 0xE0FFF4),
            GOD_WIND = new Style("god_wind", "god_wind", BLACK_GALE, GALE, 0x80B9AA),
            WHITE = new Style("white", "gold", HOLY, GOLD, 0xFFF3C8),
            WHITE_DARK = new Style("white", "dark", HOLY, SHADE, 0xDAD8FA),
            PRISM_STYLE = new Style("white", "gold", HOLY, GOLD, 0xFFFFFF);

    /** Materials a look uses: for the impact marks and hit debris, which read the preset's material. */
    public static Material material(String styleId, int rgb) {
        tint = rgb;
        return style(styleId).hard;
    }

    // Shared low-poly parts, all pointing along +Z.
    static final FxMesh SPIKE = Primitives.lance(1, .16, 6, .15), FANG = Primitives.lance(1, .2, 5, .05),
            BLADE = Primitives.blade(1, .2, .07), QUILL = Primitives.lance(1, .16, 4, .12),
            CRES = Primitives.crescent(1, 1.2, .36, .12, 8), THIN_CRES = Primitives.crescent(1, 1.35, .2, .07, 9),
            HOOK = Primitives.crescent(1, 1.0, .5, .3, 6), RING = Primitives.ring(1, .07, 20, 4),
            LINK = Primitives.ring(1, .34, 8, 4), ORB = Primitives.sphere(1, 1), GEM = Primitives.sphere(1, 0),
            BOX = Primitives.slab(1, 1, 1), STAR4 = Primitives.star(4, .34), STAR6 = Primitives.star(6, .5),
            PLATE = Primitives.petal(1, .78, .22), ROD = Primitives.prism(6, .9);

    private static final FxPose POSE = new FxPose();
    private static final double[] A = new double[3], B = new double[3], D = new double[3], E = new double[3];
    private static final Frame SPOT = new Frame();

    // What is being drawn right now (render thread only, like the other shape classes).
    private static FxTarget out;
    private static Frame fr;
    private static Style st;
    private static boolean low;
    private static int tint;
    private static double age;
    private static boolean prism;

    private static double hash(int i, int salt) {
        return MoveShapes.hash(i, salt);
    }

    // ---- Parts ----

    static void puff(double x, double y, double z, double size, double tilt, int i) {
        // Loose flames give way to the ones that draw the shape.
        if (!loose || size < .05 || puffs > (low ? MAX_PUFFS / 3 : MAX_PUFFS * 2 / 3)) return;
        puffs++;
        fr.at(x, y, z, A);
        if (ElementFeel.trails(feel)) {
            if (fog) ElementFeel.billow(out, feel, tint, A[0], A[1], A[2], size, age, i);
            else ElementFeel.puff(out, feel, tint, A[0], A[1], A[2], size, age, i);
            return;
        }
        Step33Shapes.risingPuff(out, i % 2 == 0 ? st.puff : st.puff2, tint, i % 3 != 1, A[0], A[1], A[2], size, tilt, 1f);
    }

    /**
     * One part of a shape at a local point, pointing along a local direction. Evan (Dec 22): solid 3D parts look tacky,
     * so a part is a run of overlapping pixel flames in the mesh's outline, like the Roars. Only iron and ice (and
     * things that must be recognised: an anvil, a gate, a bottle) keep a thin solid core inside those flames.
     */
    static void part(FxMesh mesh, double x, double y, double z, double dx, double dy, double dz, double roll,
                             double sx, double sy, double sz, Material m) {
        if (Math.min(Math.abs(sx), Math.min(Math.abs(sy), Math.abs(sz))) < .012) return;
        fr.at(x, y, z, A);
        fr.dir(dx, dy, dz, D);
        POSE.origin(A[0], A[1], A[2]).aim(D[0], D[1], D[2]).roll(roll).scale(sx, sy, sz);
        body(mesh, m);
    }

    /** A part whose long side stands up along the frame's up, facing a local direction (plates, petals). */
    static void plate(FxMesh mesh, double x, double y, double z, double yaw, double lean, double sx, double sy,
                              double sz, Material m) {
        if (Math.min(sx, Math.min(sy, sz)) < .012) return;
        fr.at(x, y, z, A);
        double s = Math.sin(yaw), c = Math.cos(yaw), ls = Math.sin(lean), lc = Math.cos(lean);
        fr.dir(c, 0, -s, B);            // right
        fr.dir(s * ls, lc, c * ls, D);  // up, leaning toward the way it faces
        fr.dir(s * lc, -ls, c * lc, E); // forward
        POSE.origin(A[0], A[1], A[2]).axes(B, D, E).scale(sx, sy, sz);
        body(mesh, m);
    }

    private static boolean solid(Material m) {
        return m == Materials.IRON || m == DEVIL_ICE || m == BLACK_ICE;
    }

    /** What this school's parts are made of ({@link ElementFeel}); NONE draws them as plain cel-shaded shapes. */
    private static Feel feel = Feel.NONE;
    private static boolean fog;
    private static int parts;

    /** True when the shapes are the element itself, running and swaying, not a creature, a word or a thing made of it. */
    private static boolean flows, rope;
    private static double lash;
    private static final Set<String> THINGS = Set.of("flock", "paw", "horns", "turtle", "jaws", "ghosts", "mirage", "statue",
            "word", "runes", "cards", "hand", "deck", "deal", "shot", "dolls", "totems", "flask", "gate", "star", "stars",
            "sign", "fist", "knuckles", "circles", "array", "seal", "mound", "drop", "comet", "slam");

    /** A part as the element itself: the same place and size as the mesh, but it runs, sways and foams or flickers. */
    private static void running(FxMesh mesh, Material m) {
        if (rope && mesh == FANG) return; // a stream has no spines or teeth
        boolean second = m != st.hard;
        double sx = Math.abs(POSE.sx), sy = Math.abs(POSE.sy), sz = Math.abs(POSE.sz);
        int seed = parts++;
        if (mesh == ORB || mesh == GEM) {
            double r = Math.cbrt(sx * sy * sz);
            ElementFeel.spot(POSE, 0, r);
            if (rope) {
                ElementFeel.joint(POSE, r * lash);
                return;
            }
            double k = 1 / Math.max(.01, sz);
            ElementFeel.stream(out, feel, POSE, ElementFeel.Flow.BALL, -r * k, r * k, r, r, tint, second, age, seed, low);
        } else if (mesh == RING || mesh == LINK || mesh == STAR4 || mesh == STAR6) {
            double r = Math.max(sx, sy), w = mesh == LINK ? .34 * r : Math.clamp(.13 * r, .07, .2);
            ElementFeel.spot(POSE, 0, r);
            ElementFeel.stream(out, feel, POSE, ElementFeel.Flow.LOOP, 0, 0, w, w, tint, second, age, seed, low);
        } else if (mesh == CRES || mesh == THIN_CRES || mesh == HOOK) {
            double r = Math.max(sx, sz), w = Math.clamp(r * (mesh == THIN_CRES ? .13 : .2), .07, .4);
            ElementFeel.spot(POSE, 0, r * .6);
            ElementFeel.stream(out, feel, POSE, ElementFeel.Flow.ARC, 0, mesh == HOOK ? 1.0 : mesh == CRES ? 1.2 : 1.35, w, w * .7, tint, second, age, seed, low);
        } else if (mesh == PLATE) {
            ElementFeel.spot(POSE, 0, sy * .5);
            ElementFeel.stream(out, feel, POSE, ElementFeel.Flow.SHEET, 0, 1, Math.max(.1, sx * .42), Math.max(.06, sz * .1), tint, second, age, seed, low);
        } else {
            boolean box = mesh == BOX, rod = mesh == ROD;
            double from = box || rod ? -.5 : mesh == BLADE ? 0 : -.15, wx = box || rod ? sx * .55 : Math.max(.05, sx * .17), wy = box || rod ? sy * .55 : Math.max(.05, sy * .17);
            ElementFeel.spot(POSE, .5 + from, Math.max(sz * .4, wx));
            ElementFeel.stream(out, feel, POSE, ElementFeel.Flow.JET, from, from + 1, wx, wy, tint, second, age, seed, low);
        }
    }

    /** A breath of water is a gush: streams that twist round each other and spread, not a row of balls. */
    private static void gush(double len, double s, double u) {
        double head = Math.min(1, u * 2.4), tail = Math.max(0, u * 2.4 - 1.5);
        if (head - tail < .08) return;
        for (int k = 0; k < (low ? 2 : 4); k++) {
            for (int i = 0; i <= 10; i++) {
                double t = tail + (head - tail) * i / 10, a = k * TAU / 4 + t * 5 - age * .3, wide = (.08 + .5 * t) * s;
                fr.at(Math.cos(a) * wide, Math.sin(a) * wide * .8 - .1, .4 + (len - .4) * t, A);
                POSE.origin(A[0], A[1], A[2]).scale(1);
                ElementFeel.joint(POSE, (.12 + .24 * t) * s);
                if (i == 10) ElementFeel.spot(POSE, 0, .6 * s);
            }
            ElementFeel.rope(out, feel, POSE, tint, age + k * 5, low);
        }
    }

    /** Fire has no hard surface: tongues of flame lick up all over the burning shape. */
    private static void flames() {
        int n = ElementFeel.spots(), most = Math.min(low ? 4 : 22, (low ? 10 : 46) - puffs); // fewer when the shape already flames
        for (int i = 0; i < most && n > 0; i++) {
            int k = i % n;
            double reach = ElementFeel.spot(k, 3), a = hash(i, 231) * TAU, t = (age * .09 + hash(i, 232)) % 1;
            double size = Math.clamp(reach * 1.1, .25, .9) * (1.15 - .7 * t);
            Step33Shapes.risingPuff(out, i % 2 == 0 ? st.puff : st.puff2, tint, i % 3 != 1, ElementFeel.spot(k, 0) + Math.cos(a) * reach * .6,
                    ElementFeel.spot(k, 1) + reach * (.1 + .9 * t), ElementFeel.spot(k, 2) + Math.sin(a) * reach * .6, size, 0, 1f);
        }
    }

    private static final int KINKS = 13;
    private static final double[] HOOP = new double[(KINKS + 1) * 3];
    private static final FxPose SEGMENT = new FxPose();

    /** A ring of lightning: current jumping round in a circle, with new kinks every other tick, never a smooth hoop. */
    private static void crackle(Material m) {
        int step = parts++ * 17 + (int) (age / 2), n = low ? 7 : KINKS;
        double big = Math.max(Math.abs(POSE.sx), Math.abs(POSE.sy)), w = Math.clamp(big * .11, .04, .14);
        ElementFeel.spot(POSE, 0, big);
        for (int i = 0; i <= n; i++) {
            int k = i % n;
            double a = k * TAU / n, r = 1 + (hash(step + k, 241) - .5) * .42, z = (hash(step + k, 242) - .5) * .35 * big;
            for (int q = 0; q < 3; q++)
                HOOP[i * 3 + q] = (q == 0 ? POSE.ox : q == 1 ? POSE.oy : POSE.oz) + POSE.x[q] * Math.cos(a) * r * POSE.sx + POSE.y[q] * Math.sin(a) * r * POSE.sy + POSE.z[q] * z;
        }
        for (int i = 0; i < n; i++) {
            double dx = HOOP[i * 3 + 3] - HOOP[i * 3], dy = HOOP[i * 3 + 4] - HOOP[i * 3 + 1], dz = HOOP[i * 3 + 5] - HOOP[i * 3 + 2];
            SEGMENT.origin(HOOP[i * 3] + dx / 2, HOOP[i * 3 + 1] + dy / 2, HOOP[i * 3 + 2] + dz / 2).aim(dx, dy, dz)
                    .scale(w, w, Math.sqrt(dx * dx + dy * dy + dz * dz) * 1.08);
            MeshFx.body(BOX, SEGMENT, m, MeshFx.FULL_BRIGHT, out.solid());
            if (!low) MeshFx.outline(BOX, SEGMENT, MeshFx.outlineWidth(m.outline() * .7f, SEGMENT), Materials.INK, out.ink());
        }
    }

    /** Clear ice: pale and bright inside, with small crystals growing out of the bigger parts. */
    private static void ice(FxMesh mesh, Material m) {
        if (m == BLACK_ICE) m = CLEAR_ICE;
        else if (m == DEVIL_ICE) m = FROST;
        MeshFx.body(mesh, POSE, m, MeshFx.FULL_BRIGHT, out.solid());
        if (!low) {
            MeshFx.outline(mesh, POSE, MeshFx.outlineWidth(m.outline() * .8f, POSE), Materials.INK, out.ink());
            MeshFx.glow(mesh, POSE, Materials.argb(.1f, 0xCFF0FF), out.glow());
        }
        double big = Math.max(Math.abs(POSE.sx), Math.max(Math.abs(POSE.sy), Math.abs(POSE.sz)));
        boolean box = mesh == BOX, ball = mesh == ORB || mesh == GEM;
        ElementFeel.spot(POSE, ball || box ? 0 : .4, ball ? big : big * .4);
        int seed = parts++;
        if (low || big < .45 || parts > 14 || !(box || ball)) return;
        for (int i = 0; i < 4; i++) {
            double a = hash(seed * 5 + i, 211) * TAU, e = (hash(seed * 5 + i, 212) - .5) * .8, c = Math.cos(a), d = Math.sin(a), k = box ? .5 / Math.max(Math.abs(c), Math.abs(d)) : .9 * Math.sqrt(1 - e * e);
            double[] at = ICE_AT, to = ICE_TO;
            for (int q = 0; q < 3; q++) {
                at[q] = (q == 0 ? POSE.ox : q == 1 ? POSE.oy : POSE.oz) + POSE.x[q] * c * k * POSE.sx + POSE.y[q] * d * k * POSE.sy + POSE.z[q] * e * POSE.sz;
                to[q] = POSE.x[q] * c + POSE.y[q] * d + POSE.z[q] * (e - .35);
            }
            double l = Math.clamp(big * (.3 + .25 * hash(seed + i, 213)), .15, .7);
            SPUR.origin(at[0], at[1], at[2]).aim(to[0], to[1], to[2]).scale(l * 1.3, l * 1.3, l);
            MeshFx.body(SPIKE, SPUR, i % 2 == 0 ? FROST : CLEAR_ICE, MeshFx.FULL_BRIGHT, out.solid());
            MeshFx.outline(SPIKE, SPUR, MeshFx.outlineWidth(.018f, SPUR), Materials.INK, out.ink());
        }
    }

    private static final Material FROST = mat("spell_frost", Materials.Tile.ICE, 0xE4F8FF, 0x86C8EC, 0xFFFFFF),
            CLEAR_ICE = mat("spell_clear_ice", Materials.Tile.ICE, 0xA6E0FA, 0x4F9FD6, 0xE9F8FF);
    private static final FxPose SPUR = new FxPose();
    private static final double[] ICE_AT = new double[3], ICE_TO = new double[3];

    private static void body(FxMesh mesh, Material m) {
        if (flows) {
            running(mesh, m);
            return;
        }
        if (feel == Feel.ICE) {
            ice(mesh, m);
            return;
        }
        if (feel == Feel.LIGHTNING && mesh == RING) {
            crackle(m);
            return;
        }
        if (!slayer) {
            double big = Math.max(Math.abs(POSE.sx), Math.max(Math.abs(POSE.sy), Math.abs(POSE.sz)));
            boolean middle = mesh == ORB || mesh == GEM || mesh == BOX || mesh == RING || mesh == STAR4 || mesh == STAR6;
            ElementFeel.spot(POSE, middle ? 0 : .4, middle ? big * .6 : big * .3);
            // Every other school keeps the cel-shaded shapes with an ink outline.
            MeshFx.body(mesh, POSE, m, m == Materials.IRON ? out.light() : MeshFx.FULL_BRIGHT, m.translucent() ? out.translucent() : out.solid());
            if (!low) MeshFx.outline(mesh, POSE, MeshFx.outlineWidth(m.outline() * .8f, POSE), Materials.INK, out.ink());
            return;
        }
        boolean round = mesh == ORB || mesh == GEM || mesh == LINK || mesh == RING || mesh == STAR4 || mesh == STAR6;
        if (object || solid(m) && (m == Materials.IRON || !round)) {
            // The core: smaller than the flames round it, so it never reads as a bare block.
            double k = object ? 1 : .72;
            POSE.sx *= k;
            POSE.sy *= k;
            MeshFx.body(mesh, POSE, m, m == Materials.IRON ? out.light() : MeshFx.FULL_BRIGHT, out.solid());
            if (!low) MeshFx.outline(mesh, POSE, MeshFx.outlineWidth(m.outline() * .8f, POSE), Materials.INK, out.ink());
            POSE.sx /= k;
            POSE.sy /= k;
        }
        flames(mesh, m);
    }

    /** Elements that burn, crackle, blow or smoke. Only these fly loose particles in the schools drawn as solid shapes. */
    private static final Set<String> SMOKY = Set.of("fire", "crimson", "god_fire", "ember", "lightning", "fire_lightning",
            "god_lightning", "spark", "dark", "gloom", "iron_shadow", "poison", "wind", "god_wind");
    /** Schools that borrow one of those elements for its colour, but whose spells are blades and footwork. */
    private static final Set<String> CLEAN = Set.of("arcaneguilds:high_speed", "arcaneguilds:gravity_sword");
    /** Motions that are nothing but smoke or breath: without particles there would be no spell to see. */
    private static final Set<String> FOG = Set.of("breath", "cloud", "cloudshot");

    /** Evan, Dec 22 2026: particles are for Slayer magic; any other school only gets them where the spell needs them. */
    private static boolean loose(Look look) {
        return slayer || FOG.contains(look.kind()) || look.kind().equals("gate") && look.variant() == 2
                || SMOKY.contains(look.style()) && !CLEAN.contains(look.school());
    }

    private static boolean loose;

    /** True while drawing a Slayer spell: those are made of flames alone (Evan, Dec 22 2026). */
    private static boolean slayer;
    /** True while drawing something that only makes sense as a thing (an anvil, a gate, a bottle). */
    private static boolean object;

    /** The mesh's outline as overlapping flames, in the pose just set. */
    private static void flames(FxMesh mesh, Material m) {
        String puff = m == FANG_BONE ? st == DRAGON || st == DRAGON_CRIMSON ? "dragon_hot" : "white" : m == st.accent && st.accent != st.hard ? st.puff2 : st.puff;
        int rgb = tint;
        if (prism && m != FANG_BONE) {
            puff = "wind";
            rgb = m.lit();
        }
        double sx = POSE.sx, sy = POSE.sy, sz = POSE.sz;
        if (mesh == ORB || mesh == GEM) {
            double r = (sx + sy + sz) / 3;
            blob(0, 0, 0, r * 2.5, r > .3, puff, rgb);
            if (r > .3) for (int i = 0; i < (low ? 2 : 5); i++) {
                double a = i * TAU / 5 + age * .35;
                stream(Math.cos(a) * .6, Math.sin(a) * .6, .15, -Math.sin(a), Math.cos(a), .2, r * 1.5, 1.2, i % 2 == 0, puff, rgb);
            }
        } else if (mesh == RING || mesh == LINK || mesh == CRES || mesh == THIN_CRES || mesh == HOOK) {
            boolean ring = mesh == RING || mesh == LINK;
            double r = Math.max(sx, sz), half = mesh == HOOK ? 1.0 : mesh == CRES ? 1.2 : 1.35;
            if (ring) r = Math.max(sx, sy);
            if (mesh == LINK) {
                blob(0, 0, 0, r * 2.3, false, puff, rgb);
                return;
            }
            double wide = ring ? Math.clamp(r * .42, .22, .8) : Math.clamp(r * .5, .2, 1.0);
            double arc = ring ? TAU * r : 2 * half * r;
            int n = Math.clamp((int) Math.ceil(arc / (wide * .95)), 4, low ? 7 : 14);
            for (int i = 0; i < n; i++) {
                if (ring) {
                    double a = i * TAU / n;
                    stream(Math.cos(a), Math.sin(a), 0, -Math.sin(a), Math.cos(a), 0, wide, 1.45, i % 3 == 0, puff, rgb);
                } else {
                    double t = n == 1 ? 0 : i / (n - 1.0) * 2 - 1, a = t * half;
                    stream(Math.sin(a), 0, Math.cos(a) - 1, Math.cos(a) * Math.signum(t + .001), 0, -Math.sin(Math.abs(a)),
                            wide * (1.25 - .75 * Math.abs(t)), 1.45, Math.abs(t) < .3, puff, rgb);
                }
            }
        } else if (mesh == PLATE) {
            double wide = Math.max(.25, sx * .85);
            int n = Math.clamp((int) Math.ceil(sy / (wide * .7)), 1, low ? 2 : 4);
            for (int i = 0; i < n; i++) {
                double t = (i + .5) / n;
                stream(0, t, 0, 0, 1, 0, wide * (1.2 - .5 * t), 1.4, i == 0, puff, rgb);
            }
        } else if (mesh == STAR4 || mesh == STAR6) {
            int points = mesh == STAR4 ? 4 : 6;
            double r = Math.max(sx, sy);
            blob(0, 0, 0, r * .9, true, puff, rgb);
            int n = low ? 1 : 2;
            for (int i = 0; i < points; i++) for (int j = 1; j <= n; j++) {
                double a = i * TAU / points, t = j / (n + .3);
                stream(Math.cos(a) * t, Math.sin(a) * t, 0, Math.cos(a), Math.sin(a), 0, r * (.62 - .3 * t), 1.6, false, puff, rgb);
            }
        } else {
            // Everything long: a tongue of flames from the thick end to the point.
            boolean box = mesh == BOX, fromZero = mesh == BLADE, rod = mesh == ROD;
            double back = box || rod ? -.5 : fromZero ? 0 : mesh == FANG ? -.05 : mesh == QUILL ? -.12 : -.15;
            double front = back + 1, girth = box || rod ? Math.max(sx, sy) * 1.25 : Math.max(sx * .16, .05) * 3.4;
            girth = Math.clamp(girth * (m == Materials.IRON || object ? .55 : solid(m) ? .8 : 1), .14, 1.4);
            int n = Math.clamp((int) Math.ceil(sz / (girth * .75)), 1, low ? 2 : mesh == FANG ? 3 : sz > 2.4 ? 7 : 4);
            for (int i = 0; i < n; i++) {
                double t = n == 1 ? .45 : i / (n - 1.0);
                double g = box || rod ? girth : girth * (1.15 - .8 * t);
                stream(0, 0, back + (front - back) * t * .92, 0, 0, 1, g, box ? 1.15 : 1.55, i == 0, puff, rgb);
            }
        }
    }

    private static final double[] P = new double[3];

    /** One flame at a point of the current pose (in mesh units), streaming along one of its directions. */
    private static void stream(double lx, double ly, double lz, double dx, double dy, double dz, double size,
                               double stretch, boolean billow, String puff, int rgb) {
        at(lx, ly, lz);
        // Flicker: the flames breathe and drift a little, so nothing looks like a fixed model.
        int seed = puffs++;
        double wob = low ? 0 : size * .12;
        double x = P[0] + (hash(seed + (int) age, 91) - .5) * wob, y = P[1] + (hash(seed + (int) age, 92) - .5) * wob,
                z = P[2] + (hash(seed + (int) age, 93) - .5) * wob;
        if (puffs > (low ? MAX_PUFFS / 2 : MAX_PUFFS)) return;
        Step33Shapes.flowPuff(out, puff, rgb, billow, x, y, z, size * (1 + .1 * Math.sin(age * .9 + seed)), stretch,
                POSE.x[0] * dx + POSE.y[0] * dy + POSE.z[0] * dz, POSE.x[1] * dx + POSE.y[1] * dy + POSE.z[1] * dz,
                POSE.x[2] * dx + POSE.y[2] * dy + POSE.z[2] * dz, .96f);
        if (!low && seed % 3 == 0 && size > .3) shine(x, y, z, size * .36);
    }

    private static void blob(double lx, double ly, double lz, double size, boolean billow, String puff, int rgb) {
        at(lx, ly, lz);
        if (puffs++ > (low ? MAX_PUFFS / 2 : MAX_PUFFS)) return;
        Step33Shapes.risingPuff(out, puff, rgb, billow, P[0], P[1], P[2], size, hash(puffs, 95) - .5, .96f);
        if (!low && size > .4) shine(P[0], P[1], P[2], size * .4);
    }

    private static void at(double lx, double ly, double lz) {
        for (int i = 0; i < 3; i++)
            P[i] = (i == 0 ? POSE.ox : i == 1 ? POSE.oy : POSE.oz)
                    + POSE.x[i] * lx * POSE.sx + POSE.y[i] * ly * POSE.sy + POSE.z[i] * lz * POSE.sz;
    }

    /** The Roar's soft glow round a puff, so the spell also lights up at night. */
    private static void shine(double x, double y, double z, double r) {
        GLOW.origin(x, y, z).aim(0, 0, 1).scale(r, r, r);
        MeshFx.glow(ORB, GLOW, Materials.argb(st == GOD_FIRE || st == GOD_WIND || st == GOD_LIGHTNING || st == IRON ? .1f : .18f, st.glow), out.glow());
    }

    private static final FxPose GLOW = new FxPose();
    /** Flames one spell may draw in a frame (a Roar draws 15 bigger ones). */
    private static final int MAX_PUFFS = 90;
    private static int puffs;

    private static void glow(FxMesh mesh, double x, double y, double z, double dx, double dy, double dz, double sx,
                             double sy, double sz, float alpha) {
        if (alpha < .02f || sx < .02) return;
        fr.at(x, y, z, A);
        fr.dir(dx, dy, dz, D);
        POSE.origin(A[0], A[1], A[2]).aim(D[0], D[1], D[2]).scale(sx, sy, sz);
        MeshFx.glow(mesh, POSE, Materials.argb(alpha, st.glow), out.glow());
    }

    /** A straight solid bar between two local points. */
    static void bar(FxMesh mesh, double x0, double y0, double z0, double x1, double y1, double z1, double w,
                            Material m) {
        double dx = x1 - x0, dy = y1 - y0, dz = z1 - z0, l = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (l < .02) return;
        part(mesh, (x0 + x1) / 2, (y0 + y1) / 2, (z0 + z1) / 2, dx, dy, dz, 0, w, w, l, m);
    }

    private static final double[] JAG = new double[16 * 3];

    /** A lightning bolt with a solid body, so it also reads against a bright sky, and a hot core. */
    static void bolt(double x0, double y0, double z0, double x1, double y1, double z1, double w, int seed,
                             Material m) {
        int step = seed * 31 + (int) (age / 2);
        double l = Math.sqrt((x1 - x0) * (x1 - x0) + (y1 - y0) * (y1 - y0) + (z1 - z0) * (z1 - z0));
        boolean arc = feel == Feel.LIGHTNING; // real lightning: thinner, with more and sharper kinks
        int n = Math.clamp((int) (l * (arc ? 1.9 : 1.1)), 3, low ? 5 : arc ? 15 : 9);
        double amp = Math.min(.45, .12 + l * .05);
        if (arc) {
            w *= .6;
            amp *= 1.25;
        }
        for (int i = 0; i <= n; i++) {
            double t = i / (double) n, e = i == 0 || i == n ? 0 : amp;
            JAG[i * 3] = x0 + (x1 - x0) * t + (hash(step + i, 1) - .5) * 2 * e;
            JAG[i * 3 + 1] = y0 + (y1 - y0) * t + (hash(step + i, 2) - .5) * 2 * e;
            JAG[i * 3 + 2] = z0 + (z1 - z0) * t + (hash(step + i, 3) - .5) * e;
        }
        if (!slayer) {
            for (int i = 0; i < n; i++)
                bar(BOX, JAG[i * 3], JAG[i * 3 + 1], JAG[i * 3 + 2], JAG[i * 3 + 3], JAG[i * 3 + 4], JAG[i * 3 + 5], w * (1.15 - .55 * i / n), m);
            return;
        }
        for (int i = 0; i < n; i++) {
            // One long crackling flame a stroke, thick enough to read from across a field.
            double ax = JAG[i * 3], ay = JAG[i * 3 + 1], az = JAG[i * 3 + 2];
            double bx = JAG[i * 3 + 3] - ax, by = JAG[i * 3 + 4] - ay, bz = JAG[i * 3 + 5] - az;
            double seg = Math.sqrt(bx * bx + by * by + bz * bz), wide = Math.max(.3, w * 3.4) * (1.15 - .5 * i / n);
            fr.at(ax + bx / 2, ay + by / 2, az + bz / 2, A);
            fr.dir(bx, by, bz, D);
            POSE.origin(A[0], A[1], A[2]).aim(D[0], D[1], D[2]).scale(1, 1, 1);
            stream(0, 0, 0, 0, 0, 1, wide, Math.clamp(seg * 1.5 / wide, 1.3, 3.2), i % 3 == 0, m == st.accent ? st.puff2 : st.puff, tint);
        }
    }

    /** Speed lines behind something flying along a local direction: what shows its path in schools without particles. */
    private static void streaks(double x, double y, double z, double dx, double dy, double dz, double k) {
        if (loose || k < .05) return;
        double l = Math.max(.01, Math.sqrt(dx * dx + dy * dy + dz * dz));
        for (int i = 0; i < (low ? 2 : 3); i++) {
            double a = i * TAU / 3 + age * .15, b = (.95 + .25 * i) * k;
            part(QUILL, x + Math.cos(a) * .34 * k - dx / l * b, y + Math.sin(a) * .34 * k - dy / l * b, z - dz / l * b,
                    -dx, -dy, -dz, 0, .7 * k, .7 * k, (1.5 - .3 * i) * k, i == 1 ? st.hard : st.accent);
        }
    }

    /** Where the spell lands: solid shards thrown out, flames between them and one quick ring. k runs 0 to 1. */
    private static void hit(double x, double y, double z, double k, double r) {
        if (k <= 0 || k >= 1) return;
        double in = Math.min(1, k * 3), out1 = 1 - k;
        if (slayer) glow(ORB, x, y, z, 0, 0, 1, r * (.2 + .45 * k), r * (.2 + .45 * k), r * .3, (float) (.22 * out1));
        else glow(RING, x, y, z, 0, 0, 1, r * (.3 + .8 * k), r * (.3 + .8 * k), .8, (float) (.75 * out1));
        int n = low ? 4 : 7;
        for (int i = 0; i < n; i++) {
            double a = i * TAU / n + .4, c = Math.cos(a), s = Math.sin(a), d = r * (.15 + .75 * k);
            part(SPIKE, x + c * d, y + s * d, z, c, s, -.25, 0, .55 * r * out1, .55 * r * out1, .6 * r * in * out1,
                    i % 2 == 0 ? st.hard : st.accent);
            puff(x + Math.cos(a + .4) * d * .8, y + Math.sin(a + .4) * d * .8, z + .1, r * .5 * out1 + .12, 0, i);
        }
    }

    /** Flames thrown up in a circle where something heavy lands. */
    private static void splash(double x, double y, double z, double k, double r, int n) {
        if (k <= 0 || k >= 1) return;
        if (low) n = Math.max(4, n / 2);
        for (int i = 0; i < n; i++) {
            double a = i * TAU / n, d = r * (.25 + .75 * k);
            puff(x + Math.cos(a) * d, y + .25 + .5 * Math.sin(Math.PI * k), z + Math.sin(a) * d, r * .42 * (1.15 - k), 0, i);
        }
    }

    private static Material mat(int i) {
        return prism ? PRISM[Math.floorMod(i, PRISM.length)] : i % 2 == 0 ? st.hard : st.accent;
    }

    // ---- Entry points ----

    /**
     * @param len how far the spell reaches along the frame, or the height of an aimed spot's column
     * @param size the area radius for ground motions
     * @param atTarget true when a ground motion belongs on what the spell hit, not round the caster
     */
    public static void draw(FxTarget target, Frame f, Look look, boolean tell, double len, double size, double ticks,
                            double duration, int rgb, boolean lowFx, boolean atTarget) {
        out = target;
        fr = f;
        prism = look.style().equals("prism");
        low = lowFx;
        puffs = 0;
        slayer = look.school().endsWith("_slayer");
        feel = ElementFeel.of(look.school(), look.style());
        // Water things made by the Water school are still water (a comet, a claw); its words and beasts elsewhere are not.
        flows = feel.flows() && (!THINGS.contains(look.kind()) || look.school().equals("arcaneguilds:water"))
                && !look.school().equals("arcaneguilds:animal_soul");
        rope = flows && (look.kind().equals("tail") || look.kind().equals("serpent") || look.kind().equals("coil"));
        lash = look.kind().equals("tail") ? .5 : 1.05; // a whip of fire or water is thin, a serpent is not
        fog = FOG.contains(look.kind()) || look.kind().equals("tornado");
        loose = ElementFeel.trails(feel) || loose(look);
        parts = 0;
        ElementFeel.begin();
        object = look.kind().equals("flask");
        tint = rgb;
        st = style(look.style());
        if (look.school().equals("arcaneguilds:fire_dragon_slayer")) st = st == FIRE ? DRAGON : st == CRIMSON_STYLE ? DRAGON_CRIMSON : st;
        age = ticks;
        DragonBlaze.clock(ticks);
        double u = Math.clamp(ticks / Math.max(1, duration), 0, 1);
        if (tell) {
            windup(look, u);
            return;
        }
        if (GROUND.contains(look.kind())) {
            if (Math.abs(f.f[1]) > .9) {
                // Aimed spots and holds send their axis straight up: stand the motion on the floor there.
                SPOT.set(f.ox, f.oy, f.oz, X, Y, Z);
                fr = SPOT;
                if (atTarget) SPOT.oy -= 1;
            } else if (atTarget) {
                f.at(0, 0, len, A);
                SPOT.set(A[0], A[1] - 1.2, A[2], f.r, Y, f.f);
                fr = SPOT;
            }
            double k = HELD.contains(look.kind())
                    ? Math.min(1, ticks / 4) * Math.min(1, Math.max(0, duration - ticks) / 4 + .05) : 1;
            ground(look, u, atTarget ? 1.5 * look.scale() : Math.max(1.4, size) * look.scale(), k);
        } else forward(look, u, Math.max(1.6, len), look.scale() * grand(look.kind()));
        if (flows && feel == Feel.WATER && look.kind().equals("breath")) gush(Math.max(1.6, len), look.scale(), u);
        if (rope) ElementFeel.rope(out, feel, POSE, tint, age, low);
        if (flows && feel == Feel.FIRE) flames();
        ElementFeel.ambient(out, feel, tint, age, Math.min(1, (1 - u) * 4), low);
    }

    /** Starts a shape that isn't a spell (a movement form) in a school's element, for {@link FormShapes}. */
    static void begin(FxTarget target, Frame f, String school, String style, int rgb, double ticks, boolean lowFx, boolean runs) {
        out = target;
        fr = f;
        low = lowFx;
        prism = slayer = rope = fog = object = false;
        loose = true;
        puffs = parts = 0;
        feel = ElementFeel.of(school, style);
        flows = runs;
        tint = rgb;
        st = style(style);
        age = ticks;
        ElementFeel.begin();
    }

    /** Ends it with the element's loose bits round every part drawn. */
    static void end(double fade) {
        ElementFeel.ambient(out, feel, tint, age, fade, low);
    }

    /** Turns the space the parts are placed in, for something that faces another way. */
    static void frame(Frame f) {
        fr = f;
    }

    /** The two materials of the style being drawn. */
    static Material hard() {
        return st.hard;
    }

    static Material accent() {
        return st.accent;
    }

    private static final double[] X = {1, 0, 0}, Y = {0, 1, 0}, Z = {0, 0, 1};

    /** Magic is big: single hits are drawn larger than the mage, wide motions already fill their area. */
    private static double grand(String kind) {
        return switch (kind) {
            case "fist", "spear", "ball", "comet", "needles", "cloudshot", "flask", "fork", "pulse", "toss", "shot", "dolls" -> 1.5;
            case "cards" -> 1.8;
            case "helix", "jaws", "seal", "serpent", "rake", "cross", "upper", "wheel", "fan", "paw", "horns", "turtle", "flock", "circles", "word" -> 1.3;
            case "drill", "wave", "chain", "sinking", "spikes", "shards", "dive", "slam" -> 1.15;
            default -> 1;
        };
    }

    /** Wind-up: the element gathers where the move starts (fists, jaws, wings, feet) with a small hint of its shape. */
    private static void windup(Look look, double u) {
        double g = .35 + .65 * u;
        switch (look.kind()) {
            case "jaws", "breath", "serpent", "maw", "phoenix" -> {
                for (int s = -1; s <= 1; s += 2)
                    part(FANG, 0, .12 * s + .1 * s * u, .35, 0, -s * .5, 1, 0, .3 * g, .3 * g, .35 * g, st.hard);
                puff(0, 0, .3, .3 * g, 0, 0);
            }
            case "wings", "wingburst", "crown", "halo", "heal", "galaxy" -> {
                for (int s = -1; s <= 1; s += 2)
                    for (int i = 0; i < (low ? 1 : 3); i++)
                        part(QUILL, s * .35, -.1 + i * .16, 0, s * (.8 - .2 * i), .35 + .3 * i, -.2, 0, .7 * g, .25,
                                .55 * g, st.hard);
                puff(0, -.2, .3, .22 * g, 0, 0);
            }
            case "sword", "slam", "flail", "sinking", "drop", "rain", "dive" -> {
                part(QUILL, .35, .2, .1, .1, 1, -.2, 0, .8 * g, .8 * g, .9 * g, st.hard);
                puff(.35, .1, .1, .28 * g, 0, 0);
            }
            case "spikes", "ring", "pillar", "bloom", "cloud", "spokes", "tornado", "nova", "gate" -> {
                for (int i = 0; i < (low ? 2 : 4); i++) {
                    double a = age * .4 + i * TAU / 4;
                    puff(Math.cos(a) * .6 * (1.2 - u), -.9 + .5 * u, Math.sin(a) * .6 * (1.2 - u), .24 * g, 0, i);
                }
            }
            default -> {
                puff(.3, -.15, .25, .3 * g, 0, 0);
                for (int i = 0; i < (low ? 1 : 3); i++) {
                    double a = age * .5 + i * TAU / 3, r = .5 * (1.1 - u);
                    part(GEM, .3 + Math.cos(a) * r, -.15 + Math.sin(a) * r, .25, 0, 0, 1, a, .07, .07, .07, mat(i));
                }
            }
        }
    }

    /** One playing card facing a local direction: cream paper with a panel in the spell's colour on both faces. */
    static void card(double x, double y, double z, double dx, double dy, double dz, double roll, double k, int i) {
        part(BOX, x, y, z, dx, dy, dz, roll, .56 * k, .8 * k, .04 * k, Materials.CARD);
        if (!low) part(GEM, x, y, z, dx, dy, dz, roll, .17 * k, .25 * k, .06 * k, mat(i));
    }

    // A 3 by 5 pixel alphabet, three bits a row from the top, for Solid Script's words and Dark Ecriture's runes.
    private static final int[] FONT = {
            0b010101111101101, 0b110101110101110, 0b011100100100011, 0b110101101101110, 0b111100110100111, 0b111100110100100,
            0b011100101101011, 0b101101111101101, 0b111010010010111, 0b001001001101010, 0b101101110101101, 0b100100100100111,
            0b101111111101101, 0b110101101101101, 0b010101101101010, 0b110101110100100, 0b010101101110011, 0b110101110101101,
            0b011100010001110, 0b111010010010010, 0b101101101101111, 0b101101101101010, 0b101101111111101, 0b101101010101101,
            0b101101010010010, 0b111001010100111};

    /** One solid letter standing at a local point and facing along the spell, built from as few bars as it can be. */
    static void letter(char c, double x, double y, double z, double k, Material m) {
        if (c < 'a' || c > 'z' || k < .03) return;
        int bits = FONT[c - 'a'], done = 0;
        double p = k / 5;
        for (int col = 0; col < 3; col++) // tall strokes first
            for (int row = 0; row < 5; row++) {
                int end = row;
                while (end < 5 && (bits >> (14 - end * 3 - col) & 1) == 1) end++;
                if (end - row < 2) continue;
                for (int q = row; q < end; q++) done |= 1 << (14 - q * 3 - col);
                part(BOX, x + (col - 1) * p, y + (2 - (row + end - 1) / 2.0) * p, z, 0, 0, 1, 0, p, (end - row) * p, 1.3 * p, m);
                row = end;
            }
        for (int row = 0; row < 5; row++)
            for (int col = 0; col < 3; col++) {
                int end = col;
                while (end < 3 && (bits >> (14 - row * 3 - end) & 1) == 1 && (done >> (14 - row * 3 - end) & 1) == 0) end++;
                if (end == col) continue;
                part(BOX, x + ((col + end - 1) / 2.0 - 1) * p, y + (2 - row) * p, z, 0, 0, 1, 0, (end - col) * p, p, 1.25 * p, m);
                col = end;
            }
    }

    /** The word a Solid Script spell is named after: the last part of its id. */
    private static String word(Look look) {
        return look.id().substring(look.id().lastIndexOf('_') + 1);
    }

    /** A little wooden totem doll: a square face with two glowing eyes under a pointed cap. */
    static void doll(double x, double y, double z, double dx, double dz, double k, int i) {
        double l = Math.max(.01, Math.sqrt(dx * dx + dz * dz)), fx = dx / l, fz = dz / l;
        part(BOX, x, y, z, fx, 0, fz, 0, .46 * k, .56 * k, .4 * k, mat(i));
        part(FANG, x, y + .28 * k, z, 0, 1, 0, 0, 1.3 * k, 1.3 * k, .45 * k, st.accent);
        for (int e = -1; e <= 1; e += 2)
            part(GEM, x + fx * .21 * k + e * fz * .12 * k, y + .06 * k, z + fz * .21 * k - e * fx * .12 * k, fx, 0, fz, 0, .07 * k, .1 * k, .05 * k, HOLY);
    }

    // ---- Forward motions ----

    private static void forward(Look look, double u, double len, double s) {
        int n = look.count(), v = look.variant();
        double tilt = Math.toRadians(look.angle());
        double go = Math.min(1, u * 1.7);           // flight, done by about 60%
        double left = slayer ? 1 : Math.min(1, (1 - u) * 4); // everything shrinks away at the end; a Slayer's burns out (Swell)
        double land = (u - .55) / .45;               // the landing, 0 to 1
        switch (look.kind()) {
            case "fist" -> {
                for (int i = 0; i < n; i++) {
                    double w = n == 1 ? go : Math.clamp((u * 1.35 - i * .7 / n) * 2.2, 0, 1);
                    if (w <= 0) continue;
                    double side = n == 1 ? 0 : (hash(i, 5) - .5) * 1.5, rise = n == 1 ? -.1 : (hash(i, 6) - .5) * 1.1 - .1;
                    double z = .5 + (len - .5) * w, x = side + Math.sin(tilt) * 1.8 * (1 - w);
                    double keep = n == 1 ? left : Math.clamp((1.25 - (u * 1.35 - i * .7 / n) * 1.1) * 1.4, 0, 1);
                    if (v == 3) beastFist(x, rise, z, s * keep, i);
                    else knuckles(x, rise, z, s * keep, tilt * (1 - w), i);
                    streaks(x, rise, z, 0, 0, 1, (n == 1 ? 1 : .6) * s * keep);
                    int trail = low ? 2 : n == 1 ? 6 : 2;
                    for (int j = 1; j <= trail; j++)
                        puff(x + Math.sin(age * .6 + j) * .12, rise, z - .3 * s - j * .34 * s, s * (.72 - .08 * j) * keep, Math.PI / 2, i + j);
                    if (v == 2 && !low) bolt(x + .4, rise + .4, .4, x, rise, z, .06, i, st.accent);
                }
                hit(0, -.1, len, land, 1.5 * s);
            }
            case "rake" -> {
                double z = 1 + (len - 1.2) * go;
                for (int i = 0; i < n; i++) {
                    double off = (i - (n - 1) / 2.0) * .42 * s, lag = Math.abs(i - (n - 1) / 2.0) * .18;
                    double x = -Math.sin(tilt) * off, y = Math.cos(tilt) * off;
                    part(CRES, x, y, z - lag, 0, 0, 1, tilt, 1.15 * s * left, .9 * s * left, 1.0 * s * left, st.hard);
                    for (int e = -1; e <= 1; e += low ? 2 : 1)
                        puff(x + Math.cos(tilt) * e * .75 * s, y + Math.sin(tilt) * e * .75 * s,
                                z - lag - .25 - .4 * Math.abs(e), .38 * s * left, tilt, i + e + 1);
                }
                hit(0, 0, len, land, 1.1 * s);
            }
            case "cross" -> {
                double z = 1 + (len - 1.3) * go;
                for (int i = -1; i <= 1; i += 2) {
                    double w = Math.clamp(u * 5 - (i > 0 ? 1 : 0), 0, 1);
                    part(CRES, 0, 0, z, 0, 0, 1, i * tilt, 1.5 * s * w * left, 1.1 * s * left, 1.2 * s * w * left,
                            v == 1 && i > 0 ? st.accent : st.hard);
                    for (int e = -2; e <= 2; e += low ? 4 : 1)
                        puff(Math.cos(i * tilt) * e * .5 * s * w, Math.sin(i * tilt) * e * .5 * s * w, z - .3 - .15 * Math.abs(e),
                                .42 * s * left, i * tilt, e + 2 + (i > 0 ? 1 : 0));
                }
                hit(0, 0, len, land, 1.4 * s);
            }
            case "jaws" -> {
                // Two rows of fangs come in open and snap shut on what the spell reaches.
                double shut = Math.clamp((u - .2) * 3.2, 0, 1), z = Math.max(1.2, len * (.55 + .45 * go));
                double h = s * (1.05 - .82 * shut);
                for (int side = -1; side <= 1; side += 2) {
                    int m = low ? Math.min(3, n) : n;
                    for (int i = 0; i < m; i++) {
                        double t = m == 1 ? 0 : (i / (double) (m - 1) - .5) * 2, x = t * .85 * s, zz = z - t * t * .55 * s;
                        double big = (m == 1 ? 1.5 : Math.abs(t) > .4 && Math.abs(t) < .8 ? 1.15 : .85) * s * left;
                        part(FANG, x, side * (h + .35 * s), zz, 0, -side, .15, 0, 1.0 * big, 1.0 * big, .8 * big, FANG_BONE);
                        if (v != 2 || side > 0)
                            part(GEM, x, side * (h + .45 * s), zz - .1, 0, 0, 1, 0, .24 * s * left, .18 * s * left, .3 * s * left, st.hard);
                        if (!low || i % 2 == 0) puff(x * 1.05, side * (h + .55 * s), zz - .35, .48 * s * left, 0, i);
                    }
                    if (v == 1) for (int e = -1; e <= 1; e += 2) { // eyes and brow of a whole dragon head
                        part(QUILL, e * .55 * s, side * (h + .7 * s), z - .9 * s, e * .35, side * .5, -1, 0, 1.1 * s * left, .8 * s * left, 1.0 * s * left, st.accent);
                    }
                }
                if (v == 2 && u > .4) for (int i = 0; i < (low ? 2 : 5); i++) // venom dripping off the lower jaw
                    part(GEM, (i - 2) * .3 * s, -.3 - (u - .4) * 2.2 - .2 * (i % 2), z, 0, 1, 0, 0, .1, .1, .2, st.accent);
                hit(0, 0, z, (u - .5) / .5, 1.0 * s);
            }
            case "spear" -> {
                for (int i = 0; i < n; i++) {
                    double t = n == 1 ? 0 : i - (n - 1) / 2.0, yaw = t * tilt, z = .4 + (len - .4) * go - Math.abs(t) * .3;
                    double x = Math.sin(yaw) * z + t * .25, big = 2.0 * s * left;
                    part(v == 1 ? BLADE : SPIKE, x, -.05, z - 1.3 * s, Math.sin(yaw), 0, Math.cos(yaw), age * .35, big * (v == 1 ? 1.6 : 1), big, big, st.hard);
                    if (v == 0 || v == 2) for (int w = 0; w < (low ? 1 : v == 2 ? 3 : 2); w++) { // collars down the shaft
                        double back = z - (.7 + w * .5) * s;
                        part(STAR4, x, -.05, back, Math.sin(yaw), 0, Math.cos(yaw), age * .5 + w, .42 * s * left, .42 * s * left, .1, st.accent);
                    }
                    if (v == 3) for (int e = 0; e < 3; e++) { // fletching: a feathered arrow or a winged lance
                        double a = e * TAU / 3 + .5;
                        part(QUILL, x + Math.cos(a) * .12, Math.sin(a) * .12 - .05, z - 1.2 * s, Math.cos(a) * .9, Math.sin(a) * .9, -1, 0, .9 * s * left, .3, 1.0 * s * left, st.accent);
                    }
                    if (v == 1 && !low) part(HOOK, x, .1, z - 1.2 * s, 0, 1, .3, 0, .3 * s * left, .3 * s, .3 * s * left, st.accent);
                    for (int j = 1; j <= (low ? 2 : n == 1 ? 6 : 3); j++)
                        puff(x - Math.sin(yaw) * j * .4 + Math.sin(age + j) * .1, -.05 + Math.cos(age + j) * .1, z - 1.0 * s - j * .4, s * (.6 - .06 * j) * left, Math.PI / 2, j);
                }
                if (st == LIGHTNING || st == GOD_LIGHTNING) bolt(0, 0, .4, 0, 0, .4 + (len - .4) * go, .07 * left, 3, st.accent);
                hit(0, 0, len, land, 1.2 * s);
            }
            case "drill" -> {
                double z = .4 + (len - .4) * go, turn = age * 1.1;
                part(SPIKE, 0, 0, z - 1.5 * s, 0, 0, 1, turn, 3.0 * s * left, 3.0 * s * left, 1.9 * s * left, st.hard);
                int m = low ? 5 : 11;
                for (int strand = 0; strand < (low ? 1 : Math.min(n, 3)); strand++)
                    for (int i = 0; i < m; i++) { // a thread winding back from the tip and out
                        double t = i / (double) (m - 1), a = turn + strand * TAU / Math.min(n, 3) + t * 5.5, r = s * (.14 + .75 * t) * left;
                        double zz = z - t * 2.2 * s;
                        if (zz < .3) continue;
                        if (i % 2 == 0) part(v == 1 ? FANG : QUILL, Math.cos(a) * r, Math.sin(a) * r, zz, -Math.sin(a), Math.cos(a), .4, 0,
                                .9 * s * left, .5 * s, .55 * s * (.5 + t) * left, st.accent);
                        else puff(Math.cos(a) * r, Math.sin(a) * r, zz, (.24 + .34 * t) * s * left, a, i);
                    }
                if (v == 2) for (int i = 0; i < 3; i++) // the air it bores through
                    part(THIN_CRES, 0, 0, z - (1 + i * .7) * s, 0, 0, 1, turn * .8 + i * 2, (.7 + .3 * i) * s * left, .6 * s, (.6 + .25 * i) * s * left, st.hard);
                hit(0, 0, len, land, 1.4 * s);
            }
            case "helix" -> {
                double z = .5 + (len - .5) * go;
                int m = low ? 6 : 13;
                for (int k = 0; k < n; k++)
                    for (int i = 0; i < m; i++) {
                        double t = i / (double) (m - 1), zz = z * t + .3, a = zz * 1.5 - age * .7 + k * TAU / n, r = s * (.25 + .5 * t) * left;
                        if (i == m - 1) part(v == 1 ? STAR4 : GEM, Math.cos(a) * r, Math.sin(a) * r, zz, 0, 0, 1, age, .3 * s * left, .3 * s * left, .3 * s * left, mat(k));
                        else if (i % 3 == 1) part(QUILL, Math.cos(a) * r, Math.sin(a) * r, zz, -Math.sin(a), Math.cos(a), .8, 0, .8 * s * left, .35 * s, .7 * s * left, mat(k));
                        else puff(Math.cos(a) * r, Math.sin(a) * r, zz, (.26 + .3 * t) * s * left, a, i + k);
                    }
                if (v == 1 && !low) bolt(0, 0, .4, 0, 0, z, .08 * left, 2, st.accent);
                hit(0, 0, len, land, 1.3 * s);
            }
            case "sword" -> {
                // One or two long blade swings: across the front, or straight down (v 1).
                for (int i = 0; i < n; i++) {
                    double w = Math.clamp((u - i * .28) * (n == 1 ? 2.2 : 3), 0, 1);
                    if (w <= 0) continue;
                    double dir = i % 2 == 0 ? 1 : -1, a = dir * tilt * (1 - 2 * w), l = Math.min(len, 5.5) * .95, k = s * left;
                    boolean down = v == 1 || v == 3;
                    double dx = down ? 0 : Math.sin(a), dy = down ? Math.sin(tilt * (1 - 1.35 * w)) : .25 * dir * (1 - 2 * w), dz = down ? Math.cos(tilt * (1 - 1.35 * w)) : Math.cos(a);
                    if (v == 3) { // an axe: a long haft with a broad head at the end
                        double hx = dx * l * .8, hy = dy * l * .8, hz = dz * l * .8, side = -Math.cos(tilt * (1 - 1.35 * w)), fall = Math.sin(tilt * (1 - 1.35 * w));
                        bar(ROD, dx * .5, dy * .5 - .1, dz * .5, dx * l * .92, dy * l * .92, dz * l * .92, .16 * k, st.accent);
                        for (int j = 0; j < 5; j++) // the head fans out toward its edge
                            part(BLADE, hx, hy, hz, dx * (j - 2) * .28, side + dy * (j - 2) * .28, fall + dz * (j - 2) * .28, 0, 2.2 * k, 1.6 * k, 1.35 * k, j % 2 == 0 ? st.hard : st.accent);
                        part(FANG, hx, hy, hz, 0, -side, -fall, 0, 1.4 * k, 1.4 * k, .8 * k, st.hard);
                        for (int j = 1; j < (low ? 2 : 5); j++)
                            puff(hx, Math.sin(tilt * (1 - 1.35 * w) + j * .16) * l * .85, Math.cos(tilt * (1 - 1.35 * w) + j * .16) * l * .85, .6 * k, 0, j);
                        continue;
                    }
                    part(BLADE, dx * .7, dy * .7 - .1, dz * .7, dx, dy, dz, v == 1 ? Math.PI / 2 : 0, 3.0 * k, 3.0 * k, l * left, st.hard);
                    part(BOX, dx * .7, dy * .7 - .1, dz * .7, dx, dy, dz, v == 1 ? Math.PI / 2 : 0, .75 * k, .16 * k, .14 * k, st.accent);
                    for (int j = 0; j < (low ? 3 : 7); j++) { // the arc it leaves behind
                        double aa = a + dir * j * .16, r = l * (.95 - .03 * j);
                        if (Math.abs(aa) > tilt + .2) break;
                        if (v == 1) puff(0, Math.sin(tilt * (1 - 1.35 * w) + j * .16) * r, Math.cos(tilt * (1 - 1.35 * w) + j * .16) * r, (.75 - .07 * j) * k, 0, j);
                        else puff(Math.sin(aa) * r, dy * r, Math.cos(aa) * r, (.7 - .07 * j) * k, dir, j);
                    }
                }
                if (v == 1) hit(0, -.6, Math.min(len, 5), land, 1.8 * s);
            }
            case "wave" -> {
                for (int i = 0; i < n; i++) {
                    double w = Math.clamp(u * 1.9 - i * .3, 0, 1);
                    if (w <= 0) continue;
                    double z = .8 + (len - .8) * w, roll = tilt * (i % 2 == 0 ? 1 : -1) + (v == 1 ? i * .5 : 0), k = s * (.75 + .5 * w) * Math.min(1, (1.9 - (u * 1.9 - i * .3)) * 2);
                    k = Math.min(k, s * 1.3) * left;
                    part(CRES, 0, 0, z, 0, 0, 1, roll, 1.3 * k, 1.0 * k, 1.2 * k, i % 2 == 0 ? st.hard : st.accent);
                    if (!low) part(THIN_CRES, 0, 0, z - .45, 0, 0, 1, roll, 1.15 * k, 1.0 * k, 1.1 * k, st.accent);
                    for (int e = -2; e <= 2; e += low ? 2 : 1)
                        puff(Math.cos(roll) * e * .5 * k, Math.sin(roll) * e * .5 * k, z - .5 - .15 * e * e, .4 * k, roll, e + 2);
                }
                hit(0, 0, len, land, 1.1 * s);
            }
            case "upper" -> {
                // A kick or claw tearing upward, foot or talons leading.
                for (int i = 0; i < n; i++) {
                    double w = Math.clamp((u - i * .16) * 2.2, 0, 1);
                    if (w <= 0) continue;
                    double x = n == 1 ? 0 : (i - .5) * .8, r = Math.min(2.4, len * .6) * s, cz = Math.max(.6, len - r * .8);
                    double a = -1.3 + 2.5 * w, y = Math.sin(a) * r, z = cz + Math.cos(a) * r * .7;
                    if (v == 1) { // boot sole and heel
                        part(BOX, x, y, z, 0, Math.cos(a), -Math.sin(a) * .7, 0, .36 * s * left, .3 * s * left, .85 * s * left, st.accent);
                        part(BOX, x, y - .1 * s, z, 0, -Math.sin(a), Math.cos(a), 0, .4 * s * left, .3 * s * left, .3 * s * left, st.hard);
                    } else if (v == 2) part(BLADE, x, y - .3 * s, z, 0, Math.cos(a) + .3, .5, Math.PI / 2, 2.6 * s * left, 2.4 * s * left, 2.0 * s * left, st.hard);
                    else for (int c = -1; c <= 1; c++)
                        part(FANG, x + c * .22 * s, y, z, 0, Math.cos(a) + .2, -Math.sin(a) * .5 + .3, 0, .8 * s * left, .8 * s * left, .9 * s * left, st.hard);
                    streaks(x, y, z, 0, Math.cos(a), -Math.sin(a) * .7, .9 * s * left);
                    for (int j = 1; j <= (low ? 3 : 8); j++) {
                        double aa = a - j * .24;
                        if (aa < -1.6) break;
                        puff(x + (j % 2 - .5) * .15, Math.sin(aa) * r, cz + Math.cos(aa) * r * .7, (.72 - .06 * j) * s * left, 0, j);
                    }
                }
                hit(0, .4, len, (u - .6) / .4, 1.0 * s);
            }
            case "slam" -> {
                // Something heavy brought straight down: a heel, a hammer, a tolling bell or a spiked club.
                double w = Math.min(1, u * 2.4), a = 1.7 - 2.2 * w * w, r = Math.min(3.0, len * .75), cz = Math.max(.4, len - r);
                double y = Math.sin(a) * r - .2, z = cz + Math.cos(a) * r, k = s * left;
                if (v == 0) {
                    part(BOX, 0, y, z, 0, Math.sin(a), Math.cos(a), 0, .5 * k, .5 * k, 1.3 * k, st.accent);
                    part(BOX, 0, y + Math.cos(a) * .2, z, 0, -Math.cos(a), Math.sin(a), 0, .6 * k, .45 * k, .7 * k, st.hard);
                } else {
                    bar(ROD, 0, -.2, cz, 0, y, z, .22 * k, st.accent);
                    if (v == 2) { // bell
                        part(SPIKE, 0, y - .5 * k, z, 0, 1, 0, 0, 4.2 * k, 4.2 * k, 1.3 * k, st.hard);
                        part(RING, 0, y - .5 * k, z, 0, 1, 0, 0, .72 * k, .72 * k, 1.4 * k, st.accent);
                    } else {
                        part(BOX, 0, y, z, 1, 0, 0, a, .85 * k, .85 * k, 1.5 * k, st.hard);
                        if (v == 3) for (int i = 0; i < (low ? 4 : 8); i++) {
                            double q = i * TAU / 4 + a;
                            part(FANG, (i < 4 ? -.4 : .4) * k, y + Math.sin(q) * .4 * k, z + Math.cos(q) * .4 * k, 0, Math.sin(q), Math.cos(q), 0, .8 * k, .8 * k, .5 * k, st.accent);
                        }
                    }
                }
                for (int j = 1; j <= (low ? 2 : 6); j++) {
                    double aa = a + j * .2;
                    if (aa > 1.8) break;
                    puff(0, Math.sin(aa) * r - .2, cz + Math.cos(aa) * r, (.85 - .08 * j) * k, 0, j);
                }
                double g = (u - .42) / .58;
                splash(0, -1.3, cz + r * .9, g, 2.0 * s, 10);
                if (v == 2 && g > 0) for (int i = 0; i < 3; i++) glow(RING, 0, 0, cz + r * .9, 0, 1, 0, (.6 + g * 1.6 + i * .5) * s, (.6 + g * 1.6 + i * .5) * s, .8, (float) (.6 * (1 - g)));
                hit(0, -.6, cz + r * .9, g, 1.3 * s);
            }
            case "tail", "flail" -> {
                // A long jointed body swung across the front: a dragon's tail, a chained censer, a whip.
                double w = Math.min(1, u * 1.4), swing = tilt * (1 - 2 * w), l = Math.min(len, 9);
                double wrap = look.kind().equals("tail") ? .9 : .5;
                int m = low ? Math.max(4, n / 2) : n;
                double px = .2, py = -.4, pz = .3;
                for (int i = 1; i <= m; i++) {
                    double t = i / (double) m, a = v == 3 ? Math.sin(t * 5 + age * .7) * .22 * (1 - t) : swing * (1.0 + wrap * (t - 1)) - Math.sin(Math.PI * t) * .35 * Math.signum(tilt) * (1 - w);
                    double reach = l * t * (v == 3 ? Math.min(1, u * 2.4) : Math.min(1, .4 + u * 2.5));
                    double x = Math.sin(a) * reach, y = -.4 + .5 * Math.sin(Math.PI * t) - .1, z = Math.max(.35, Math.cos(a) * reach);
                    double fat = (look.kind().equals("tail") ? .62 * (1 - .65 * t) : .16) * s * left;
                    if (look.kind().equals("tail")) {
                        part(ORB, x, y, z, x - px, y - py, z - pz, 0, fat, fat, fat * 1.45, i % 2 == 0 ? st.hard : st.accent);
                        if (!low) part(FANG, x, y + fat * .6, z, px - x, .9, pz - z, 0, .8 * fat, .8 * fat, 1.1 * fat, st.accent);
                    } else part(LINK, x, y, z, i % 2, 1 - i % 2, .2, 0, .17 * s * left, .17 * s * left, .5 * s * left, st.hard);
                    if (i % 2 == 0) puff(x, y + .1, z - .1, (.35 + .35 * t) * s * left, swing, i);
                    if (i == m) {
                        double ex = x - px, ey = y - py, ez = z - pz;
                        if (look.kind().equals("flail") && v == 0) {
                            part(GEM, x, y - .1, z, 0, 1, 0, age * .3, .5 * s * left, .5 * s * left, .6 * s * left, st.accent);
                            part(RING, x, y - .1, z, 0, 1, 0, 0, .52 * s * left, .52 * s * left, 1.6 * s * left, st.hard);
                        } else if (v == 2) {
                            part(BOX, x, y, z, ex, ey, ez, age * .2, .9 * s * left, .9 * s * left, 1.2 * s * left, st.hard);
                        } else part(SPIKE, x, y, z, ex, ey, ez, 0, 2.2 * s * left, 1.3 * s * left, 1.3 * s * left, v == 1 ? st.hard : st.accent);
                    }
                    px = x; py = y; pz = z;
                }
                hit(0, -.1, Math.min(len, l), land, 1.0 * s);
            }
            case "wings" -> {
                // Real wings: rows of long feathers beating forward from both shoulders (v 1: one wing only).
                double beat = Math.min(1, u * 1.9), open = tilt * (1.15 - .75 * beat);
                for (int side = v == 1 ? 1 : -1; side <= 1; side += 2) {
                    int m = low ? Math.max(3, n / 2) : n;
                    for (int i = 0; i < m; i++) {
                        double t = i / (double) (m - 1), a = side * (open * (1 - .55 * t)), l = Math.min(3.8, len * .75) * s * (1 - .35 * t) * Math.min(1, u * 5) * left;
                        double y = .55 - t * 1.1, x0 = side * .3, z0 = .4 + go * (len * .35);
                        part(QUILL, x0, y, z0, Math.sin(a), .28 - .5 * t, Math.cos(a), 0, 1.9 * s * left, .8 * s, l, i % 2 == 0 ? st.hard : st.accent);
                        if (!low || i % 2 == 0) puff(x0 + Math.sin(a) * l * .8, y + (.28 - .5 * t) * l * .8, z0 + Math.cos(a) * l * .8, .55 * s * left, side, i);
                    }
                }
                hit(0, 0, len, land, 1.3 * s);
            }
            case "phoenix" -> {
                double z = .6 + (len - .6) * go, flap = Math.sin(age * .8) * .35, k = s * left;
                part(ORB, 0, 0, z - .5 * k, 0, 0, 1, 0, .32 * k, .32 * k, .8 * k, st.hard);
                part(FANG, 0, .22 * k, z + .1 * k, 0, -.15, 1, 0, 1.0 * k, 1.0 * k, .6 * k, FLAME);
                for (int side = -1; side <= 1; side += 2)
                    for (int i = 0; i < (low ? 3 : n); i++) {
                        double t = i / (double) n, l = (1.7 - t * .9) * k;
                        part(QUILL, side * .2 * k, .1, z - .3 * k - t * .5 * k, side, .55 + flap - t * .7, -.25 - t * .9, 0, 1.6 * k, .7 * k, l, i % 2 == 0 ? st.hard : FLAME);
                        if (i % 2 == 0) puff(side * l * .8, (.5 + flap - t * .6) * l * .8, z - .6 * k - t * k, .55 * k, side, i);
                    }
                for (int i = 0; i < (low ? 3 : 7); i++)
                    puff(Math.sin(age * .5 + i) * .15 * i * .5, .05 * i, z - 1.0 * k - i * .35 * k, (.6 - .05 * i) * k, Math.PI / 2, i);
                hit(0, 0, len, land, 2.0 * s);
            }
            case "ball" -> {
                double z = .5 + (len - .5) * Math.min(1, u * 1.25), k = s * Math.min(1, .4 + u * 4) * Math.min(1, (1 - u) * 6), r = .5 * k;
                if (v == 1) {
                    part(GEM, 0, 0, z, 0, 0, 1, age * .4, r, r, r, st.hard);
                    part(RING, 0, 0, z, Math.sin(age * .3), 1, Math.cos(age * .3), 0, r * 1.7, r * 1.7, r * 1.4, st.accent);
                } else part(ORB, 0, 0, z, 0, 0, 1, age * .3, r * .8, r * .8, r * .8, v == 2 ? st.accent : st.hard);
                for (int i = 0; i < (low ? 3 : n); i++) {
                    double a = age * .55 + i * TAU / n, e = v == 2 ? .5 * Math.sin(age * .4 + i) : .2;
                    double x = Math.cos(a) * r * 1.05, y = Math.sin(a) * r * 1.05;
                    if (v == 2 && i % 2 == 0) part(FANG, x, y, z, Math.cos(a), Math.sin(a), e, 0, 1.0 * r, 1.0 * r, 1.4 * r, st.hard);
                    else if (loose) puff(x, y, z + e * r, r * 1.35, a, i);
                    else part(GEM, x * 1.35, y * 1.35, z, 0, 0, 1, a, .3 * r, .3 * r, .3 * r, st.accent); // moons round it
                }
                if (!loose && v == 0) part(RING, 0, 0, z, Math.sin(age * .2) * .5, 1, .4, 0, r * 1.35, r * 1.35, r * 1.2, st.accent);
                streaks(0, 0, z, 0, 0, 1, 1.4 * r);
                for (int j = 1; j <= (low ? 2 : 5); j++) puff(Math.sin(age * .7 + j) * .15, Math.cos(age * .7 + j) * .15, z - r - j * .38 * k, (.62 - .08 * j) * k, Math.PI / 2, j);
                hit(0, 0, len, (u - .78) / .22, (v == 2 ? 2.2 : 1.4) * s);
            }
            case "cloudshot" -> {
                double z = .5 + (len - .5) * Math.min(1, u * 1.25), k = s * Math.min(1, (1 - u) * 6);
                for (int i = 0; i < (low ? 4 : 9); i++)
                    puff((hash(i, 1) - .5) * 1.5 * k, .35 + (hash(i, 2) - .5) * .5 * k, z + (hash(i, 3) - .5) * 1.1 * k, (.75 + .3 * hash(i, 4)) * k, 0, 0);
                for (int i = 0; i < (low ? 1 : 3); i++) bolt((i - 1) * .4, .2, z, (i - 1) * .5 + (hash(i + (int) age, 7) - .5), -1.4, z + (hash(i, 8) - .5), .09, i, st.accent);
                hit(0, 0, len, (u - .78) / .22, 1.6 * s);
            }
            case "flask" -> {
                double w = Math.min(1, u * 1.5), z = .5 + (len - .5) * w, y = Math.sin(Math.PI * w) * 1.1;
                if (w < 1) {
                    part(ORB, 0, y, z, 0, 1, .4, age * .6, .32 * s, .32 * s, .32 * s, st.accent);
                    part(ROD, 0, y + .35 * s, z + .1, 0, 1, .4, 0, .13 * s, .13 * s, .35 * s, FANG_BONE);
                    for (int j = 1; j <= (low ? 1 : 4); j++) part(GEM, Math.sin(j * 2.1) * .12, y - .1 * j, z - .3 * j, 0, 0, 1, 0, .1, .1, .1, st.hard);
                }
                double g = (u - .66) / .34;
                splash(0, -.5, len, g, 1.8 * s, 9);
                if (g > 0) for (int i = 0; i < n; i++) {
                    double a = i * TAU / n, d = g * 1.4 * s;
                    part(GEM, Math.cos(a) * d, -.2 + .9 * Math.sin(Math.PI * g), len + Math.sin(a) * d, 0, 1, 0, 0, .16 * (1 - g), .16 * (1 - g), .24 * (1 - g), mat(i));
                }
            }
            case "needles" -> {
                for (int i = 0; i < (low ? Math.max(3, n / 2) : n); i++) {
                    double w = Math.clamp(u * 1.8 - .5 * i / n, 0, 1);
                    if (w <= 0 || w >= 1 && u > .9) continue;
                    double z = .5 + (len - .5) * w, x = (hash(i, 11) - .5) * 2 * Math.tan(tilt) * z * .7 + (hash(i, 13) - .5) * .5;
                    double y = (hash(i, 12) - .5) * 1.4 * Math.tan(tilt) * z * .7 + (hash(i, 14) - .5) * .4, k = s * left;
                    double dx = x / z, dy = y / z;
                    if (v == 1) part(SPIKE, x, y, z - .6 * k, dx, dy, 1, age * .2, 1.5 * k, 1.5 * k, 1.2 * k, mat(i));
                    else if (v == 2) part(QUILL, x, y, z - .5 * k, dx, dy, 1, age * .5 + i, 1.4 * k, .4 * k, .9 * k, mat(i));
                    else if (v == 3) { // a thrown dagger, point first: blade, guard and grip
                        part(BLADE, 0, 0, z - .9 * k, 0, 0, 1, age * .6, 2.0 * k, 2.0 * k, 1.3 * k, st.hard);
                        part(BOX, 0, 0, z - .9 * k, 0, 0, 1, age * .6, .62 * k, .16 * k, .14 * k, GOLD);
                        part(ROD, 0, 0, z - 1.2 * k, 0, 0, 1, age * .6, .13 * k, .13 * k, .55 * k, GRIP);
                    }
                    else part(SPIKE, x, y, z - .4 * k, dx, dy, 1, 0, .8 * k, .8 * k, .95 * k, mat(i));
                    puff(x - dx * .5, y - dy * .5, z - .8 * k, .34 * k, Math.PI / 2, i);
                    if (!low) puff(x - dx * .9, y - dy * .9, z - 1.2 * k, .24 * k, Math.PI / 2, i + 1);
                }
                hit(0, 0, len, land, 1.0 * s);
            }
            case "fork" -> {
                // A trident or a forked horn: three prongs on one stem.
                double z = .5 + (len - .5) * go, k = s * left;
                bar(ROD, 0, 0, Math.max(.2, z - 2.6 * k), 0, 0, z - .9 * k, .2 * k, st.accent);
                bar(ROD, -.45 * k, 0, z - .9 * k, .45 * k, 0, z - .9 * k, .2 * k, st.accent);
                for (int i = -1; i <= 1; i++) part(SPIKE, i * .45 * k, 0, z - .8 * k, i * .1, 0, 1, 0, 1.2 * k, 1.2 * k, (i == 0 ? 1.4 : 1.05) * k, st.hard);
                if (!low) for (int i = -1; i <= 1; i += 2) bolt(i * .45 * k, 0, z - .1, 0, 0, z + .45 * k, .05, i + 2, st.accent);
                for (int j = 0; j < (low ? 2 : 6); j++) puff((j % 3 - 1) * .4 * k, 0, z - 1.1 * k - j * .25, (.55 - .05 * j) * k, Math.PI / 2, j);
                hit(0, 0, len, land, 1.3 * s);
            }
            case "cannon" -> {
                double z = .8 + (len - .8) * Math.min(1, u * 3), k = s * Math.min(1, u * 8) * Math.min(1, (1 - u) * 3), hum = 1 + .08 * Math.sin(age * 2.2);
                if (!slayer) {
                    part(ROD, 0, 0, (z + .8) / 2, 0, 0, 1, age * .3, .75 * k * hum, .75 * k * hum, z - .8, st.hard);
                    glow(ROD, 0, 0, (z + .8) / 2, 0, 0, 1, 1.15 * k, 1.15 * k, z - .8, .35f);
                }
                // A Slayer's beam: big overlapping flames rushing down the lane, like a Roar that never widens.
                int beam = Math.clamp((int) ((z - .8) / .55), 3, low ? 7 : 14);
                for (int i = 0; slayer && i < beam; i++) {
                    double t = (i + (age * .55) % 1) / beam;
                    fr.at(0, 0, .8 + (z - .8) * t, A);
                    POSE.origin(A[0], A[1], A[2]).axes(fr.r, fr.u, fr.f).scale(1, 1, 1);
                    stream(0, 0, 0, 0, 0, 1, (1.15 + .35 * t) * k * hum, 1.4, i % 3 == 0, i % 3 == 1 ? st.puff2 : st.puff, tint);
                }
                for (int i = 0; i < n; i++) { // rings along the barrel of light
                    double zz = 1 + (i + (age * .12) % 1) * (z - 1) / n;
                    if (v == 2) part(CRES, 0, 0, zz, 0, 0, 1, age * .5 + i * 1.3, .85 * k, .8 * k, .7 * k, mat(i));
                    else part(RING, 0, 0, zz, 0, 0, 1, 0, (.72 + .1 * i) * k, (.72 + .1 * i) * k, 1.6 * k, st.accent);
                }
                for (int i = 0; i < (low ? 3 : 7); i++) {
                    double a = age * .7 + i * 2.4, zz = .8 + (z - .8) * ((i * .17 + age * .06) % 1);
                    puff(Math.cos(a) * .5 * k, Math.sin(a) * .5 * k, zz, .55 * k, Math.PI / 2, i);
                }
                if (v == 1 && !low) for (int i = 0; i < 2; i++) bolt(Math.cos(i * 3 + age) * .7 * k, Math.sin(i * 3 + age) * .7 * k, 1, Math.cos(i * 3 + 1) * .7 * k, Math.sin(i * 3 + 1) * .7 * k, z, .08 * k, i, st.accent);
                hit(0, 0, z, (u - .3) / .7, 1.7 * s);
            }
            case "breath" -> {
                // A Roar with its own twist: jaws of flame that spiral, carry shards, or roll out in rings.
                int m = low ? n / 2 : n;
                double half = Math.tan(tilt);
                for (int i = 0; i < m; i++) {
                    double t = (i / (double) m + u * 1.6) % 1;
                    if (t > u * 2.4 || (u > .75 && t < (u - .75) * 4)) continue;
                    double z = .5 + (len - .5) * t, r = half * z * (v == 2 ? .8 : .55), a = v == 0 ? z * 1.1 - age * .5 + i : i * 2.4;
                    puff(Math.cos(a) * r, Math.sin(a) * r * .8, z, (.65 + 2.1 * t * Math.max(.5, half / .45)) * s, a * .1, i);
                    if (v == 0 && i % 3 == 0) part(QUILL, Math.cos(a) * r * .8, Math.sin(a) * r * .7, z - .4, Math.cos(a) * half, Math.sin(a) * half, 1, a, 2.2 * s * (.4 + t), 1.2 * s * (.4 + t), 1.3 * s * (.5 + t), mat(i / 3));
                    if (v == 1 && i % 2 == 0) part(SPIKE, Math.cos(a + 1) * r, Math.sin(a + 1) * r * .8, z, Math.cos(a + 1) * half, Math.sin(a + 1) * half, 1, 0, 1.1 * s, 1.1 * s, .9 * s, mat(i / 2));
                    if (v == 4 && i % 2 == 0) part(GEM, Math.cos(a + 1) * r, Math.sin(a + 1) * r * .8, z, 0, 0, 1, a, .3 * s * (1 + t), .3 * s * (1 + t), .3 * s * (1 + t), mat(i / 2));
                }
                if (v == 2 || v == 3) for (int i = 0; i < (low ? 2 : prism ? 5 : 3); i++) {
                    double t = Math.clamp(u * 1.7 - i * .16, 0, 1);
                    if (t <= 0 || t >= 1) continue;
                    double z = .6 + (len - .6) * t, r = .3 + half * z;
                    if (v == 2) part(RING, 0, 0, z, 0, 0, 1, 0, r * s, r * s, 1.3 * s, mat(i));
                    else part(STAR6, 0, 0, z, 0, 0, 1, age * .3, r * s, r * s, .18 * s, mat(i));
                }
                if (v == 3 && !low) for (int i = 0; i < 3; i++) bolt(0, 0, .5, Math.cos(i * 2.1) * half * len, Math.sin(i * 2.1) * half * len * .7, len * Math.min(1, u * 2), .1, i, st.accent);
            }
            case "dive" -> {
                double w = Math.min(1, u * 1.9), y = 3.6 * (1 - w) * (1 - w * .3) - .5 * w, z = Math.max(.6, len * (.35 + .65 * w)), k = s * Math.min(1, (1 - u) * 4);
                double dy = -2.6, dz = len * .5;
                part(SPIKE, 0, y, z, 0, dy, dz, age * .4, 3.2 * k, 3.2 * k, 1.5 * k, st.hard);
                if (v == 1) for (int side = -1; side <= 1; side += 2) for (int i = 0; i < (low ? 1 : 3); i++)
                    part(QUILL, side * .2, y + .3, z - .2, side * (1 - .2 * i), .9 + .3 * i, -.5, 0, 1.6 * k, .7 * k, (1.5 - .25 * i) * k, st.accent);
                streaks(0, y, z, 0, dy, dz, 1.1 * k);
                for (int j = 1; j <= (low ? 3 : 7); j++) {
                    double b = j * .34;
                    puff(Math.sin(age + j * 2) * .2, y + b * .75, z - b * dz / 3.6, (.85 - .08 * j) * k, 0, j);
                }
                double g = (u - .5) / .5;
                splash(0, -1.4, len, g, 2.1 * s, 11);
                if (g > 0 && !low) for (int i = 0; i < 6; i++) {
                    double a = i * TAU / 6;
                    part(SPIKE, Math.cos(a) * .7 * s, -1.4, len + Math.sin(a) * .7 * s, Math.cos(a) * .6, 1, Math.sin(a) * .6, 0, 1.4 * s * (1 - g), 1.4 * s * (1 - g), 1.4 * s * Math.min(1, g * 5) * (1 - g), mat(i));
                }
            }
            case "chain" -> {
                // Links thrown out to the target: wraps round it (0), hooks it (1) or spears it (2).
                double reach = .5 + (len - .5) * Math.min(1, age / 4), k = s * Math.min(1, (1 - u) * 6);
                int m = low ? n : (int) Math.clamp(len * 1.6, n, 16);
                for (int i = 0; i < m; i++) {
                    double t = i / (double) m, z = .5 + (reach - .5) * t;
                    part(LINK, Math.sin(t * 6 + age * .5) * .12 * (1 - u), -.15 - .25 * Math.sin(Math.PI * t), z, i % 2, 1 - i % 2, .15, 0, .17 * k, .17 * k, .4 * k, i % 3 == 2 ? st.accent : st.hard);
                    if (i % 3 == 0 && !low) puff(0, -.1 - .25 * Math.sin(Math.PI * t), z, .3 * k, Math.PI / 2, i);
                }
                if (v == 1) {
                    part(HOOK, .1, -.1, reach + .2, 0, 0, 1, Math.PI / 2, .75 * k, .8 * k, .75 * k, st.accent);
                    part(FANG, .1, -.75 * k, reach - .35, 0, .3, -1, 0, 1.1 * k, 1.1 * k, .6 * k, st.accent);
                } else if (v == 2) {
                    part(SPIKE, 0, -.15, reach - .5, 0, 0, 1, 0, 2.0 * k, 2.0 * k, 1.4 * k, st.accent);
                    for (int e = -1; e <= 1; e += 2) part(FANG, e * .1, -.15, reach + .1, e * .8, 0, -1, 0, .9 * k, .9 * k, .6 * k, st.accent);
                } else if (age > 3) for (int i = 0; i < (low ? 5 : 10); i++) {
                    double a = i * TAU / 10 * 2 + age * .1;
                    part(LINK, Math.cos(a) * .6, -.8 + i * .14, reach + Math.sin(a) * .6, -Math.sin(a), .2, Math.cos(a), 0, .17 * k, .17 * k, .4 * k, i % 3 == 0 ? st.accent : st.hard);
                }
                hit(0, 0, len, (age - 4) / 8, 1.0 * s);
            }
            case "serpent" -> {
                // A whole dragon made of the element winding out to bite (v 1: with a crest and horns).
                double z = .8 + (len - .8) * go, amp = look.angle();
                int m = low ? n / 2 : n;
                for (int i = 0; i < m; i++) {
                    double b = z - .35 - i * .42 * s;
                    if (b < .2) break;
                    double x = Math.sin(b * 1.1 - age * .35) * amp, y = Math.cos(b * .8 - age * .3) * amp * .5, fat = (.42 - .025 * i) * s * left;
                    part(ORB, x, y, b, 0, 0, 1, 0, fat, fat, fat * 1.25, i % 2 == 0 ? st.hard : st.accent);
                    if (v == 1 && !low) part(FANG, x, y + fat * .7, b, 0, 1, -.7, 0, fat * 1.4, fat * 1.4, fat * 1.5, st.accent);
                    if (i % 2 == 1) puff(x, y + .1, b, fat * 1.9, Math.PI / 2, i);
                }
                double hx = Math.sin(z * 1.1 - age * .35) * amp, hy = Math.cos(z * .8 - age * .3) * amp * .5, bite = .35 + .3 * Math.cos(Math.min(1, u * 1.8) * Math.PI), k = s * left;
                for (int side = -1; side <= 1; side += 2) {
                    part(BOX, hx, hy + side * bite * .45 * k, z + .2 * k, 0, side * bite, 1, 0, .55 * k, .2 * k, .95 * k, st.hard);
                    for (int e = -1; e <= 1; e += 2) {
                        part(FANG, hx + e * .2 * k, hy + side * bite * .55 * k, z + .6 * k, 0, -side, .1, 0, .6 * k, .6 * k, .32 * k, FANG_BONE);
                        if (side > 0) part(FANG, hx + e * .22 * k, hy + .4 * k, z - .2 * k, e * .4, .6, -1, 0, 1.0 * k, 1.0 * k, (v == 1 ? 1.1 : .7) * k, st.accent);
                    }
                }
                hit(0, 0, len, land, 1.4 * s);
            }
            case "spikes" -> {
                // The floor bursts in a line toward the target (v 1: great slabs that lean).
                int m = low ? Math.max(3, n * 2 / 3) : n;
                for (int i = 0; i < m; i++) {
                    double t = (i + 1.0) / m, rise = Math.clamp(u * 3.2 - t * 1.2, 0, 1);
                    if (rise <= 0) continue;
                    double z = .8 + (len - .8) * t, x = (i % 2 - .5) * .7 * s, h = (1.1 + 1.1 * t) * s * rise * Math.min(1, (1 - u) * 3);
                    part(v == 1 ? GEM : SPIKE, x, -1.55 + (v == 1 ? h * .5 : 0), z, x * .5, 1, .35, i, (v == 1 ? .45 * h : 2.2 * s * rise * left), (v == 1 ? .4 * h : 2.2 * s * rise * left), (v == 1 ? .9 * h : h * 1.3), mat(i));
                    if (!low) part(SPIKE, -x * 1.3, -1.55, z - .25, -x, 1, .1, i, 1.3 * s * rise * left, 1.3 * s * rise * left, h * .7, st.accent);
                    puff(x, -1.2 + h * .3, z, (.4 + .35 * rise) * s * left, 0, i);
                }
                if (st == LIGHTNING || st == GOD_LIGHTNING) bolt(0, -1.2, .6, 0, -1.2, len * go, .09 * left, 4, st.accent);
                hit(0, -.4, len, land, 1.0 * s);
            }
            case "fan" -> {
                int m = low ? Math.max(2, n * 2 / 3) : n;
                for (int i = 0; i < m; i++) {
                    double t = m == 1 ? 0 : i / (double) (m - 1) - .5, a = t * 2 * tilt, w = go;
                    double z = Math.cos(a) * (.5 + (len - .5) * w), x = Math.sin(a) * (.5 + (len - .5) * w) + t * .6, y = .15 - Math.abs(t) * .3, k = s * left;
                    double dx = Math.sin(a), dz = Math.cos(a);
                    if (v == 1) plate(PLATE, x, y - .5 * k + .3 * Math.sin(i * 2.4), z, a + age * .25, .4, 1.3 * k, 1.3 * k, 1.1 * k, mat(i));
                    else if (v == 2) { // caltrops
                        for (int e = 0; e < 3; e++) part(FANG, x, y, z, Math.cos(e * 2.1 + age * .3 + i), Math.sin(e * 2.1 + age * .3 + i), .3 - e * .3, 0, 1.4 * k, 1.4 * k, 1.1 * k, mat(i));
                    } else if (v == 3) part(QUILL, x, y, z - .5 * k, dx, 0, dz, .5 * Math.sin(age + i), 1.8 * k, .5 * k, 1.2 * k, mat(i));
                    else part(FANG, x, y, z - .7 * k, dx, .05, dz, 0, 1.5 * k, 1.1 * k, 1.35 * k, mat(i));
                    puff(x - dx * .7, y, z - dz * .7, .45 * k, Math.PI / 2 + a, i);
                    if (!low && m < 6) puff(x - dx * 1.2, y, z - dz * 1.2, .34 * k, Math.PI / 2 + a, i + 1);
                }
                hit(0, 0, len, land, 1.0 * s);
            }
            case "bolt" -> {
                double w = Math.min(1, u * 4), k = s * left;
                for (int i = 0; i < n; i++) {
                    double t = n == 1 ? 0 : i - (n - 1) / 2.0, a = t * tilt / Math.max(1, n - 1) * 2;
                    double z = Math.cos(a) * len * w, x = Math.sin(a) * len * w + t * .25;
                    bolt(t * .2, .1 * (i % 2), .3, x, v == 1 ? Math.sin(i * 2.0) * .5 : 0, z, (n == 1 ? .2 : .13) * k, i, i % 2 == 0 ? st.hard : st.accent);
                    if (v == 1 && !low) { // side forks that whip out like a snake's tongue
                        double m = z * (.45 + .1 * (i % 3));
                        bolt(x * .5, 0, m, x * .5 + (i % 2 == 0 ? .9 : -.9), .7, m + 1.0, .07 * k, i + 9, st.accent);
                    }
                    if (i < 4) puff(x, 0, z, .7 * k, 0, i);
                }
                for (int i = 0; i < (low ? 2 : 5); i++) puff((hash(i + (int) age, 3) - .5) * .8, (hash(i + (int) age, 4) - .5) * .8, len * (i + .5) / 5 * w, .35 * k, age, i);
                hit(0, 0, len, (u - .25) / .75, 1.4 * s);
            }
            case "ghosts" -> {
                // After-images of the mage left along the path; the last one strikes.
                for (int i = 0; i < n; i++) {
                    double t = n == 1 ? 1 : i / (double) (n - 1), w = Math.clamp(u * 3 - t * 1.3, 0, 1), gone = Math.clamp((1 - u) * 3 - (1 - t) * 1.2, 0, 1);
                    double k = Math.min(w * 3, 1) * gone * .95;
                    if (k < .05) continue;
                    double x = v == 2 ? (i == 0 ? -.7 : .7) : Math.sin(i * 1.7) * .25, z = v == 2 ? len * Math.min(1, u * 2) : len * t;
                    silhouette(x, z, k, i, v);
                }
                if (v == 1 || v == 3) { // the hole in the dark it stepped through
                    double k = Math.sin(Math.PI * u);
                    part(ORB, 0, -.4, .2, 0, 0, 1, 0, .55 * k, 1.0 * k, .1 * k + .02, st.accent);
                    if (v == 1) part(RING, 0, -.4, len, 0, 0, 1, age * .1, .75 * k, .95 * k, 1.2 * k, st.hard);
                    else for (int i = 0; i < 5; i++) puff((i - 2) * .3, -1.3, len, .5 * k, 0, i);
                } else {
                    double z = Math.max(.8, len - .5);
                    part(CRES, 0, 0, z, 0, 0, 1, .7, 1.2 * s * Math.sin(Math.PI * u), 1.0 * s, 1.1 * s * Math.sin(Math.PI * u), st.accent);
                    if (v == 2) part(CRES, 0, 0, z, 0, 0, 1, -.7, 1.2 * s * Math.sin(Math.PI * u), 1.0 * s, 1.1 * s * Math.sin(Math.PI * u), st.hard);
                    hit(0, 0, len, land, 1.0 * s);
                }
            }
            case "comet" -> {
                double z = .6 + (len - .6) * go, k = s * left;
                if (v == 2) for (int side = -1; side <= 1; side += 2) for (int i = 0; i < (low ? 2 : 4); i++)
                    part(QUILL, side * .3, .3 - .2 * i, z - .4, side * (1.1 - .15 * i), .25 - .2 * i, -1.1, 0, 1.6 * k, .6 * k, (2.0 - .3 * i) * k, i % 2 == 0 ? st.hard : st.accent);
                else part(SPIKE, 0, 0, z - .9 * k, 0, 0, 1, age * .5, 4.4 * k, 4.4 * k, 1.3 * k, st.hard);
                for (int i = 0; i < (low ? 5 : 12); i++) {
                    double t = i / 12.0, a = i * 2.4 + age * .4, r = (.35 + .35 * t) * k, b = z - .3 - t * 2.6 * k;
                    if (b < .2) break;
                    puff(Math.cos(a) * r, Math.sin(a) * r, b, (.65 - .3 * t) * k, Math.PI / 2, i);
                }
                if (v == 1) for (int i = 0; i < n; i++) {
                    double b = z - .8 - i * .8;
                    if (b < .3) break;
                    part(RING, 0, 0, b, 0, 0, 1, 0, (.75 + .25 * i) * k, (.75 + .25 * i) * k, 1.4 * k, i % 2 == 0 ? st.accent : st.hard);
                }
                if (v == 0) part(BOX, .2, -.1, z, -.8, 0, .6, 0, .32 * k, .32 * k, .9 * k, st.accent); // the elbow leading
                hit(0, 0, len, land, 1.4 * s);
            }
            case "wheel" -> {
                double z = .9 + (len - .9) * go, r = .95 * s * left, spin = -age * .9, y = v == 0 ? 0 : -.45 + (1 - s) * .5;
                fr.at(0, y, z, A);
                part(RING, 0, y, z, 1, 0, 0, 0, r, r, 2.0 * s, st.hard);
                for (int i = 0; i < (low ? n / 2 : n); i++) {
                    double a = spin + i * TAU / n, c = Math.cos(a), q = Math.sin(a);
                    if (v == 2) { // vipers biting out of the rim
                        part(QUILL, 0, y + q * r, z + c * r, 0, q * .6 + c, c * .6 - q, 0, 1.4 * s * left, 1.4 * s * left, .9 * s * left, st.accent);
                    } else part(BLADE, 0, y + q * r * .25, z + c * r * .25, 0, q, c, Math.PI / 2, 1.6 * s * left, 1.6 * s * left, r * 1.15, st.accent);
                    puff(0, y + Math.sin(a + .3) * r * 1.05, z + Math.cos(a + .3) * r * 1.05, .55 * s * left, a, i);
                }
                if (v == 1 && !low) for (int i = 0; i < 2; i++) bolt(0, y, z, (i - .5) * 1.6, y + 1.1, z - .6, .07, i, st.accent);
                for (int j = 1; j <= (low ? 1 : 4); j++) puff(0, y - r * .8, z - r - j * .4, (.55 - .1 * j) * s * left, Math.PI / 2, j);
                hit(0, 0, len, land, 1.2 * s);
            }
            case "shards" -> {
                // It cracks first, then the pieces fly (v 1: they rise into a crown before they fall in).
                double z = len, g = Math.clamp((u - .25) / .75, 0, 1), in = Math.min(1, u * 4);
                if (u < .35) {
                    part(STAR6, 0, 0, Math.max(.8, z - .3), 0, 0, 1, 0, 1.0 * s * in, 1.0 * s * in, .2, st.accent);
                    puff(0, 0, z * in, .8 * s, 0, 0);
                }
                for (int i = 0; i < (low ? n / 2 : n); i++) {
                    double a = i * TAU / n + .2, c = Math.cos(a), q = Math.sin(a), k = s * in * Math.min(1, (1 - u) * 3);
                    if (v == 1) {
                        double r = s * (.95 - .55 * g), y = .9 * s - .9 * g;
                        part(SPIKE, c * r, y, z + q * r, -c * g, 1 - 2 * g, -q * g, 0, 1.5 * k, 1.5 * k, 1.2 * k, mat(i));
                        puff(c * r, y - .15, z + q * r, .42 * k, 0, i);
                    } else {
                        double d = s * (.3 + 1.7 * g);
                        part(i % 2 == 0 ? SPIKE : GEM, c * d, q * d, z - .4 * g, c, q, -.2, age * .5, i % 2 == 0 ? 1.4 * k : .25 * k, i % 2 == 0 ? 1.4 * k : .25 * k, i % 2 == 0 ? 1.1 * k : .3 * k, mat(i));
                        puff(c * d * .6, q * d * .6, z, .5 * k, a, i);
                    }
                }
                if (st == LIGHTNING || st == GOD_LIGHTNING) for (int i = 0; i < (low ? 1 : 3); i++) bolt(0, 0, z, Math.cos(i * 2.1 + .5) * 1.8 * s * g, Math.sin(i * 2.1 + .5) * 1.8 * s * g, z, .08, i, st.accent);
            }
            case "seal" -> {
                // An exorcist's seal or a holy brand, pressed onto the target and turned like a lock.
                double z = Math.max(1, len * Math.min(1, u * 2.2)) - .4, k = s * Math.min(1, u * 5) * left, turn = u < .5 ? age * .25 : Math.PI / 4;
                part(RING, 0, 0, z, 0, 0, 1, 0, 1.05 * k, 1.05 * k, 1.5 * k, st.hard);
                part(n > 4 ? STAR6 : STAR4, 0, 0, z, 0, 0, 1, turn, .95 * k, .95 * k, .16 * k, st.accent);
                for (int i = 0; i < (low ? n / 2 : n); i++) {
                    double a = turn + i * TAU / n;
                    part(QUILL, Math.cos(a) * 1.05 * k, Math.sin(a) * 1.05 * k, z, Math.cos(a), Math.sin(a), 0, 0, 1.0 * k, 1.0 * k, .55 * k, st.hard);
                    puff(Math.cos(a) * 1.2 * k, Math.sin(a) * 1.2 * k, z - .1, .4 * k, a, i);
                }
                if (v == 1) for (int i = 0; i < (low ? 2 : 4); i++) puff(Math.sin(age + i) * .3, Math.cos(age + i) * .3, z - .6 - i * .6, .7 * k, Math.PI / 2, i);
                hit(0, 0, len, land, (v == 1 ? 1.9 : 1.2) * s);
            }
            case "gate" -> {
                // Two posts and a beam burst from the floor at the target: a shrine gate, a rampart, a curtain of fumes.
                double h = 2.6 * s * Math.min(1, u * 4) * Math.min(1, (1 - u) * 3.5), z = Math.max(1.2, len - .2), y0 = -1.55;
                if (v == 2) {
                    for (int i = 0; i < (low ? 7 : 14); i++) {
                        double x = (i % 7 - 3) * .42 * s, y = y0 + ((i * .37 + age * .07) % 1) * h;
                        puff(x, y, z + .2 * Math.sin(age * .3 + i), .75 * s * left, 0, i);
                    }
                    for (int i = 0; i < n; i++) part(FANG, (i - (n - 1) / 2.0) * .8 * s, y0 + h, z, 0, -1, 0, 0, 1.2 * s * left, 1.2 * s * left, .8 * s * left, st.accent);
                } else if (v == 1) for (int i = 0; i < n; i++) {
                    double x = (i - (n - 1) / 2.0) * .95 * s;
                    plate(PLATE, x, y0, z, 0, -.1, 1.25 * s, h * (i == n / 2 ? 1 : .82), 1.1 * s, i % 2 == 0 ? st.hard : st.accent);
                    puff(x, y0 + .2, z + .2, .6 * s * left, 0, i);
                } else {
                    for (int side = -1; side <= 1; side += 2) {
                        bar(ROD, side * .95 * s, y0, z, side * .85 * s, y0 + h, z, .34 * s, st.hard);
                        for (int i = 0; i < (low ? 1 : 3); i++) puff(side * .9 * s, y0 + h * (.2 + .3 * i), z, .55 * s * left, 0, i);
                    }
                    if (u > .2) {
                        bar(BOX, -1.4 * s, y0 + h, z, 1.4 * s, y0 + h, z, .32 * s * left, st.accent);
                        bar(BOX, -1.0 * s, y0 + h * .8, z, 1.0 * s, y0 + h * .8, z, .2 * s * left, st.hard);
                        for (int i = 0; i < (low ? 2 : 5); i++) puff((i - 2) * .6 * s, y0 + h + .25, z, .5 * s * left, 0, i);
                    }
                }
                hit(0, -.2, z, land, 1.2 * s);
            }
            case "sinking" -> {
                // It sinks into the ground and comes back up under the target.
                double w = Math.clamp(u * 2.5, 0, 1), up = Math.clamp((u - .3) * 3.5, 0, 1), k = s * left;
                for (int i = 0; i < (low ? 3 : 7); i++) puff(Math.sin(i * 2.2) * .3, -1.5, .4 + (len - .4) * w * i / 6, .45 * k, Math.PI / 2, 1);
                if (up > 0) for (int i = 0; i < n; i++) {
                    double x = n == 1 ? 0 : (i - .5) * .9;
                    if (v == 1) part(FANG, x, -1.6, len, -x * .35, 1, 0, 0, 2.6 * k, 2.6 * k, 2.6 * k * up, i == 0 ? st.hard : st.accent);
                    else {
                        part(BLADE, x, -1.6 + .9 * up, len, 0, 1, 0, 0, 3.0 * k, 3.0 * k, 2.6 * k * up, st.hard);
                        part(BOX, x, -1.5 + .8 * up, len, 0, 1, 0, 0, 1.0 * k, .25 * k, .18 * k, st.accent);
                    }
                }
                splash(0, -1.5, len, (u - .3) / .7, 1.4 * s, 8);
            }
            case "pulse" -> {
                for (int i = 0; i < n; i++) {
                    double t = Math.clamp(u * 1.9 - i * .24, 0, 1);
                    if (t <= 0 || t >= 1) continue;
                    double z = .5 + (len - .5) * t, r = (.3 + .7 * t) * s * Math.min(1, (1 - t) * 4);
                    part(RING, 0, 0, z, 0, 0, 1, 0, r, r, 1.5 * s, i % 2 == 0 ? st.hard : st.accent);
                    for (int e = 0; e < (low ? 2 : 4); e++) puff(Math.cos(e * TAU / 4 + i + age * .2) * r, Math.sin(e * TAU / 4 + i + age * .2) * r, z, .42 * s, 0, e);
                }
                hit(0, 0, len, land, 1.2 * s);
            }
            case "paw" -> {
                // A giant paw swings in and presses down: pad, toes and claws (v 1: a webbed or hoofed foot, no claws).
                for (int i = 0; i < n; i++) {
                    double w = Math.clamp((u * 1.3 - i * .3) * 2, 0, 1);
                    if (w <= 0) continue;
                    double k = s * left, side = n == 1 ? 0 : (i % 2 == 0 ? .6 : -.6) * s;
                    double x = side + Math.sin(tilt) * 2.2 * (1 - w), y = 1.5 * Math.cos(tilt) * (1 - w) * s, z = .6 + (len - .6) * w;
                    part(ORB, x, y, z, 0, -.2, 1, 0, .55 * k, .5 * k, .4 * k, st.hard);
                    part(GEM, x, y - .08 * k, z + .28 * k, 0, 0, 1, 0, .3 * k, .24 * k, .2 * k, st.accent);
                    for (int t = 0; t < 4; t++) {
                        double a = (t - 1.5) * .45, tx = x + Math.sin(a) * .68 * k, ty = y + Math.cos(a) * .62 * k - .05 * k;
                        part(v == 1 ? QUILL : ORB, tx, ty, z + .1 * k, Math.sin(a), Math.cos(a) * .4, 1, 0, (v == 1 ? 1.4 : .2) * k, (v == 1 ? .5 : .2) * k, (v == 1 ? .6 : .22) * k, st.hard);
                        if (v != 1) part(FANG, tx, ty + .06 * k, z + .42 * k, Math.sin(a) * .5, .3, 1, 0, .55 * k, .55 * k, .55 * k, FANG_BONE);
                    }
                    for (int j = 1; j <= (low ? 2 : 5); j++) puff(x + Math.sin(tilt) * .3 * j, y + Math.cos(tilt) * .25 * j, z - .3 * k - j * .35, (.62 - .07 * j) * k, Math.PI / 2, j);
                }
                hit(0, 0, len, land, 1.5 * s);
            }
            case "flock" -> {
                // Small creatures racing at the foe: flapping birds and bats, or (v 1) running beasts, (v 2) one big spirit.
                for (int i = 0; i < n; i++) {
                    double d = hash(i, 31) * .25, w = Math.clamp((u - d) * 1.9, 0, 1), keep = Math.min(1, (1 - u) * 5) * Math.min(1, w * 6);
                    if (w <= 0 || keep <= 0) continue;
                    double spread = n == 1 ? 0 : 1.3 * s * (1 - .65 * w), a = i * 2.399;
                    double x = Math.cos(a + age * .08) * spread * Math.sqrt((i + .5) / n), y = v == 1 ? -1.0 + .3 * Math.abs(Math.sin(age * .9 + i)) : Math.sin(a + age * .08) * spread * .7 * Math.sqrt((i + .5) / n);
                    double z = .5 + (len - .5) * w, k = (n == 1 ? 1.1 : .55) * s * keep, flap = Math.sin(age * 1.3 + i * 2);
                    part(ORB, x, y, z, 0, 0, 1, 0, .3 * k, .28 * k, .62 * k, mat(i));
                    part(ORB, x, y + .16 * k, z + .62 * k, 0, 0, 1, 0, .22 * k, .22 * k, .24 * k, mat(i));
                    part(FANG, x, y + .12 * k, z + .82 * k, 0, -.15, 1, 0, .4 * k, .4 * k, .35 * k, v == 0 ? FANG_BONE : mat(i + 1));
                    for (int e = -1; e <= 1; e += 2) {
                        if (!look.style().equals("feather")) // ears; birds have none
                            part(FANG, x + e * .13 * k, y + .36 * k, z + .55 * k, e * .3, 1, -.2, 0, .45 * k, .45 * k, .34 * k, mat(i + 1));
                        if (v == 1) for (int leg = -1; leg <= 1; leg += 2)
                            part(BOX, x + e * .18 * k, y - .3 * k, z + leg * .35 * k, 0, -1, leg * e * flap * .8, 0, .12 * k, .12 * k, .5 * k, mat(i));
                        else for (int q = 0; q < (low ? 1 : 3); q++)
                            part(QUILL, x + e * .15 * k, y + .05 * k, z + .1 * k - q * .22 * k, e, flap * .8, -.25 - q * .3, 0, 1.7 * k, .6 * k, (1.15 - .2 * q) * k, mat(i + q % 2));
                    }
                    if (v != 0 || n == 1) part(QUILL, x, y + .1 * k, z - .45 * k, 0, .35 + .2 * flap, -1, 0, 1.5 * k, 1.5 * k, .8 * k, mat(i + 1));
                    for (int j = 1; j <= (low ? 1 : 2); j++) puff(x, y, z - (.5 + .4 * j) * k, (.8 - .2 * j) * k, Math.PI / 2, i + j);
                }
                hit(0, 0, len, land, 1.2 * s);
            }
            case "bubbles" -> {
                // Round bubbles, each with a bright ring, wobbling forward and popping where they land.
                int m = low ? Math.max(3, n / 2) : n;
                for (int i = 0; i < m; i++) {
                    double w = Math.clamp((u - hash(i, 41) * .3) * 1.8, 0, 1), k = s * (.25 + .3 * hash(i, 42)) * Math.min(1, w * 5) * Math.min(1, (1 - u) * 6);
                    if (w <= 0) continue;
                    double a = i * 2.399, d = (.2 + .8 * w) * s * Math.sqrt((i + .5) / m), x = Math.cos(a) * d + Math.sin(age * .3 + i) * .1, y = Math.sin(a) * d * .8 + Math.cos(age * .25 + i) * .1, z = .5 + (len - .5) * w;
                    part(ORB, x, y, z, 0, 0, 1, 0, k, k, k, mat(i));
                    part(RING, x, y, z, Math.sin(age * .1 + i) * .4, .3, 1, 0, k * 1.25, k * 1.25, k, mat(i + 1));
                    if (v == 1) puff(x, y, z - k * 1.6, k * 1.6, Math.PI / 2, i);
                }
                hit(0, 0, len, land, 1.5 * s);
            }
            case "toss" -> {
                // Things lobbed in an arc: 0 stones, 1 nuts with a cap, 2 bones, 3 scrap, 4 bombs with a fuse.
                for (int i = 0; i < n; i++) {
                    double w = Math.clamp((u - (n == 1 ? 0 : .35 * i / n)) * 2.1, 0, 1);
                    if (w <= 0) continue;
                    double x = n == 1 ? 0 : (hash(i, 51) - .5) * 1.6 * s, z = .5 + (len - .5) * w, y = Math.sin(Math.PI * w) * (.6 + .5 * hash(i, 52)) - .1;
                    double k = s * (n == 1 ? .75 : .42) * Math.clamp((1.15 - w) * 6, 0, 1), turn = age * .5 + i;
                    if (k > .02) switch (v) {
                        case 1 -> {
                            part(ORB, x, y, z, Math.sin(turn), Math.cos(turn), .4, 0, .42 * k, .42 * k, .55 * k, st.hard);
                            part(ORB, x + Math.sin(turn) * .3 * k, y + Math.cos(turn) * .3 * k, z + .12 * k, Math.sin(turn), Math.cos(turn), .4, 0, .5 * k, .5 * k, .3 * k, st.accent);
                        }
                        case 2 -> {
                            part(ROD, x, y, z, Math.sin(turn), Math.cos(turn), .2, 0, .16 * k, .16 * k, 1.1 * k, FANG_BONE);
                            for (int e = -1; e <= 1; e += 2) part(GEM, x + e * Math.sin(turn) * .55 * k, y + e * Math.cos(turn) * .55 * k, z + e * .1 * k, 0, 0, 1, 0, .22 * k, .22 * k, .22 * k, FANG_BONE);
                        }
                        case 3 -> part(i % 3 == 0 ? LINK : i % 3 == 1 ? BOX : FANG, x, y, z, Math.sin(turn), Math.cos(turn), .3, turn, .6 * k, .6 * k, .8 * k, mat(i));
                        case 4 -> {
                            part(ORB, x, y, z, 0, 0, 1, turn, .55 * k, .55 * k, .55 * k, mat(i));
                            part(ROD, x, y + .6 * k, z, .3, 1, 0, 0, .1 * k, .1 * k, .4 * k, st.accent);
                            puff(x + .1 * k, y + .9 * k, z, .5 * k, 0, 0);
                        }
                        default -> part(GEM, x, y, z, Math.sin(turn), Math.cos(turn), .4, turn, .5 * k, .42 * k, .46 * k, mat(i));
                    }
                    for (int j = 1; j <= (low ? 1 : 3); j++) puff(x, y - .06 * j, z - j * .32 * s, (.6 - .12 * j) * k * 1.3, Math.PI / 2, i + j);
                    if (n > 1) hit(x, -.1, len, (u - .35 * i / n - .45) * 3, .8 * s);
                }
                if (n == 1) hit(0, 0, len, land, 1.8 * s);
            }
            case "cards" -> {
                // Thrown cards: 0 a spinning spread, 1 dealt in a line, 2 a fan closing on the foe, 3 one big card.
                for (int i = 0; i < n; i++) {
                    double t = n == 1 ? 0 : i / (n - 1.0) * 2 - 1, w = Math.clamp((u - (v == 1 ? .4 * i / n : .15 * hash(i, 61))) * 2, 0, 1);
                    if (w <= 0) continue;
                    double z = .5 + (len - .5) * w, k = s * (v == 3 ? 1.9 : .85) * Math.clamp((1.2 - w) * 5, 0, 1) * Math.min(1, w * 5), side = v == 2 ? t * 2.2 * Math.sin(Math.PI * Math.min(1, w * .95)) : v == 1 || n == 1 ? 0 : t * Math.tan(tilt) * z;
                    double y = v == 0 ? (hash(i, 62) - .5) * .8 : v == 1 ? .12 * Math.sin(i * 2) : .25 * Math.sin(Math.PI * w), spin = age * .8 + i * 1.3;
                    if (v == 3) card(0, 0, z, Math.sin(age * .5), 0, Math.cos(age * .5), 0, k, i);
                    else card(side, y, z, .25 * t + .3 * Math.sin(spin), .75, -.7, spin, k, i);
                    for (int j = 1; j <= (low ? 1 : n > 5 ? 2 : 4); j++)
                        puff(side - .1 * t * j, y, z - (.25 + .3 * j) * Math.max(.7, k), (.55 - .09 * j) * k, Math.PI / 2, i + j);
                    if (v == 1) hit(0, 0, len, (u - .4 * i / n - .45) * 3, .8 * s);
                }
                if (v != 1) hit(0, 0, len, land, 1.4 * s);
            }
            case "hand" -> {
                // Cards held up as a guard: 0 one open hand, 1 a brick wall of cards.
                double hold = Math.min(1, age / 4) * Math.min(1, (1 - u) * 6 + .02);
                for (int i = 0; i < n; i++) {
                    double t = n == 1 ? 0 : i / (n - 1.0) * 2 - 1, a = t * .85;
                    if (v == 1) {
                        int row = i % 3;
                        double x = ((i / 3) - (n / 3 - 1) / 2.0) * .62 * s + (row == 1 ? .2 : 0);
                        card(x, (row - 1) * .82 * s, .04 * row + .05 * Math.sin(age * .2 + i), 0, 0, 1, 0, s * hold, i);
                    } else card(Math.sin(a) * 1.25 * s, Math.cos(a) * 1.25 * s - 1.05, .06 * i, 0, 0, 1, -a, 1.35 * s * hold, i);
                    puff(Math.sin(a) * 1.9 * s, v == 1 ? (i % 3 - 1) * .9 * s : Math.cos(a) * 1.9 * s - 1.05, -.05, .42 * s * hold, 0, i);
                }
            }
            case "shot" -> {
                // Gunfire. Muzzle flash, rounds and smoke: 0 one round, 1 a spread, 2 a corkscrew, 3 a skipping round,
                // 4 a rail of light through everything, 5 a heavy ball, 6 rounds one after another.
                double flash = Math.clamp(1 - u * 4, 0, 1);
                if (flash > 0) {
                    part(STAR6, 0, 0, .55, 0, 0, 1, .4, .75 * s * flash, .75 * s * flash, .18, st.accent);
                    glow(ORB, 0, 0, .5, 0, 0, 1, .7 * s, .7 * s, .5 * s, (float) (.22 * flash));
                }
                for (int i = 0; i < (low ? 2 : 4); i++) // smoke curling off the barrel
                    puff(Math.sin(i * 2.1) * .2 * (1 + u * 2), .1 + u * (.5 + .2 * i), .5 + .12 * i, .42 * s * (1 - u), 0, i);
                if (v == 4) {
                    double z = .6 + (len - .6) * Math.min(1, u * 4), w = .16 * s * left;
                    part(ROD, 0, 0, (z + .6) / 2, 0, 0, 1, age * .2, w, w, z - .6, st.accent);
                    glow(ROD, 0, 0, (z + .6) / 2, 0, 0, 1, 2.4 * w, 2.4 * w, z - .6, .4f);
                    for (int i = 0; i < n; i++) {
                        double zz = 1 + (z - 1) * (i + .5) / n, rr = (.28 + .5 * u) * s * left;
                        part(RING, 0, 0, zz, 0, 0, 1, 0, rr, rr, 1.2 * s, mat(i));
                        puff(Math.cos(i * 2.4) * rr, Math.sin(i * 2.4) * rr, zz, .3 * s * left, Math.PI / 2, i);
                    }
                    hit(0, 0, len, (u - .25) / .75, 1.2 * s);
                } else for (int i = 0; i < n; i++) {
                    double lag = v == 6 ? .5 * i / n : 0, w = Math.clamp((u - lag) * 2.6, 0, 1);
                    if (w <= 0 || w >= 1 && u > lag + .5) { if (v == 6) hit(0, 0, len, (u - lag - .36) * 3, .7 * s); continue; }
                    double z = .6 + (len - .6) * w, a = i * 2.399, off = v == 1 ? Math.tan(tilt) * z * Math.sqrt((i + .5) / n) : v == 2 ? .35 * s * w : v == 6 ? .12 : 0;
                    double x = Math.cos(v == 2 ? age * 1.2 + a : a) * off, y = Math.sin(v == 2 ? age * 1.2 + a : a) * off * (v == 1 ? .6 : 1);
                    if (v == 3) y = -1.1 + 1.1 * Math.abs(Math.cos(w * Math.PI * 2.5));
                    double k = s * (v == 1 ? .7 : v == 5 ? 1.5 : 1);
                    if (v == 5) part(ORB, x, y, z, 0, 0, 1, age, .32 * k, .32 * k, .32 * k, st.hard);
                    else {
                        part(ROD, x, y, z - .12 * k, x / z, 0, 1, 0, .17 * k, .17 * k, .3 * k, st.hard);
                        part(SPIKE, x, y, z + .02 * k, x / z, 0, 1, 0, 1.1 * k, 1.1 * k, .36 * k, st.accent);
                    }
                    for (int j = 1; j <= (low ? 2 : n > 3 ? 3 : 6); j++) // the tracer
                        puff(x * (1 - .06 * j), y, z - (.1 + .3 * j) * k, (.46 - .05 * j) * k, Math.PI / 2, i + j);
                }
                if (v != 4 && v != 6) hit(0, 0, len, (u - .4) / .6, (v == 5 ? 1.7 : 1.1) * s);
            }
            case "star" -> {
                // Starlight: 0 shooting stars, 1 a constellation drawn star by star to the foe, 2 an arrow of stars.
                double z = .5 + (len - .5) * go;
                if (v == 1) {
                    double px = 0, py = 0, pz = .4;
                    for (int i = 0; i < n; i++) {
                        double t = (i + 1.0) / n, on = Math.clamp((u * 2 - t) * 6 + 1, 0, 1) * left;
                        double x = i == n - 1 ? 0 : (hash(i, 71) - .5) * 1.5 * s, y = i == n - 1 ? 0 : (hash(i, 72) - .4) * 1.3 * s, zz = .4 + (len - .4) * t;
                        if (on <= 0) break;
                        bar(BOX, px, py, pz, px + (x - px) * on, py + (y - py) * on, pz + (zz - pz) * on, .055 * s, st.accent);
                        part(STAR4, x, y, zz, 0, 0, 1, age * .08 + i, .5 * s * on, .5 * s * on, .16 * s, mat(i));
                        puff(x, y, zz - .12, .5 * s * on, 0, i);
                        px = x; py = y; pz = zz;
                    }
                } else for (int i = 0; i < n; i++) {
                    double t = n == 1 ? 0 : i / (n - 1.0) * 2 - 1, x = t * Math.tan(tilt) * z, y = n == 1 ? 0 : .35 * Math.cos(i * 2.4), zz = z - .25 * Math.abs(t), k = s * left;
                    part(STAR4, x, y, zz, .3 * t, 0, 1, age * .5 + i, .75 * k, .75 * k, .26 * k, mat(i));
                    if (v == 2) {
                        part(ROD, x, y, zz - .85 * k, .3 * t, 0, 1, 0, .1 * k, .1 * k, 1.5 * k, st.hard);
                        for (int e = -1; e <= 1; e += 2) part(QUILL, x + e * .1 * k, y, zz - 1.5 * k, e * .8, 0, -1, 0, .9 * k, .4 * k, .55 * k, st.accent);
                    }
                    for (int j = 1; j <= (low ? 2 : n > 3 ? 3 : 6); j++) {
                        puff(x * (1 - .05 * j), y + .05 * Math.sin(age + j), zz - (.1 + .34 * j) * s, (.62 - .07 * j) * k, Math.PI / 2, i + j);
                        if (!low && j % 2 == 0) part(STAR4, x + Math.sin(j * 2.1 + i) * .3 * s, y + Math.cos(j * 2.1 + i) * .3 * s, zz - .4 * j * s, 0, 0, 1, age * .4 + j, .17 * k, .17 * k, .08, st.accent);
                    }
                }
                hit(0, 0, len, land, 1.3 * s);
            }
            case "word" -> {
                // The spell's own word in solid letters: 0 flies at the foe, 1 drops on it, 2 letters shot one by one.
                String w = word(look);
                double k = Math.min(s * 1.15, 6.0 / w.length()) * Math.min(1, u * 6) * left, wide = k * .8, z = v == 1 ? Math.max(1.6, len) : .8 + (len - .8) * go;
                double y = v == 1 ? 3.2 * (1 - Math.min(1, u * u * 6)) : 0;
                for (int i = 0; i < w.length(); i++) {
                    double t = i - (w.length() - 1) / 2.0, zz = v == 2 ? .8 + (len - .8) * Math.clamp(u * 2.4 - .8 * i / w.length(), 0, 1) : z;
                    if (v == 2 && zz <= .81) continue;
                    letter(w.charAt(i), v == 2 ? .15 * Math.sin(i * 2) : t * wide, y + .06 * Math.sin(age * .5 + i), zz, k, mat(i));
                    puff(v == 2 ? .15 * Math.sin(i * 2) : t * wide, y - .1, zz - .45 * k, .6 * k, Math.PI / 2, i);
                    if (!low && v != 2) puff(t * wide, y, zz - .85 * k, .42 * k, Math.PI / 2, i + 1);
                }
                if (v == 1) splash(0, -1.4, len, (u - .4) * 1.7, 1.8 * s, 8);
                hit(0, 0, len, land, 1.5 * s);
            }
            case "circles" -> {
                // Layered magic circles down the line of fire: 0 a bolt through them, 1 they fly as one, 2 they fan out.
                for (int i = 0; i < n; i++) {
                    double on = Math.clamp(u * 8 - i * .5, 0, 1) * left, t = n == 1 ? .3 : (i + .4) / n, spin = age * (i % 2 == 0 ? .16 : -.16);
                    double z = v == 1 ? Math.max(.6, .8 + (len - .8) * go - i * .38) : .8 + (len - 1.4) * t * (v == 2 ? go : .8), k = s * (v == 1 ? 1 - .1 * i : .55 + .6 * t) * on;
                    double x = v == 2 ? (i - (n - 1) / 2.0) * Math.tan(tilt) * z : 0;
                    part(RING, x, 0, z, 0, 0, 1, spin, .95 * k, .95 * k, 1.0 * s, mat(i));
                    part(i % 2 == 0 ? STAR6 : STAR4, x, 0, z, 0, 0, 1, -spin, .72 * k, .72 * k, .07, mat(i + 1));
                    for (int j = 0; j < (low ? 1 : 3); j++) puff(x + Math.cos(spin * 2 + j * 2.1) * k, Math.sin(spin * 2 + j * 2.1) * k, z, .36 * k, 0, i + j);
                }
                if (v == 0) {
                    double z = .6 + (len - .6) * Math.clamp(u * 2.4 - .3, 0, 1);
                    if (u > .13) {
                        part(SPIKE, 0, 0, z - .9 * s, 0, 0, 1, age * .5, 1.9 * s * left, 1.9 * s * left, 1.1 * s, st.accent);
                        for (int j = 1; j <= (low ? 2 : 6); j++) puff(0, 0, z - .8 * s - j * .36, (.7 - .07 * j) * s * left, Math.PI / 2, j);
                    }
                }
                hit(0, 0, len, land, 1.4 * s);
            }
            case "dolls" -> {
                // Totem dolls: 0 flying at the foe in formation, 1 in a row firing beams, 2 spinning together as a wheel.
                for (int i = 0; i < n; i++) {
                    double t = n == 1 ? 0 : i / (n - 1.0) * 2 - 1, a = i * TAU / n + age * (v == 2 ? .6 : .15), k = s * .8 * Math.min(1, u * 6) * left;
                    double z = v == 1 ? 1.1 : .7 + (len - .7) * go, rr = n == 1 ? 0 : v == 2 ? .75 * s : v == 1 ? 0 : .8 * s * (1 - .5 * go);
                    double x = v == 1 ? t * (.5 + .22 * n) : Math.cos(a) * rr, y = v == 1 ? .5 + .12 * Math.sin(age * .3 + i) : Math.sin(a) * rr;
                    doll(x, y, z, 0, 1, k, i);
                    if (v == 1) {
                        double w = Math.clamp(u * 3 - .3 * i / n - .3, 0, 1);
                        if (w > 0 && left > .1) {
                            bar(ROD, x, y, z + .2, x * (1 - w), y * (1 - w), z + (len - z) * w, .11 * s * left, st.accent);
                            for (int j = 1; j <= (low ? 1 : 3); j++) puff(x * (1 - w * j / 4), y * (1 - w * j / 4), z + (len - z) * w * j / 4, .4 * s * left, Math.PI / 2, i + j);
                        }
                    } else for (int j = 1; j <= (low ? 1 : 3); j++) puff(x, y, z - (.2 + .32 * j) * s, (.55 - .09 * j) * s * left, Math.PI / 2, i + j);
                }
                hit(0, 0, len, land, 1.3 * s);
            }
            case "horns" -> {
                // A lowered head behind its horns: 0 branching antlers, 1 two curved horns, 2 a boar's or pig's snout.
                double z = .6 + (len - .6) * go, k = s * left;
                part(ORB, 0, -.1, z - .5 * k, 0, 0, 1, 0, .42 * k, .4 * k, .6 * k, st.hard);
                part(v == 2 ? ROD : GEM, 0, -.2 * k, z + .1 * k, 0, 0, 1, 0, (v == 2 ? .5 : .22) * k, (v == 2 ? .42 : .2) * k, .4 * k, st.accent);
                for (int e = -1; e <= 1; e += 2) {
                    if (v == 0) {
                        bar(BOX, e * .2 * k, .25 * k, z - .5 * k, e * .75 * k, .8 * k, z + .1 * k, .13 * k, FANG_BONE);
                        bar(BOX, e * .75 * k, .8 * k, z + .1 * k, e * .9 * k, 1.1 * k, z + .9 * k, .11 * k, FANG_BONE);
                        for (int q = 0; q < (low ? 1 : 3); q++) part(FANG, e * (.45 + .2 * q) * k, (.5 + .25 * q) * k, z - (.25 - .4 * q) * k, e * .3, .35, 1, 0, .8 * k, .8 * k, .7 * k, FANG_BONE);
                    } else if (v == 1) part(HOOK, e * .45 * k, .25 * k, z, e * .25, .1, 1, e > 0 ? .5 : Math.PI - .5, .8 * k, .7 * k, .8 * k, FANG_BONE);
                    else part(FANG, e * .34 * k, -.25 * k, z + .1 * k, e * .4, .7, .8, 0, .7 * k, .7 * k, .5 * k, FANG_BONE);
                    part(QUILL, e * .36 * k, .2 * k, z - .6 * k, e, .4, -.2, 0, 1.1 * k, .5 * k, .5 * k, st.hard);
                }
                for (int j = 0; j < (low ? 3 : 8); j++) puff((j % 2 == 0 ? .35 : -.35) * k, -.7 + .2 * hash(j, 3), z - .8 * k - j * .33, (.7 - .05 * j) * k, Math.PI / 2, j);
                hit(0, 0, len, land, 1.5 * s);
            }
            case "turtle" -> {
                // A spinning shell: domed plates over a flat rim, skimming ahead.
                double z = .5 + (len - .5) * go, turn = age * .9, k = s * left;
                part(ORB, 0, -.35, z, 0, 1, 0, turn, .8 * k, .8 * k, .5 * k, st.hard);
                part(RING, 0, -.4, z, 0, 1, 0, turn, .9 * k, .9 * k, 2.2 * k, st.accent);
                for (int i = 0; i < (low ? 4 : n); i++) {
                    double a = turn + i * TAU / n;
                    plate(PLATE, Math.sin(a) * .55 * k, -.3, z + Math.cos(a) * .55 * k, a, -.7, .55 * k, .55 * k, .5 * k, st.accent);
                    if (v == 1) part(FANG, Math.sin(a) * .9 * k, -.4, z + Math.cos(a) * .9 * k, Math.sin(a) + Math.cos(a), 0, Math.cos(a) - Math.sin(a), 0, .7 * k, .7 * k, .6 * k, FANG_BONE);
                    puff(Math.sin(a) * 1.1 * k, -.45, z + Math.cos(a) * 1.1 * k, .5 * k, a, i);
                }
                hit(0, 0, len, land, 1.5 * s);
            }
            case "gaze" -> {
                // One great eye opens in front of the mage and stares a beam of rings at the foe.
                double open = Math.min(1, u * 5) * left, k = .75 * s;
                for (int e = -1; e <= 1; e += 2) part(THIN_CRES, 0, e * .1 * k, .8, 0, 0, 1, e > 0 ? Math.PI / 2 : -Math.PI / 2, 1.0 * k, k, (.25 + .75 * open) * k, st.hard);
                part(ORB, 0, 0, .8, 0, 0, 1, 0, .5 * k * open, .5 * k * open, .3 * k, FANG_BONE);
                part(ORB, 0, 0, .8 + .22 * k, 0, 0, 1, 0, .28 * k * open, .28 * k * open, .16 * k, st.accent);
                part(GEM, 0, 0, .8 + .34 * k, 0, 0, 1, 0, .08 * k, .24 * k * open, .08 * k, SHADE);
                int m = low ? 3 : n;
                for (int i = 0; i < m; i++) {
                    double t = (i / (double) m + u * 1.8) % 1, z = 1.2 + (len - 1.2) * t, rr = (.15 + .55 * t) * s * left * Math.min(1, u * 4);
                    if (z > len * u * 2.6) continue;
                    part(v == 1 ? STAR4 : RING, 0, 0, z, 0, 0, 1, age * .2, rr, rr, v == 1 ? .1 : s, mat(i));
                    puff(Math.cos(i * 2.4 + age * .2) * rr, Math.sin(i * 2.4 + age * .2) * rr, z, .4 * s * left, 0, i);
                }
                hit(0, 0, len, (u - .4) / .6, 1.3 * s);
            }
            case "mound" -> {
                // Something tunnels under the ground: clods and dust thrown up in a line, then a burst at the end.
                double z = .8 + (len - .8) * go;
                for (int i = 0; i < (low ? 5 : 10); i++) {
                    double zz = z - i * .42, h = Math.sin(Math.PI * Math.min(1, .25 + i * .1)) * .5 * s;
                    if (zz < .4) break;
                    part(GEM, (hash(i, 61) - .5) * .5, -1.35 + h * .5, zz, hash(i, 62) - .5, 1, hash(i, 63) - .5, 0, .3 * s * left, .3 * s * left, .28 * s * left, mat(i));
                    if (i % 2 == 0) puff((hash(i, 64) - .5) * .8, -1.2 + h, zz, .55 * s * left, 0, i);
                }
                if (u > .55) for (int i = 0; i < n; i++) {
                    double a = i * TAU / n, d = land * 1.2 * s;
                    part(v == 1 ? FANG : GEM, Math.cos(a) * d, -1.2 + Math.sin(Math.PI * land) * 1.2, len + Math.sin(a) * d * .7, Math.cos(a), 1, Math.sin(a), 0, .4 * s * left, .4 * s * left, .4 * s * left, mat(i));
                }
                splash(0, -1.3, len, land, 1.6 * s, 9);
            }
            case "shield" -> shield(n, s, Math.min(1, age / 4) * Math.min(1, (1 - u) * 6 + .02));
            default -> { }
        }
    }

    /** A guard in front of the caster: overlapping plates of the element in a curved row. */
    private static void shield(int n, double s, double k) {
        for (int i = 0; i < n; i++) {
            double t = i / (double) (n - 1) - .5, a = t * 1.7, h = (2.5 - 1.3 * Math.abs(t)) * s * k;
            plate(PLATE, Math.sin(a) * 1.7 * s, -1.2, Math.cos(a) * 1.2 * s - 1.0 * s, a, -.08, .95 * s, h, 1.0 * s, i % 2 == 0 ? st.hard : st.accent);
            if (!low || i % 2 == 0) puff(Math.sin(a) * 1.75 * s, -1.0 + ((i * .37 + age * .04) % 1) * h, Math.cos(a) * 1.25 * s - .9 * s, .5 * s * k, 0, i);
        }
    }

    /** v 3 of the fist: a beast's round, clenched hand on a thick forearm, not a block. */
    private static void beastFist(double x, double y, double z, double s, int i) {
        if (s < .05) return;
        part(ROD, x, y, z - .15 * s, 0, .05, -1, 0, .3 * s, .3 * s, .8 * s, st.accent);
        part(ORB, x, y, z + .05 * s, 0, 0, 1, 0, .52 * s, .46 * s, .42 * s, st.hard);
        for (int k = 0; k < 4; k++) {
            double off = (k - 1.5) * .23 * s, back = Math.abs(k - 1.5) * .06 * s;
            part(ORB, x + off, y + .14 * s, z + .34 * s - back, 0, 0, 1, 0, .15 * s, .17 * s, .17 * s, st.accent);
            part(ORB, x + off, y - .12 * s, z + .32 * s - back, 0, 0, 1, 0, .13 * s, .14 * s, .14 * s, st.hard);
        }
        part(ORB, x + .3 * s, y - .28 * s, z + .2 * s, -.6, 0, 1, 0, .15 * s, .13 * s, .25 * s, st.accent);
        puff(x, y + .3 * s, z - .3 * s, .7 * s, 0, i);
    }

    /** A blocky dragon fist: palm, four knuckles and a thumb. */
    private static void knuckles(double x, double y, double z, double s, double yaw, int i) {
        if (s < .05) return;
        double c = Math.cos(yaw), q = -Math.sin(yaw);
        part(BOX, x - q * .25 * s, y, z - c * .25 * s, q, 0, c, 0, .78 * s, .68 * s, .6 * s, st.hard);
        for (int k = 0; k < 4; k++) {
            double off = (k - 1.5) * .2 * s;
            part(BOX, x + c * off + q * .12 * s, y + .12 * s, z - q * off + c * .12 * s, q, 0, c, 0, .18 * s, .3 * s, .3 * s, st.accent);
        }
        part(BOX, x + q * .1 * s, y - .24 * s, z + c * .08 * s, q, 0, c, 0, .5 * s, .18 * s, .26 * s, st.accent);
        puff(x, y + .3 * s, z - .2 * s, .85 * s, 0, i);
    }

    /** A blocky after-image of the mage mid-stride. */
    private static void silhouette(double x, double z, double k, int i, int v) {
        Material m = i % 2 == 0 ? st.hard : st.accent;
        part(BOX, x, .05, z, 0, 0, 1, 0, .42 * k, .42 * k, .42 * k, m);
        part(BOX, x, -.5, z - .05, 0, -.2, 1, 0, .48 * k, .66 * k, .26 * k, m);
        part(BOX, x - .34, -.42, z + .2, 0, -.4, 1, 0, .18 * k, .18 * k, .62 * k, m);
        part(BOX, x + .34, -.42, z - .15, 0, .5, 1, 0, .18 * k, .18 * k, .62 * k, m);
        part(BOX, x - .13, -1.15, z + .15, 0, 1, -.35, 0, .2 * k, .2 * k, .68 * k, m);
        part(BOX, x + .13, -1.15, z - .2, 0, 1, .45, 0, .2 * k, .2 * k, .68 * k, m);
        for (int j = 0; j < (low ? 1 : 3); j++) puff(x + (j - 1) * .25, -.9 + j * .5, z - .35, .5 * k, Math.PI / 2, j + v);
    }

    // ---- Ground motions: y = 0 is the floor ----

    private static void ground(Look look, double u, double r, double hold) {
        int n = low ? Math.min(look.count(), Math.max(3, look.count() / 2)) : look.count(), v = look.variant();
        double s = look.scale(), left = slayer ? 1 : Math.min(1, (1 - u) * 4), in = Math.min(1, u * 4);
        switch (look.kind()) {
            case "swift" -> {
                // Speed at the feet: arcs of the element curling behind the runner (v 1: springs up in rings, v 2: little wings).
                for (int i = 0; i < n; i++) {
                    double t = (age * .09 + i / (double) n) % 1, side = i % 2 == 0 ? .32 : -.32, k = s * hold * (1 - t);
                    if (v == 1) part(RING, 0, .1 + t * 1.0, 0, 0, 1, 0, 0, (.35 + .5 * t) * s * hold, (.35 + .5 * t) * s * hold, 1.2 * k, mat(i));
                    else part(THIN_CRES, side, .25, -.3 - 1.3 * t, side * .4, .2, -1, 1.57, .55 * k, .8 * k, .7 * k, mat(i));
                    puff(side * 1.2, .15 + .2 * t, -.2 - 1.5 * t * (v == 1 ? .3 : 1), .5 * k, Math.PI / 2, i);
                }
                if (v == 2) for (int e = -1; e <= 1; e += 2) for (int q = 0; q < (low ? 1 : 3); q++)
                    part(QUILL, e * .25, .25 + q * .06, -.1, e, .6 + .3 * Math.sin(age * .8) - q * .3, -.6, 0, 1.0 * s * hold, .4 * s, .7 * s * hold, mat(q));
            }
            case "mirage" -> {
                // Copies of the mage standing in a ring, each fading in and out in turn.
                for (int i = 0; i < n; i++) {
                    double a = i * TAU / n + age * .06, k = hold * (.55 + .45 * Math.sin(age * .25 + i * 1.7)) * Math.min(1, s), d = (v == 1 ? .75 : .5) * Math.max(1.3, r * .75);
                    if (k < .15) continue;
                    double x = Math.cos(a) * d, z = Math.sin(a) * d;
                    Material m = mat(i);
                    part(BOX, x, 1.55 * k, z, 0, 0, 1, 0, .42 * k, .42 * k, .42 * k, m);
                    part(BOX, x, 1.0 * k, z, 0, 0, 1, 0, .48 * k, .66 * k, .26 * k, m);
                    for (int e = -1; e <= 1; e += 2) {
                        part(BOX, x + e * .33 * k, 1.05 * k, z, 0, 1, .25 * e, 0, .17 * k, .17 * k, .6 * k, m);
                        part(BOX, x + e * .13 * k, .35 * k, z, 0, 1, -.2 * e, 0, .2 * k, .2 * k, .66 * k, m);
                        if (v == 1) part(FANG, x + e * .14 * k, 1.75 * k, z, e * .2, 1, 0, 0, .7 * k, .7 * k, .4 * k, mat(i + 1)); // ears
                    }
                    puff(x, .3 + ((age * .05 + i * .4) % 1) * 1.6, z, .6 * k, 0, i);
                }
            }
            case "foam" -> {
                // Bubbles (v 1: motes of light) welling up round the mage or the spot.
                for (int i = 0; i < n; i++) {
                    double t = (age * .035 + hash(i, 71)) % 1, a = i * 2.399 + age * .03, d = r * (.35 + .6 * hash(i, 72)), k = s * hold * (.16 + .2 * hash(i, 73)) * Math.min(1, (1 - t) * 5) * Math.min(1, t * 6 + .2);
                    part(v == 1 ? GEM : ORB, Math.cos(a) * d, t * 2.4, Math.sin(a) * d, 0, 1, 0, age * .1, k, k, k, mat(i));
                    if (v == 0) part(RING, Math.cos(a) * d, t * 2.4, Math.sin(a) * d, Math.sin(a), .4, Math.cos(a), 0, k * 1.25, k * 1.25, k, mat(i + 1));
                    else puff(Math.cos(a) * d, t * 2.4 + .1, Math.sin(a) * d, k * 2.4, 0, i);
                }
            }
            case "statue" -> {
                // Slabs close round the mage's body like a statue's skin, with folded wings (v 1: gravestones).
                for (int i = 0; i < n; i++) {
                    double a = i * TAU / n + .3, d = .75 * s;
                    if (v == 1) {
                        part(BOX, Math.sin(a) * d * 1.4, .65 * s * hold, Math.cos(a) * d * 1.4, Math.sin(a), 0, Math.cos(a), 0, .62 * s, 1.3 * s * hold, .2 * s, mat(i));
                        part(BOX, Math.sin(a) * d * 1.4, 1.4 * s * hold, Math.cos(a) * d * 1.4, Math.sin(a), 0, Math.cos(a), 0, .4 * s, .25 * s, .2 * s, mat(i));
                    } else for (int q = 0; q < 2; q++)
                        part(BOX, Math.sin(a + q * .4) * d, (.45 + q * .85) * s * hold, Math.cos(a + q * .4) * d, Math.sin(a + q * .4), .15, Math.cos(a + q * .4), 0, .6 * s, .75 * s * hold, .2 * s, mat(i + q));
                    puff(Math.sin(a) * d * 1.5, .15, Math.cos(a) * d * 1.5, .5 * s * hold, 0, i);
                }
                if (v == 0) for (int e = -1; e <= 1; e += 2) for (int q = 0; q < 3; q++)
                    part(QUILL, e * .35, 1.4, -.5, e * (.5 + .3 * q), .8 - .5 * q, -.6, 0, 2.2 * s, .9 * s, 1.3 * s * hold, st.accent);
            }
            case "rain" -> {
                for (int i = 0; i < n; i++) {
                    double t = (u * 2.6 + hash(i, 21)) % 1, a = i * 2.399, d = r * Math.sqrt((i + .5) / n) * .95, x = Math.cos(a) * d, z = Math.sin(a) * d;
                    double y = 6.2 * (1 - t), k = s * left;
                    if (u * 2.6 + hash(i, 21) < .35) continue;
                    if (y > .35) {
                        switch (v) {
                            case 1 -> part(SPIKE, x, y, z, .1, -1, .05, i, 1.4 * k, 1.4 * k, 1.5 * k, mat(i));
                            case 2 -> part(QUILL, x, y, z, .15, -1, .1, age * .3 + i, 1.8 * k, .6 * k, 1.2 * k, mat(i));
                            case 3 -> part(GEM, x, y, z, 0, 1, 0, 0, .2 * k, .2 * k, .42 * k, mat(i));
                            case 4 -> bolt(x * .7, 6, z * .7, x, .1, z, .13 * k, i, mat(i));
                            case 5 -> part(i % 3 == 0 ? BOX : i % 3 == 1 ? LINK : FANG, x, y, z, Math.sin(age * .3 + i), Math.cos(age * .3 + i), .3, age * .4, .45 * k, .45 * k, .6 * k, mat(i));
                            default -> part(GEM, x, y, z, 0, 0, 1, age, .22 * k, .22 * k, .22 * k, st.accent);
                        }
                        if (v != 4) { puff(x, y + .45, z, .5 * k, 0, i); if (!low && v == 0) puff(x, y + .85, z, .36 * k, 0, i + 1); }
                    }
                    if (y < 1.2) puff(x, .25, z, .6 * k, 0, i);
                }
                for (int i = 0; i < (low ? 3 : 7); i++) { // the cloud it falls out of
                    double a = i * TAU / 7 + age * .04;
                    puff(Math.cos(a) * r * .55, 6.3 + .2 * Math.sin(age * .1 + i), Math.sin(a) * r * .55, 1.3 * s * Math.min(1, u * 5) * left, 0, 0);
                }
            }
            case "pillar" -> {
                double h = (v == 2 ? 6 : 4.5) * Math.min(1, u * 3), w = r * .28 * left;
                part(SPIKE, 0, h * .5, 0, 0, 1, 0, age * .15, w * 5, w * 5, h * 1.1, st.accent);
                for (int i = 0; i < (low ? 5 : 12); i++) { // blades of the element shooting up round the core
                    double a = i * 2.399 + age * .25, t = (i * .29 + age * .06) % 1;
                    part(QUILL, Math.cos(a) * w * 1.1, t * h * .7 + .4, Math.sin(a) * w * 1.1, Math.cos(a) * .22, 1, Math.sin(a) * .22, a,
                            w * 4.2 * (1 - .5 * t), w * 2.2, h * .42 * left, mat(i));
                }
                for (int i = 0; i < (low ? 5 : 12); i++) {
                    double t = i / 12.0, a = i * 1.9 - age * .5;
                    puff(Math.cos(a) * w * 1.6, t * h, Math.sin(a) * w * 1.6, (1.15 - .4 * t) * r * .32 * left, 0, i);
                }
                if (v == 1) for (int i = 0; i < 4; i++) bolt(Math.cos(i * 1.57) * .4, h, Math.sin(i * 1.57) * .4, Math.cos(i * 1.57 + u) * r * .8, .1, Math.sin(i * 1.57 + u) * r * .8, .12 * left, i, st.accent);
                if (v == 2) for (int i = 0; i < (low ? 2 : 4); i++) part(RING, 0, ((i * .25 + age * .03) % 1) * h, 0, 0, 1, 0, 0, w * 1.7, w * 1.7, 1.5 * left, st.accent);
                splash(0, 0, 0, u, r, 12);
            }
            case "tornado" -> {
                double h = 3.6 * s * in;
                for (int i = 0; i < n; i++) {
                    double t = i / (double) n, a = i * 2.2 - age * .75, rr = (.25 + .95 * t) * r * .62;
                    puff(Math.cos(a) * rr, t * h, Math.sin(a) * rr, (.75 + .85 * t) * s * left, a, i);
                }
                int bands = low ? 3 : slayer ? 7 : 12; // without particles the bands have to close the funnel
                for (int i = 0; i < bands; i++) {
                    double t = (i + .5) / bands, rr = (.3 + .95 * t) * r * .66;
                    part(v == 1 || !slayer ? CRES : THIN_CRES, 0, t * h, 0, Math.sin(-age * .7 + i * 1.7), 0, Math.cos(-age * .7 + i * 1.7), .12, rr * left, 1.3 * s, rr * left, mat(i));
                }
                if (v == 1) for (int i = 0; i < (low ? 3 : 7); i++) { // ice caught in the wind
                    double a = i * 1.3 - age * .6, t = (i + .5) / 7;
                    part(SPIKE, Math.cos(a) * (.4 + t) * r * .7, t * h, Math.sin(a) * (.4 + t) * r * .7, -Math.sin(a), .2, Math.cos(a), 0, 1.1 * left, 1.1 * left, .9 * left, st.accent);
                }
                if (v == 2) for (int i = 0; i < 4; i++) part(QUILL, Math.cos(i * 1.6 + age * .2) * r * .6, .4 + i * .5 + u, Math.sin(i * 1.6 + age * .2) * r * .6, .3, 1, 0, age * .2, 1.2 * left, .4, .8 * left, st.accent);
            }
            case "ring" -> {
                for (int k = 0; k < look.count(); k++) {
                    double t = Math.clamp(u * 1.6 - k * .22, 0, 1);
                    if (t <= 0 || t >= 1) continue;
                    double rr = r * (.2 + .85 * t), y = .3 + (v == 1 ? k * .5 : v == 2 ? .8 * Math.sin(Math.PI * t) : 0);
                    int m = low ? 6 : 12;
                    for (int i = 0; i < m; i++) {
                        double a = i * TAU / m + k * .3 + age * .1;
                        if (i % 3 == 0) part(v == 1 ? QUILL : SPIKE, Math.cos(a) * rr, y - .2, Math.sin(a) * rr, Math.cos(a), v == 1 ? .2 : .8, Math.sin(a), 0, 1.4 * s * (1 - t), 1.4 * s * (1 - t), 1.1 * s, mat(i));
                        else puff(Math.cos(a) * rr, y, Math.sin(a) * rr, .75 * s * (1.1 - .6 * t), a, i);
                    }
                    if (v != 0) part(RING, 0, y, 0, 0, 1, 0, 0, rr, rr, 1.1 * s, k % 2 == 0 ? st.hard : st.accent);
                }
            }
            case "nova" -> {
                double k = Math.min(1, u * 2.2);
                part(v == 1 ? ORB : GEM, 0, 1, 0, 0, 1, 0, age * .2, .5 * s * left * (1.4 - k), .5 * s * left * (1.4 - k), .5 * s * left * (1.4 - k), st.accent);
                for (int i = 0; i < n; i++) {
                    double a = i * 2.399, e = -.1 + 1.1 * ((i * .618) % 1), c = Math.cos(e), d = r * (.2 + .7 * k);
                    double x = Math.cos(a) * c, y = Math.sin(e), z = Math.sin(a) * c;
                    part(SPIKE, x * d, 1 + y * d, z * d, x, y, z, 0, 1.6 * s * left, 1.6 * s * left, 1.7 * s * left, mat(i));
                    puff(x * d * .65, 1 + y * d * .65, z * d * .65, .7 * s * left, a, i);
                }
                if (v == 1) for (int i = 0; i < 2; i++) part(RING, 0, 1, 0, i == 0 ? 0 : .4, 1, i == 0 ? 0 : .3, 0, r * (.4 + .6 * k), r * (.4 + .6 * k), 1.2 * left, i == 0 ? st.hard : st.accent);
            }
            case "bloom" -> {
                double open = .15 + 1.15 * Math.min(1, u * 1.8);
                for (int layer = 0; layer < (low ? 1 : 2); layer++) for (int i = 0; i < n; i++) {
                    double a = (i + layer * .5) * TAU / n, o = open * (layer == 0 ? 1 : .6), l = r * (layer == 0 ? .95 : .7) * in * left;
                    part(QUILL, Math.cos(a) * .25, .15, Math.sin(a) * .25, Math.cos(a) * Math.sin(o), Math.cos(o), Math.sin(a) * Math.sin(o), 0, 3.0 * s * left, 1.2 * s, l, layer == 0 ? st.hard : st.accent);
                    if (layer == 0) puff(Math.cos(a) * Math.sin(o) * l * .8, .2 + Math.cos(o) * l * .8, Math.sin(a) * Math.sin(o) * l * .8, .65 * s * left, 0, i);
                }
                part(GEM, 0, .5, 0, 0, 1, 0, age * .2, .35 * s * left, .35 * s * left, .5 * s * left, st.accent);
            }
            case "runes" -> {
                // Letters of a spell standing in the air: 0 a ring of them, 1 winding upward, 2 a wall in front.
                for (int i = 0; i < n; i++) {
                    char c = (char) ('a' + (int) (hash(i, look.id().hashCode() & 63) * 25.9));
                    double t = (age * .02 + i / (double) n) % 1, a = v == 2 ? (n == 1 ? 0 : (i / (n - 1.0) - .5) * 2.2) : age * .08 + i * TAU / n, rr = v == 2 ? 1.3 : 1.1;
                    double x = Math.sin(a) * rr, z = Math.cos(a) * rr, y = v == 1 ? .2 + 2.1 * t : 1.1 + .25 * Math.sin(i * 1.9 + age * .1), k = .72 * s * hold * (v == 1 ? .4 + 2.4 * t * (1 - t) : 1);
                    letter(c, x, y, z, k, mat(i));
                    puff(x * 1.1, y - .1, z * 1.1 - .05, .55 * k, 0, i);
                }
                if (v != 1) part(RING, 0, .12, 0, 0, 1, 0, age * .05, 1.35 * s * hold, 1.35 * s * hold, .9 * s, st.hard);
            }
            case "array" -> {
                // Magic circles over an area: 0 stacked in the air above it, 1 one great circle that bursts upward, 2 a dome of them.
                for (int i = 0; i < n; i++) {
                    double on = Math.clamp(u * 7 - i * .5, 0, 1) * left, spin = age * (i % 2 == 0 ? .1 : -.1), k = v == 1 ? r * (.35 + .65 * (i + 1.0) / n) * on : v == 2 ? .75 * s * on : r * (1 - .13 * i) * on;
                    double a = i * TAU / n + age * .04, x = v == 2 ? Math.cos(a) * r * .75 : 0, z = v == 2 ? Math.sin(a) * r * .75 : 0, y = v == 0 ? .3 + i * .75 : v == 1 ? .15 + 1.5 * u * i / n : 1.1;
                    part(RING, x, y, z, v == 2 ? x : 0, v == 2 ? .15 : 1, v == 2 ? z : 0, spin, k, k, 1.1 * s, mat(i));
                    part(i % 2 == 0 ? STAR6 : STAR4, x, y, z, v == 2 ? x : 0, v == 2 ? .15 : 1, v == 2 ? z : 0, -spin, .7 * k, .7 * k, .06, mat(i + 1));
                    for (int j = 0; j < (low ? 2 : 4); j++) {
                        double b = spin * 2 + j * TAU / 4;
                        puff(x + (v == 2 ? 0 : Math.cos(b) * k), y + (v == 2 ? (j - 1.5) * .35 : .15 + (v == 1 ? 1.2 * u : 0)), z + (v == 2 ? 0 : Math.sin(b) * k), .5 * s * on, 0, i + j);
                    }
                }
                if (v == 1) splash(0, .2, 0, u, r * .9, 8);
            }
            case "totems" -> {
                // Totem dolls keeping watch: 0 circling the body, 1 stacked into poles, 2 a tight ring facing in.
                for (int i = 0; i < n; i++) {
                    double a = age * (v == 1 ? .03 : .11) + (v == 1 ? i / 3 : i) * TAU / (v == 1 ? Math.max(1, (n + 2) / 3) : n), rr = v == 2 ? .85 : 1.15, x = Math.cos(a) * rr, z = Math.sin(a) * rr;
                    double y = v == 1 ? .35 + (i % 3) * .62 * s : 1.05 + .2 * Math.sin(age * .2 + i * 1.7);
                    doll(x, y, z, v == 2 ? -x : x, v == 2 ? -z : z, .85 * s * hold, i);
                    puff(x * 1.05, y - .45 * s, z * 1.05, .4 * s * hold, 0, i);
                }
            }
            case "deck" -> {
                // Cards round the mage: 0 standing guard, 1 climbing in a spiral, 2 folded into a little house.
                for (int i = 0; i < n; i++) {
                    double a = age * .1 + i * TAU / n, k = .85 * s * hold, t = (age * .02 + i / (double) n) % 1;
                    double rr = v == 1 ? 1.15 - .35 * t : v == 2 ? .8 : 1.1, x = Math.cos(a) * rr, z = Math.sin(a) * rr, y = v == 1 ? .1 + 2.2 * t : v == 2 ? (i % 2 == 0 ? .6 : 1.5) : 1.0 + .18 * Math.sin(age * .15 + i * 2);
                    card(x, y, z, x, v == 2 ? .45 : 0, z, 0, (v == 2 ? 1.35 : 1) * k * (v == 1 ? Math.min(1, 4 * t * (1 - t) + .3) : 1), i);
                    puff(x * 1.08, y - .45 * k, z * 1.08, .4 * k, 0, i);
                }
            }
            case "deal" -> {
                // Cards over an area: 0 dealt outward from the middle, 1 raining down, 2 blown up in a whirl.
                for (int i = 0; i < n; i++) {
                    double a = i * 2.399, t = (u * (v == 1 ? 2.2 : 1.3) + (v == 1 ? hash(i, 63) : 0)) % 1, k = .8 * s * left;
                    if (v == 0) t = Math.min(1, u * 1.8);
                    double d = v == 0 ? r * (.2 + .8 * t) : v == 1 ? r * Math.sqrt((i + .5) / n) : r * (.35 + .5 * u) , turn = v == 2 ? age * .35 : 0;
                    if (v == 0) a = i * TAU / n + .5 * t;
                    double x = Math.cos(a + turn) * d, z = Math.sin(a + turn) * d, y = v == 1 ? 5.5 * (1 - t) + .15 : v == 0 ? .5 + .9 * Math.sin(Math.PI * t) : .3 + 3 * ((i / (double) n + u) % 1);
                    card(x, y, z, .5 * Math.sin(age * .5 + i), v == 2 ? .2 : 1, .5 * Math.cos(age * .5 + i), age * .5 + i, k, i);
                    puff(x * (v == 0 ? .85 : 1), y + (v == 1 ? .5 : -.1), z * (v == 0 ? .85 : 1), .55 * k, 0, i);
                    if (v == 1 && y < 1.2) puff(x, .25, z, .7 * k, 0, i + 1);
                }
                if (v != 1) splash(0, 0, 0, u, r * .8, 6);
            }
            case "stars" -> {
                // Stars over an area: 0 falling, 1 thrown out in a ring, 2 closing in from all round, 3 one great meteor.
                if (v == 3) {
                    double t = Math.min(1, u * 2.6), y = 7 * (1 - t) + .5, x = 1.6 * (1 - t), k = s * (t < 1 ? 1 : left);
                    part(GEM, x, y, 0, .2, 1, .1, age * .25, 1.1 * k, 1.1 * k, 1.1 * k, st.hard);
                    part(STAR6, x, y, 0, 0, 0, 1, age * .2, 1.5 * k, 1.5 * k, .3 * k, st.accent);
                    for (int i = 0; i < (low ? 6 : n); i++) {
                        double q = i / (double) n, a = i * 2.399 + age * .3, w = (.9 - .5 * q) * k;
                        puff(x + Math.cos(a) * w + 1.1 * q, y + .3 + 3.4 * q * (t < 1 ? 1 : .3), Math.sin(a) * w, (1.1 - .6 * q) * k, 0, i);
                    }
                    if (t >= 1) splash(0, .2, 0, (u - .38) * 1.6, r, 10);
                    break;
                }
                for (int i = 0; i < n; i++) {
                    double t = v == 0 ? (u * 2 + hash(i, 73)) % 1 : Math.min(1, u * 1.6), a = v == 0 ? i * 2.399 : i * TAU / n + .3 * t, k = s * left;
                    double d = v == 0 ? r * Math.sqrt((i + .5) / n) : v == 1 ? r * (.15 + .85 * t) : r * (1 - .85 * t), y = v == 0 ? 5.8 * (1 - t) + .2 : .9 + .4 * Math.sin(Math.PI * t + i);
                    double x = Math.cos(a) * d + (v == 0 ? 1.2 * (1 - t) : 0), z = Math.sin(a) * d;
                    part(STAR4, x, y, z, 0, v == 0 ? .3 : 1, v == 0 ? 1 : .2, age * .4 + i, .5 * k, .5 * k, .18 * k, mat(i));
                    for (int j = 1; j <= (low ? 1 : 2); j++)
                        puff(x + (v == 0 ? .1 * j : -Math.cos(a) * .3 * j * (v == 1 ? 1 : -1)), y + (v == 0 ? .42 * j : 0), z - (v == 0 ? 0 : Math.sin(a) * .3 * j * (v == 1 ? 1 : -1)), (.55 - .12 * j) * k, 0, i + j);
                    if (v == 0 && y < 1.2) puff(x, .25, z, .6 * k, 0, i);
                }
                if (v != 0) part(STAR6, 0, 1, 0, 0, 0, 1, age * .2, .7 * s * left * in, .7 * s * left * in, .22 * s * left, st.accent);
            }
            case "sign" -> {
                // Star signs held round the mage: 0 a constellation wheel overhead, 1 stars linked round the body,
                // 2 a clock face behind, 3 a pair of scales, 4 a moon and its stars, 5 a compass.
                if (v == 0 || v == 1) {
                    for (int i = 0; i < n; i++) {
                        double a = age * .05 + i * TAU / n, b = age * .05 + (i + 1) * TAU / n, ra = (v == 0 ? 1.0 + .4 * hash(i, 74) : 1.1) * s * hold, rb = (v == 0 ? 1.0 + .4 * hash((i + 1) % n, 74) : 1.1) * s * hold;
                        double ya = v == 0 ? 2.5 : 1 + .55 * Math.sin(i * 2.2), yb = v == 0 ? 2.5 : 1 + .55 * Math.sin((i + 1) % n * 2.2), x = Math.cos(a) * ra, z = Math.sin(a) * ra;
                        bar(BOX, x, ya, z, Math.cos(b) * rb, yb, Math.sin(b) * rb, .05 * s, st.accent);
                        part(STAR4, x, ya, z, v == 0 ? 0 : x, v == 0 ? 1 : 0, v == 0 ? .01 : z, age * .1 + i, .38 * s * hold, .38 * s * hold, .14 * s, mat(i));
                        puff(x, ya - .1, z, .42 * s * hold, 0, i);
                    }
                } else if (v == 2 || v == 5) {
                    double k = 1.15 * s * hold, zz = -.75;
                    part(RING, 0, 1.3, zz, 0, 0, 1, 0, k, k, 2.0 * s, st.hard);
                    for (int i = 0; i < n; i++) {
                        double a = i * TAU / n;
                        part(v == 5 ? SPIKE : BOX, Math.sin(a) * .84 * k, 1.3 + Math.cos(a) * .84 * k, zz, Math.sin(a), Math.cos(a), 0, 0, v == 5 ? .7 * k : .09 * k, v == 5 ? .5 * k : .09 * k, (i % 3 == 0 ? .28 : .16) * k, i % 3 == 0 ? st.accent : st.hard);
                        if (i % 2 == 0) puff(Math.sin(a) * 1.15 * k, 1.3 + Math.cos(a) * 1.15 * k, zz, .36 * k, 0, i);
                    }
                    double big = v == 5 ? .5 * Math.sin(age * .25) : age * .06, small = v == 5 ? big + Math.PI : age * .45;
                    part(SPIKE, 0, 1.3, zz + .1, Math.sin(big), Math.cos(big), 0, 0, 1.0 * k, .7 * k, .52 * k, st.accent);
                    part(SPIKE, 0, 1.3, zz + .1, Math.sin(small), Math.cos(small), 0, 0, .7 * k, .6 * k, (v == 5 ? .5 : .74) * k, st.hard);
                } else if (v == 3) {
                    double k = s * hold, tip = .22 * Math.sin(age * .18);
                    bar(ROD, 0, 2.0, 0, 0, 2.8, 0, .1 * k, st.accent);
                    bar(ROD, -1.1 * k, 2.7 - tip, 0, 1.1 * k, 2.7 + tip, 0, .1 * k, st.hard);
                    for (int e = -1; e <= 1; e += 2) {
                        double y = 2.7 + e * tip;
                        for (int j = -1; j <= 1; j += 2) bar(BOX, e * 1.1 * k, y, 0, e * 1.1 * k + j * .35 * k, y - .75, 0, .035 * k, st.accent);
                        part(ORB, e * 1.1 * k, y - .85, 0, 0, 1, 0, 0, .46 * k, .46 * k, .13 * k, st.hard);
                        for (int j = 0; j < (low ? 1 : 3); j++) puff(e * 1.1 * k + (j - 1) * .22, y - .65, 0, .42 * k, 0, j);
                    }
                } else {
                    double k = s * hold, y = 2.7 + .08 * Math.sin(age * .15);
                    part(CRES, 0, y, 0, 1, .4, 0, 1.57, .62 * k, 1.0 * k, .62 * k, st.hard);
                    for (int i = 0; i < n; i++) {
                        double a = age * .07 + i * TAU / n, x = Math.cos(a) * 1.0 * k, z = Math.sin(a) * 1.0 * k;
                        part(STAR4, x, y - .35 + .2 * Math.sin(i * 2), z, 0, 0, 1, age * .2 + i, .24 * k, .24 * k, .1 * k, st.accent);
                        puff(x, y - .5 + .2 * Math.sin(i * 2), z, .38 * k, 0, i);
                    }
                }
            }
            case "orbit" -> {
                for (int i = 0; i < n; i++) {
                    double a = age * .12 + i * TAU / n, x = Math.cos(a) * 1.05, z = Math.sin(a) * 1.05, y = 1.0 + .15 * Math.sin(age * .15 + i * 2), k = s * hold;
                    double yaw = Math.atan2(x, z);
                    if (v == 3) { // blades standing guard
                        part(BLADE, x, y - .6 * k, z, 0, 1, 0, -yaw, 2.2 * k, 1.8 * k, 1.5 * k, mat(i));
                        part(BOX, x, y - .6 * k, z, 0, 1, 0, -yaw, .5 * k, .14 * k, .12 * k, st.accent);
                    } else plate(PLATE, x, y - .4 * k, z, yaw, .1, .85 * k, .95 * k, .8 * k, mat(i));
                    puff(x * 1.05, y - .5 * k, z * 1.05, .4 * k, 0, i);
                }
            }
            case "wall" -> {
                for (int i = 0; i < n; i++) {
                    double t = n == 1 ? 0 : i / (double) (n - 1) - .5, a = t * 2.4, x = Math.sin(a) * 1.35, z = Math.cos(a) * 1.35, h = (1.9 - .6 * Math.abs(t) * 2) * s * hold;
                    if (v == 0) {
                        for (int j = 0; j < (low ? 2 : 3); j++) puff(x, .25 + ((j * .33 + age * .05 + i * .17) % 1) * h * 1.1, z, .62 * s * hold, 0, i + j);
                        part(SPIKE, x, -.05, z, x * .1, 1, z * .1, 0, 1.6 * s, 1.6 * s, h * .95, mat(i));
                    } else {
                        plate(v == 1 ? PLATE : BOX, x, v == 1 ? 0 : h * .42, z, a, 0, (v == 1 ? .8 : .55) * s, v == 1 ? h * 1.15 : h * .84, (v == 1 ? .9 : .2) * s, mat(i));
                        if (v == 2) for (int j = 0; j < (low ? 1 : 3); j++) part(FANG, x * 1.08, h * (.2 + .3 * j), z * 1.08, x, .1, z, 0, 1.2 * s, 1.2 * s, .75 * s * hold, st.accent);
                        else puff(x, .2, z, .5 * s * hold, 0, i);
                    }
                }
            }
            case "mantle" -> {
                // A cloak of the element hanging from the shoulders and streaming behind.
                for (int i = 0; i < n; i++) {
                    double t = n == 1 ? 0 : i / (double) (n - 1) - .5;
                    for (int j = 0; j < (low ? 2 : 3); j++) {
                        double w = j / 3.0, sway = Math.sin(age * .2 + i + j) * .08;
                        puff(t * (.9 + w * .7) * s + sway, 1.35 - w * 1.15, -.32 - w * .4, (.42 + .16 * w) * s * hold, 0, i + j);
                    }
                    if (v == 1 || !low) part(QUILL, t * 1.0 * s, 1.35, -.3, t * .5, -1, -.35 - .1 * Math.sin(age * .2 + i), 0, 1.8 * s * hold, .5, 1.35 * s * hold, mat(i));
                }
                for (int e = -1; e <= 1; e += 2) {
                    part(GEM, e * .42, 1.42, -.05, 0, 1, 0, 0, .2 * s * hold, .2 * s * hold, .16 * s * hold, st.accent);
                    if (v == 1) part(FANG, e * .5, 1.5, -.05, e, .8, -.2, 0, 1.1 * s * hold, 1.1 * s * hold, .55 * s * hold, st.hard);
                }
            }
            case "shell" -> {
                // Overlapping scales closed round the mage; they breathe open and shut.
                for (int row = 0; row < (low ? 1 : 2); row++) for (int i = 0; i < n; i++) {
                    double a = (i + row * .5) * TAU / n + (v == 1 ? 0 : age * .03), x = Math.sin(a), z = Math.cos(a), br = 1.0 + .05 * Math.sin(age * .2 + i);
                    plate(PLATE, x * br * (1 - row * .18), .1 + row * .85, z * br * (1 - row * .18), a, -.12 - row * .3, .85 * s * hold, 1.05 * s * hold, .8 * s * hold, mat(i + row));
                    if ((i + row) % 2 == 0) puff(x * 1.12, .3 + row * .8, z * 1.12, .42 * s * hold, 0, i);
                    if (v == 1 && row == 0) part(FANG, x * 1.08, .75, z * 1.08, x, .15, z, 0, .9 * s * hold, .9 * s * hold, .45 * s * hold, st.accent);
                }
            }
            case "eclipse" -> {
                // A dark sun swells overhead with a burning rim, then its light falls outward.
                double k = Math.sin(Math.PI * Math.min(1, u * 1.15 + .05)), y = 2.6;
                part(ORB, 0, y, 0, 0, 1, 0, 0, .95 * s * k, .95 * s * k, .95 * s * k, v == 0 ? st.hard : st == DARK ? SHADE : st.hard);
                part(RING, 0, y, 0, .25, .3, 1, 0, 1.25 * s * k, 1.25 * s * k, 2.2 * s * k, st.accent);
                for (int i = 0; i < n; i++) {
                    double a = i * TAU / n + age * .08, d = r * Math.min(1, u * 1.3), fall = Math.clamp(u * 2 - .4, 0, 1);
                    puff(Math.cos(a) * 1.2 * s * k, y + Math.sin(a) * 1.2 * s * k, 0, .7 * s * k, a, i);
                    puff(Math.cos(a) * d, y * (1 - fall) + .2, Math.sin(a) * d, .75 * s * left, 0, i + 1);
                    if (v == 1 && i % 2 == 0) part(SPIKE, Math.cos(a) * d * .8, y * (1 - fall) + .3, Math.sin(a) * d * .8, Math.cos(a), -.8, Math.sin(a), 0, 1.3 * left, 1.3 * left, 1.2 * left, st.accent);
                }
            }
            case "cage" -> {
                double rr = .85 * s, h = 2.3 * hold;
                for (int i = 0; i < n; i++) {
                    double a = i * TAU / n, x = Math.cos(a) * rr, z = Math.sin(a) * rr;
                    if (v == 2) bolt(x, 0, z, x * .35, h, z * .35, .1 * hold, i, mat(i));
                    else if (v == 1) part(SPIKE, x * 2.0, .3 + (i % 3) * .55, z * 2.0, -x, .05, -z, 0, 1.2 * hold, 1.2 * hold, 1.5 * hold, mat(i)); // needles all pointing in
                    else {
                        bar(ROD, x, 0, z, x * (v == 3 ? 1.1 : 1), h * .75, z * (v == 3 ? 1.1 : 1), .15 * hold, mat(i));
                        part(FANG, x, h * .72, z, -x * .8, 1, -z * .8, 0, .9 * hold, .9 * hold, .8 * hold, mat(i));
                    }
                    if (i % 2 == 0) puff(x, .25 + ((i * .3 + age * .04) % 1) * h * .6, z, .45 * hold, 0, i);
                }
                if (v == 0 || v == 2) part(RING, 0, h * .72, 0, 0, 1, 0, 0, rr * (v == 2 ? .55 : 1), rr * (v == 2 ? .55 : 1), 1.3 * hold, st.accent);
                if (v == 3) for (int i = 0; i < 4; i++) puff(Math.cos(i * 1.6) * .5, .1, Math.sin(i * 1.6) * .5, .9 * hold, 0, 0);
            }
            case "coil" -> {
                if (v == 2) { // chains staked into the floor all round
                    for (int k = 0; k < (low ? 2 : 4); k++) {
                        double a = k * TAU / 4 + .6, c = Math.cos(a), q = Math.sin(a);
                        for (int i = 0; i < 5; i++) {
                            double t = i / 5.0;
                            part(LINK, c * (2.0 - 1.5 * t) * hold, .15 + 1.1 * t, q * (2.0 - 1.5 * t) * hold, i % 2 == 0 ? q : 0, i % 2 == 0 ? .2 : 1, i % 2 == 0 ? -c : 0, 0, .17 * hold, .17 * hold, .4 * hold, i % 2 == 0 ? st.hard : st.accent);
                        }
                        part(SPIKE, c * 2.2, .6 * hold, q * 2.2, 0, -1, 0, 0, 1.6 * hold, 1.6 * hold, .9 * hold, st.hard);
                    }
                }
                double h = 1.7 * hold;
                for (int i = 0; i < n; i++) {
                    double t = i / (double) n, a = t * TAU * 2.2 + (st.hard == Materials.IRON ? 0 : age * .12), rr = .68 * s;
                    double x = Math.cos(a) * rr, z = Math.sin(a) * rr, y = .15 + t * h;
                    if (st.hard == Materials.IRON) part(LINK, x, y, z, i % 2 == 0 ? x : 0, i % 2 == 0 ? 0 : 1, i % 2 == 0 ? z : 0, 0, .18 * hold, .18 * hold, .42 * hold, mat(i));
                    else {
                        part(ORB, x, y, z, -z, .25, x, 0, .19 * s * hold, .19 * s * hold, .34 * s * hold, mat(i));
                        if (i % 3 == 0) puff(x * 1.1, y, z * 1.1, .4 * hold, 0, i);
                    }
                }
                if (st.hard != Materials.IRON) { // the coil ends in a biting head
                    double a = TAU * 2.2 + age * .12, x = Math.cos(a) * .68 * s, z = Math.sin(a) * .68 * s;
                    part(GEM, x, .25 + h, z, -z, 0, x, 0, .28 * hold, .22 * hold, .4 * hold, st.hard);
                    for (int e = -1; e <= 1; e += 2) part(FANG, x, .15 + h, z, -x * .8 - z * .3 * e, -.6, -z * .8 + x * .3 * e, 0, .5 * hold, .5 * hold, .35 * hold, FANG_BONE);
                }
                if (v == 1) for (int e = -1; e <= 1; e += 2) part(BOX, e * (1.05 - .25 * hold), 1.0, 0, 1, 0, 0, 0, .8 * hold, 1.0 * hold, .3 * hold, st.accent); // the vise plates
            }
            case "whirl" -> {
                for (int i = 0; i < n; i++) {
                    double a = -age * .8 - i * TAU / n, rr = r * (.35 + .5 * Math.min(1, u * 1.6)) * left;
                    part(v == 1 ? CRES : THIN_CRES, 0, .7 + .25 * i, 0, Math.sin(a), 0, Math.cos(a), .15 * (i % 2 == 0 ? 1 : -1), rr, 2.0 * s, rr, mat(i));
                    for (int j = 0; j < (low ? 2 : 4); j++) {
                        double b = a + .5 + j * .3;
                        puff(Math.sin(b) * rr, .7 + .25 * i, Math.cos(b) * rr, (.75 - .12 * j) * s * left, 0, i + j);
                    }
                    if (v == 1) for (int j = 0; j < (low ? 2 : 5); j++) { // the tail behind the blade
                        double b = a + 1.3 + j * .28, d = rr * (.95 - .14 * j);
                        part(ORB, Math.sin(b) * d, .7 + .25 * i, Math.cos(b) * d, Math.cos(b), 0, -Math.sin(b), 0, (.2 + .05 * j) * s * left, (.2 + .05 * j) * s * left, .4 * s * left, mat(j));
                    }
                }
                splash(0, 0, 0, u, r * .8, 8);
            }
            case "halo" -> {
                double k = Math.min(1, u * 3) * left, y = 2.35;
                part(RING, 0, y, 0, 0, 1, 0, 0, .8 * s * k, .8 * s * k, 2.0 * k, st.accent);
                for (int i = 0; i < n; i++) {
                    double a = i * TAU / n + age * .06, d = .8 * s + (r - .8) * Math.clamp(u * 1.8 - .5, 0, 1), y2 = y - 1.8 * Math.clamp(u * 1.8 - .5, 0, 1);
                    part(FANG, Math.cos(a) * d, y2, Math.sin(a) * d, Math.cos(a), -.5, Math.sin(a), 0, 1.3 * k, 1.3 * k, 1.1 * s * k, st.hard);
                    puff(Math.cos(a) * d * .9, y2, Math.sin(a) * d * .9, .55 * s * k, 0, i);
                }
            }
            case "crown" -> {
                // Points of the element ringed over the head; the storm crown (v 1) grows and comes down as a blast.
                double k = v == 1 ? Math.min(1, u * 4) * left : hold, y = v == 1 ? 2.4 - 1.9 * Math.clamp(u * 2 - .7, 0, 1) : 2.05, rr = v == 1 ? .8 + (r - .8) * Math.clamp(u * 2 - .7, 0, 1) : .55 * s;
                part(RING, 0, y, 0, 0, 1, 0, 0, rr, rr, 1.4 * k, st.accent);
                for (int i = 0; i < n; i++) {
                    double a = i * TAU / n + age * .05, x = Math.cos(a) * rr, z = Math.sin(a) * rr;
                    part(QUILL, x, y, z, x * .25 / rr, 1, z * .25 / rr, 0, (v == 1 ? 1.8 : 1.1) * k, .9 * k, (i % 2 == 0 ? .75 : .5) * (v == 1 ? 1.8 : 1) * k, st.hard);
                    if (v == 1 || i % 2 == 0) puff(x, y + .1, z, (v == 1 ? .7 : .32) * k, 0, i);
                }
                if (v == 0) for (int i = 0; i < 4; i++) puff(Math.cos(i * 1.57 - age * .1) * .8, .3 + ((i * .25 + age * .03) % 1) * 1.6, Math.sin(i * 1.57 - age * .1) * .8, .3 * k, 0, i);
            }
            case "heal" -> {
                // Soft feathers circling up: 0 a double spiral, 1 with chimes, 2 with a ring of wind underfoot.
                for (int i = 0; i < n; i++) {
                    double t = (i / (double) n + age * .03) % 1, a = t * TAU * 1.2 + (i % 2) * Math.PI + age * .05, rr = .95 - .25 * t, k = s * hold * Math.sin(Math.PI * t);
                    part(QUILL, Math.cos(a) * rr, .1 + t * 2.1, Math.sin(a) * rr, -Math.sin(a), .9, Math.cos(a), age * .1, 1.5 * k, .5 * k, .8 * k, mat(i));
                    puff(Math.cos(a + .5) * rr, .05 + t * 2.0, Math.sin(a + .5) * rr, .36 * k, 0, i);
                }
                if (v == 1) for (int i = 0; i < 3; i++) {
                    double a = i * TAU / 3 - age * .06, k = s * hold;
                    part(SPIKE, Math.cos(a) * .9, 1.75, Math.sin(a) * .9, Math.sin(age * .3 + i) * .2, 1, 0, 0, 1.5 * k, 1.5 * k, .4 * k, st.accent);
                    part(GEM, Math.cos(a) * .9, 1.62, Math.sin(a) * .9, 0, 1, 0, 0, .07 * k, .07 * k, .07 * k, st.hard);
                }
                if (v == 2) for (int i = 0; i < 2; i++) part(THIN_CRES, 0, .15 + .2 * i, 0, Math.sin(age * .25 + i * Math.PI), 0, Math.cos(age * .25 + i * Math.PI), 0, 1.0 * hold, 1.2, 1.0 * hold, st.hard);
            }
            case "galaxy" -> {
                // Two arms of stars turning round the mage; the healing one (v 1) stays small and close.
                boolean healing = v == 1;
                double k = healing ? hold : in * left, rr = healing ? 1.2 : r;
                for (int i = 0; i < n; i++) {
                    double t = (i / 2 + .5) / (n / 2.0), a = t * 3.6 + (i % 2) * Math.PI - age * (healing ? .08 : .22), d = rr * t, y = .5 + (healing ? .5 : .9) * (1 - t);
                    part(STAR4, Math.cos(a) * d, y, Math.sin(a) * d, 0, 1, .4, age * .1 + i, (.3 - .1 * t) * s * k, (.3 - .1 * t) * s * k, .1 * k, mat(i));
                    puff(Math.cos(a - .25) * d, y, Math.sin(a - .25) * d, (.35 + .35 * t) * s * k, a, i);
                }
                part(GEM, 0, healing ? 2.2 : 1.6, 0, 0, 1, 0, age * .1, .22 * s * k, .22 * s * k, .3 * s * k, st.accent);
            }
            case "cloud" -> {
                for (int i = 0; i < n; i++) {
                    double a = i * 2.399 + age * .02, d = r * Math.sqrt((i + .5) / n) * Math.min(1, .3 + u * 1.6);
                    puff(Math.cos(a) * d, .5 + .7 * hash(i, 31) + .4 * u, Math.sin(a) * d, (1.0 + .7 * hash(i, 32)) * s * in * left, 0, i);
                }
                if (v == 1) for (int k = -1; k <= 1; k += 2) for (int i = 0; i < (low ? 4 : 8); i++) { // two serpents rising out of it
                    double t = i / 8.0, a = t * 5 + age * .2 + (k > 0 ? Math.PI : 0), h = 2.8 * Math.min(1, u * 2);
                    part(ORB, Math.cos(a) * r * .35, .2 + t * h, Math.sin(a) * r * .35, -Math.sin(a), .5, Math.cos(a), 0, (.24 - .08 * t) * left, (.24 - .08 * t) * left, .36 * left, k > 0 ? st.hard : st.accent);
                }
            }
            case "wingburst" -> {
                double beat = Math.sin(Math.min(1, u * 1.5) * Math.PI * .5);
                for (int side = -1; side <= 1; side += 2) for (int i = 0; i < n; i++) {
                    double t = i / (double) n, a = -.9 + 2.1 * t - (v == 1 ? age * .12 * side : 0), l = r * (.95 - .25 * t) * in * left, up = .75 - 1.1 * beat + .4 * t;
                    part(QUILL, side * .3, 1.3 - .3 * t, -.2, side * Math.cos(a), up, -Math.sin(a), 0, 2.4 * s * left, .9 * s, l, mat(i));
                    puff(side * (.3 + Math.cos(a) * l * .85), 1.3 + up * l * .75, -.2 - Math.sin(a) * l * .85, .7 * s * left, side, i);
                }
                splash(0, 0, 0, u, r, 10);
            }
            case "tesla" -> {
                // Arcs jumping between points held round the mage.
                for (int i = 0; i < n; i++) {
                    double a = i * TAU / n + age * .05, b = (i + 1) * TAU / n + age * .05, y = .55 + (i % 2) * .85, y2 = .55 + ((i + 1) % 2) * .85;
                    part(GEM, Math.cos(a), y, Math.sin(a), 0, 1, 0, age * .3, .16 * hold, .16 * hold, .22 * hold, st.hard);
                    bolt(Math.cos(a), y, Math.sin(a), Math.cos(b), y2, Math.sin(b), .05 * hold, i, st.accent);
                    if (i % 2 == 0) puff(Math.cos(a), y, Math.sin(a), .4 * hold, a, i);
                }
            }
            case "spokes" -> {
                for (int i = 0; i < n; i++) {
                    double a = i * TAU / n + .3 * (int) (age / 4), d = r * Math.min(1, u * 2.5);
                    bolt(0, .5, 0, Math.cos(a) * d, .2, Math.sin(a) * d, .15 * left, i, mat(i));
                    part(SPIKE, Math.cos(a) * d, 0, Math.sin(a) * d, .1, 1, 0, 0, 1.3 * left, 1.3 * left, 1.3 * left, st.accent);
                    puff(Math.cos(a) * d, .35, Math.sin(a) * d, .8 * left, 0, i);
                }
                part(GEM, 0, .8, 0, 0, 1, 0, age * .4, .35 * left, .35 * left, .5 * left, st.hard);
            }
            case "drop" -> {
                // Something heavy falling on the spot: 0 an anvil, 1 a stacked totem pole, 2 a heap of dolls.
                double w = Math.min(1, u * 3.2), y = 4.5 * (1 - w * w) + .1, k = s * left;
                if (v == 1) for (int i = 0; i < n; i++) doll(0, y + (.45 + .8 * i) * k, 0, i % 2 == 0 ? .3 : -.3, 1, 1.9 * k, i);
                else if (v == 2) for (int i = 0; i < n; i++) {
                    double q = Math.clamp(u * 3.2 - .12 * i, 0, 1), a = i * 2.399, d = i == n - 1 ? 0 : r * .16 * Math.sqrt(i + 1);
                    if (q > 0) doll(Math.cos(a) * d, 4.5 * (1 - q * q) + (.35 + (i * 2 / n) * .7) * k, Math.sin(a) * d, Math.cos(a + 1), Math.sin(a + 1), 1.4 * k, i);
                } else {
                    part(BOX, 0, y + 1.15 * k, 0, 0, 0, 1, 0, 1.0 * k, .5 * k, 2.0 * k, st.hard);
                    part(FANG, 0, y + 1.15 * k, .9 * k, 0, 0, 1, 0, 1.8 * k, 1.1 * k, 1.2 * k, st.hard);
                    part(BOX, 0, y + .7 * k, 0, 0, 0, 1, 0, .6 * k, .5 * k, 1.0 * k, st.accent);
                    part(BOX, 0, y + .25 * k, 0, 0, 0, 1, 0, 1.2 * k, .4 * k, 1.6 * k, st.hard);
                }
                double g = (u - .3) / .7;
                splash(0, 0, 0, g, r, 12);
                if (g > 0) for (int i = 0; i < (low ? 4 : 9); i++) {
                    double a = i * TAU / 9, d = r * (.35 + .5 * g);
                    part(SPIKE, Math.cos(a) * d, .1 + 1.2 * Math.sin(Math.PI * g), Math.sin(a) * d, Math.cos(a), .8 - g, Math.sin(a), age, 1.3 * (1 - g), 1.3 * (1 - g), 1.0 * (1 - g), mat(i));
                }
            }
            case "volley" -> {
                // A great bow of ice, then a fan of arrows over the whole front half.
                double draw = Math.min(1, u * 4), go = Math.clamp(u * 1.7 - .3, 0, 1);
                part(CRES, 0, 1.3, .9, 0, 0, 1, Math.PI / 2, 1.5 * draw * left, 1.0 * left, 1.1 * draw * left, st.accent);
                for (int i = 0; i < n; i++) {
                    double t = n == 1 ? 0 : i / (double) (n - 1) - .5, a = t * TAU * .8, d = .8 + (r - .4) * go;
                    part(SPIKE, Math.sin(a) * d, 1.3 - .7 * go, Math.cos(a) * d, Math.sin(a), -.15, Math.cos(a), 0, 1.4 * left, 1.4 * left, 1.7 * draw * left, st.hard);
                    puff(Math.sin(a) * (d - .4), 1.3 - .7 * go, Math.cos(a) * (d - .4), .5 * left, Math.PI / 2, i);
                }
            }
            case "maw" -> {
                // A mouth without stars opens in the floor: a ring of fangs folds in over the area.
                double shut = Math.clamp(u * 2 - .5, 0, 1);
                for (int i = 0; i < n; i++) {
                    double a = i * TAU / n, d = r * (.95 - .15 * shut), o = .5 - 1.35 * shut;
                    part(FANG, Math.cos(a) * d, -.1, Math.sin(a) * d, Math.cos(a) * Math.sin(o), Math.cos(o), Math.sin(a) * Math.sin(o), 0, 2.8 * s * left, 2.8 * s * left, 2.6 * s * in * left, i % 2 == 0 ? FANG_BONE : st.hard);
                    puff(Math.cos(a) * d * .8, .2, Math.sin(a) * d * .8, 1.0 * s * left, 0, i);
                    if (!low) puff(Math.cos(a + .3) * d * .4, .1 + shut, Math.sin(a + .3) * d * .4, .9 * s * left, 0, i);
                }
            }
            case "sash" -> {
                // One long ribbon winding round and up the body.
                for (int i = 0; i < n * 2; i++) {
                    double t = i / (n * 2.0), a = t * TAU * 1.6 + age * .12, rr = .8 + .2 * Math.sin(t * 6 + age * .1);
                    part(BOX, Math.cos(a) * rr, .2 + t * 1.8, Math.sin(a) * rr, -Math.sin(a), .3, Math.cos(a), .3, .06 * hold, .3 * s * hold, .34 * hold, i % 4 < 2 ? st.hard : st.accent);
                    if (i % 4 == 0) puff(Math.cos(a) * rr, .3 + t * 1.8, Math.sin(a) * rr, .34 * hold, 0, i);
                }
            }
            case "palm" -> {
                // A hand of wind as wide as the area presses down on it.
                double y = 3.6 * (1 - Math.min(1, u * 2.4)) + .55, k = r * .55 * left;
                part(BOX, 0, y, 0, 0, 0, 1, 0, 1.1 * k, .35 * k, 1.1 * k, st.hard);
                for (int i = 0; i < 4; i++) part(BOX, (i - 1.5) * .29 * k, y, .95 * k, (i - 1.5) * .08, -.12, 1, 0, .24 * k, .28 * k, (i == 0 || i == 3 ? .7 : .9) * k, i % 2 == 0 ? st.accent : st.hard);
                part(BOX, -.75 * k, y, .1 * k, -.8, -.1, .6, 0, .26 * k, .28 * k, .7 * k, st.accent);
                for (int i = 0; i < n; i++) puff(Math.cos(i * TAU / n) * k, y + .5, Math.sin(i * TAU / n) * k, .8 * s * left, 0, i);
                splash(0, 0, 0, (u - .4) / .6, r, 12);
            }
            case "kite" -> {
                double bob = Math.sin(age * .12) * .1, k = s * hold;
                part(STAR4, 0, 1.2 + bob, 1.15, 0, .1, 1, 0, .95 * k, 1.25 * k, .1 * k, st.hard);
                bar(ROD, 0, .1 + bob, 1.1, 0, 2.3 + bob, 1.1, .07 * k, st.accent);
                bar(ROD, -.85 * k, 1.35 + bob, 1.1, .85 * k, 1.35 + bob, 1.1, .07 * k, st.accent);
                for (int i = 0; i < n + 2; i++) { // the tail of bows
                    double t = (i + 1) / (n + 2.0), x = Math.sin(age * .2 + t * 4) * .35;
                    part(GEM, x, .15 - .0 + bob - t * .1, 1.1 - t * 1.6, 1, 0, 0, 0, .1 * k, .1 * k, .24 * k, mat(i));
                    if (i % 2 == 0) puff(x, 1.2 + (t - .5) * 1.6, 1.25, .4 * k, 0, i);
                }
            }
            case "grip" -> {
                // A clawed hand of the element comes up out of the floor and closes round the target (v 1: two hands).
                for (int h = 0; h < (v == 1 ? 2 : 1); h++) {
                    double base = h * Math.PI, close = hold;
                    int fingers = v == 1 ? 3 : 5;
                    for (int i = 0; i < fingers; i++) {
                        double a = base + (v == 1 ? (i - 1) * .55 : i * TAU / 5), c = Math.cos(a), q = Math.sin(a), rr = .95 * s;
                        bar(BOX, c * rr, 0, q * rr, c * rr * 1.1, .95 * s * close, q * rr * 1.1, .26 * s * close, st.hard);
                        bar(BOX, c * rr * 1.1, .95 * s * close, q * rr * 1.1, c * rr * (1.1 - .4 * close), 1.6 * s * close, q * rr * (1.1 - .4 * close), .22 * s * close, st.hard);
                        part(FANG, c * rr * (1.1 - .4 * close), 1.6 * s * close, q * rr * (1.1 - .4 * close), -c, -.35, -q, 0, .9 * s * close, .9 * s * close, .6 * s * close, st.accent);
                        puff(c * rr * 1.1, .3 + ((i * .3 + age * .05) % 1) * .9, q * rr * 1.1, .5 * s * close, 0, i);
                    }
                }
            }
            default -> { }
        }
    }
}
