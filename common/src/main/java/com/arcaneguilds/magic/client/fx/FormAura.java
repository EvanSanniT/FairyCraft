package com.arcaneguilds.magic.client.fx;

import java.util.HashMap;
import java.util.Map;

import com.arcaneguilds.magic.client.fx.ElementFeel.Feel;
import com.arcaneguilds.magic.client.fx.MoveShapes.Frame;
import com.arcaneguilds.magic.kit.SlayerLookTable.Look;

/**
 * What a transformation brings with it (Evan, Dec 22 2026: forms and transformations need "a feel for what they are").
 * The bodies themselves are {@link SoulShapes} and {@link FullFormShapes}; this draws the creature's world round them: a
 * hellhound burns, a dolphin swims in running water, a snow ape breathes frost, a rhino shakes the ground. The same line
 * also gives each one its own Take Over burst, so changing into a hawk doesn't look like changing into a crocodile.
 */
public final class FormAura {
    private FormAura() {}

    private static final double TAU = Math.PI * 2;

    /** @param style the stuff its burst is made of, {@code feel} its loose bits, {@code burst} a {@link SpellMotions} floor motion */
    record Life(String slug, String style, Feel feel, int tint, String burst, int count, double scale, int variant) {}

    /** Creature, stuff, loose bits, colour, burst motion, count, size, variant. */
    private static final String TABLE = """
            sitri         ember    fire       E0502A bloom     8 1.0 0
            halphas       gloom    lightning  6A4FB0 wingburst 7 1.2 0
            alegria       feather  poison     E870B0 bloom     9 1.0 0
            gorgon        stone    poison     7FA05A coil     18 1.2 0
            imp           ember    fire       C04A3A nova      9 0.7 0
            gargoyle      stone    earth      8A8A92 wingburst 6 1.2 0
            hellhound     ember    fire       E06A2A pillar    1 0.8 0
            shade         gloom    dark       4A3A6A mantle    6 1.4 0
            goblin        bone     leaves     6A9A4A ring      2 0.8 0
            gremlin       brass    metal      5878A8 nova     10 0.7 0
            wisp          feather  souls      88C8E8 bloom     7 0.9 0
            ghoul         bone     souls      9DB89D maw       9 0.4 0
            kobold        stone    earth      B06A4A ring      2 0.8 0
            banshee       feather  souls      A8B8E0 mantle    7 1.6 1
            mephit        ember    fire       D85830 wingburst 5 1.0 0
            sprite        feather  stars      9A5AC0 bloom     9 0.8 0
            weretiger     fur      fur        E8A040 whirl     4 1.1 0
            vulcan        ice      ice        D8F0FF ring      2 1.1 0
            forest_vulcan stone    leaves     6A9A4A ring      2 1.0 0
            wyvern        scale    leaves     4A8A6A wingburst 6 1.4 0
            boar          stone    earth      8A5A3A ring      2 1.0 0
            wolf          fur      fur        9A9AA8 whirl     3 1.1 0
            gorilla       stone    earth      5A5A5A ring      2 1.2 0
            rhino         stone    earth      8A8A90 ring      2 1.2 0
            badger        stone    earth      6A625A ring      2 0.8 0
            hyena         fur      fur        A88A58 whirl     3 1.0 0
            goat          stone    ice        C8C0B4 ring      2 1.1 0
            jackal        fur      sand       C89858 whirl     3 1.0 0
            sand_beast    stone    sand       D8B878 tornado  12 0.8 0
            lynx          fur      ice        C8B098 whirl     3 0.9 0
            bison         stone    earth      5A4230 ring      2 1.3 0
            croc          scale    water      4A7A48 maw      10 0.45 0
            griffin       feather  feathers   E8C060 wingburst 8 1.4 0
            fox           fur      leaves     E8804A whirl     3 1.0 0
            owl           feather  feathers   A88A6A wingburst 7 1.2 0
            dolphin       water    water      3F9FE8 coil     16 1.3 0
            squirrel      fur      leaves     B07A4A whirl     3 0.8 0
            frog          water    water      58B878 bloom     8 0.8 0
            bat           gloom    dark       4A3A5A wingburst 5 1.2 0
            turtle        shell    water      4A8A5A shell     6 1.0 0
            fish          water    water      58B0E0 coil     16 1.1 0
            pig           stone    earth      B08070 ring      2 0.7 0
            crab          shell    water      D85840 shell     5 0.9 1
            duck          feather  water      E8D860 wingburst 5 0.9 0
            snake         scale    leaves     589858 coil     20 1.2 0
            hawk          feather  feathers   A07A54 wingburst 8 1.3 0
            otter         water    water      5AA0D8 coil     14 1.0 0
            deer          bone     leaves     8FB060 bloom     8 1.0 0
            cat           fur      fur        E8A878 whirl     3 0.9 0
            penguin       ice      ice        BFE8FF nova     10 0.8 0
            bird          feather  feathers   F5C7C1 wingburst 7 1.2 0
            harpy         feather  feathers   C86AA0 wingburst 8 1.4 0
            satan         gloom    dark       8A3FB8 pillar    1 0.9 0
            darkness      gloom    runes      8E44AD mantle    7 1.7 1
            astral        bone     stars      BFD9FF bloom     9 1.0 0
            beast         fur      earth      D9A066 ring      2 1.1 0
            lizardman     scale    leaves     8FAE55 whirl     3 1.0 0
            iron_bull     iron     metal      A7A9B8 ring      2 1.0 0
            """;

    static final Map<String, Life> LIVES = new HashMap<>();

    static {
        for (String line : TABLE.strip().split("\n")) {
            String[] p = line.trim().split("\\s+");
            LIVES.put(p[0], new Life(p[0], p[1], Feel.valueOf(p[2].toUpperCase(java.util.Locale.ROOT)), Integer.parseInt(p[3], 16),
                    p[4], Integer.parseInt(p[5]), Double.parseDouble(p[6]), Integer.parseInt(p[7])));
        }
    }

    /** The creature behind a form's look id, or null for forms that aren't one. */
    static Life of(String preset) {
        if (preset == null) return null;
        if (SoulShapes.is(preset)) return LIVES.get(SoulShapes.slug(preset));
        return switch (preset.substring(preset.indexOf(':') + 1)) {
            case "animal_soul_cat" -> LIVES.get("cat");
            case "animal_soul_penguin" -> LIVES.get("penguin");
            case "animal_soul_bird" -> LIVES.get("bird");
            case "harpy" -> LIVES.get("harpy");
            case "satan_soul", "satan_soul_full" -> LIVES.get("satan");
            case "dark_ecriture_darkness" -> LIVES.get("darkness");
            case "astral_body" -> LIVES.get("astral");
            case "beast_soul" -> LIVES.get("beast");
            case "lizardman", "beast_soul_lizardman" -> LIVES.get("lizardman");
            case "beast_arm", "beast_arm_iron_bull", "beast_takeover" -> LIVES.get("iron_bull");
            default -> null;
        };
    }

    private static final FxPose SPOT = new FxPose();
    private static final double[] P = new double[3];

    private static void spot(Frame f, double x, double y, double z, double reach) {
        f.at(x, y, z, P);
        SPOT.origin(P[0], P[1], P[2]).scale(1);
        ElementFeel.spot(SPOT, 0, reach);
    }

    /**
     * The creature's element round a transformed mage, every frame they wear the form.
     *
     * @param f feet at the origin, Z the way the body faces, in the camera's own space
     * @param partial true for a partial form: only the changed arm and head carry it, so half as much
     */
    public static void draw(FxTarget out, Frame f, String preset, double age, double moving, boolean partial, boolean low) {
        Life life = of(preset);
        if (life == null) return;
        Feel feel = life.feel;
        double in = Math.min(1, age / 10);
        int tint = life.tint;
        // The burst uses the stuff the creature is made of; round the body it is always its element.
        SpellMotions.begin(out, f, "arcaneguilds:" + (feel == Feel.WATER ? "water" : "beast_soul"), feel == Feel.WATER ? "water" : life.style, tint, age, low, feel == Feel.WATER);
        if (partial) spot(f, .45, 1.1, .1, .35);
        else {
            spot(f, .35, 1.2, -.1, .45);
            spot(f, -.35, 1.2, -.1, .45);
            spot(f, 0, .35, -.1, .55);
        }
        int n = low ? 2 : partial ? 3 : 6;
        switch (feel) {
            case FIRE -> { // it burns: small pixel flames off the shoulders and back, longer when it runs
                for (int i = 0; i < n + 2; i++) {
                    double t = (age / 17 + i * .37) % 1, side = i % 2 == 0 ? 1 : -1;
                    f.at(partial ? .42 : side * (.2 + .2 * hash(i, 501)), (partial ? .9 : .75) + .65 * hash(i, 502) + .5 * t, -.16 - .12 * hash(i, 503) - .8 * t * moving, P);
                    Step33Shapes.risingPuff(out, "fire", tint, i % 3 == 0, P[0], P[1], P[2], (.36 - .2 * t) * in, Math.PI, .95f);
                }
            }
            case DARK, SOULS, RUNES -> { // smoke pours off it and hangs behind
                for (int i = 0; i < n; i++) {
                    double t = (age / 30 + i / (double) n) % 1, a = i * 2.4 + age * .03;
                    f.at(Math.sin(a) * (.35 + .25 * t), 1.25 - 1.15 * t, -.3 - (.25 + 1.2 * moving) * t, P);
                    Step33Shapes.risingPuff(out, feel == Feel.SOULS ? "wind" : "dark", tint, i % 2 == 0, P[0], P[1], P[2], (.28 + .3 * t) * Math.sin(Math.PI * Math.min(1, t + .1)) * in, i, .7f);
                }
            }
            case WATER -> { // running water winds round it, and splashes at its feet
                if (!partial) SpellMotions.part(SpellMotions.RING, 0, .14 + .04 * Math.sin(age * .2), 0, .12 * Math.sin(age * .17), 1, .12 * Math.cos(age * .13), 0, .52 * in, .52 * in, 1, SpellMotions.hard());
                double a = age * .16, r = partial ? .3 : .62;
                SpellMotions.part(SpellMotions.THIN_CRES, (partial ? .42 : 0) + Math.sin(a) * r, partial ? 1.0 : .95, Math.cos(a) * r, Math.sin(a), .35, Math.cos(a), 0, r * in, 1, r * in, SpellMotions.accent());
            }
            case EARTH, SAND -> { // every step kicks the ground up; loose stones hang round a heavy beast
                for (int i = 0; i < n; i++) {
                    double t = (age / 15 + i / (double) n) % 1;
                    f.at((i % 2 == 0 ? .25 : -.25) * (1 + t), .08 + .3 * t, -.2 - 1.2 * t * moving, P);
                    double k = (.2 + .45 * t) * Math.sin(Math.PI * Math.min(1, t + .12)) * (.35 + .65 * moving) * in;
                    if (feel == Feel.SAND) ElementFeel.billow(out, Feel.CRAFT, tint, P[0], P[1], P[2], k * .7, age, i);
                    else ElementFeel.puff(out, Feel.EARTH, tint, P[0], P[1], P[2], k * 1.3, age, 3 * i);
                }
            }
            case ICE -> { // cold breath and frost sinking off the fur
                for (int i = 0; i < n; i++) {
                    double t = (age / 32 + i / (double) n) % 1;
                    if (i % 3 == 0) f.at(0, 1.55 - .1 * t, .35 + .5 * t, P);
                    else f.at((i % 2 == 0 ? .4 : -.4) * (1 + .4 * t), .7 - .55 * t, -.2 - .9 * t * moving, P);
                    ElementFeel.puff(out, Feel.ICE, tint, P[0], P[1], P[2], (.18 + .3 * t) * Math.sin(Math.PI * t) * in + .03, age, 3 * i);
                }
            }
            default -> {} // fur, leaves, feathers, sparks, stars and slime are all in the loose bits
        }
        ElementFeel.ambient(out, feel, tint, age, in * (partial ? .8 : 1), low);
    }

    private static double hash(int i, int salt) {
        return MoveShapes.hash(i, salt);
    }

    private static final Frame FLOOR = new Frame();
    private static final double[] UP = {0, 1, 0};

    /**
     * The Take Over itself: the creature breaking out round the mage. {@code fr} is the cast's frame at chest height.
     *
     * @return false when {@code preset} is no creature, so the caller keeps its own burst
     */
    public static boolean burst(FxTarget out, Frame fr, String preset, double age, double duration, boolean low) {
        Life life = of(preset);
        if (life == null) return false;
        double l = Math.hypot(fr.f[0], fr.f[2]);
        double fx = l < 1e-4 ? 0 : fr.f[0] / l, fz = l < 1e-4 ? 1 : fr.f[2] / l;
        FLOOR.set(fr.ox, fr.oy - .95, fr.oz, new double[] {-fz, 0, fx}, UP, new double[] {fx, 0, fz});
        boolean half = SoulShapes.is(preset) && SoulShapes.partial(preset);
        String school = life.style.equals("water") ? "arcaneguilds:water" : life.style.equals("ice") ? "arcaneguilds:ice_make" : "arcaneguilds:beast_soul";
        double k = half ? .7 : 1;
        SpellMotions.draw(out, FLOOR, new Look(preset, school, life.burst, life.count, life.scale * k, 0, life.variant, life.style),
                false, 2, 1.7 * k, age, duration, life.tint, low, false);
        // Its element thrown out of the body all at once.
        double u = Math.clamp(age / duration, 0, 1);
        int n = low ? 6 : 16;
        for (int i = 0; i < n; i++) {
            double a = i * 2.39996 + hash(i, 511), d = (.3 + (1.1 + .8 * hash(i, 512)) * Math.sqrt(u)) * k, y = .3 + 1.5 * hash(i, 513) + .5 * u - .7 * u * u;
            FLOOR.at(Math.cos(a) * d, y, Math.sin(a) * d, P);
            ElementFeel.bit(out, life.feel, life.tint, P[0], P[1], P[2], (.2 + .2 * hash(i, 514)) * Math.min(1, (1 - u) * 2.5), age * .15 + i, .95f, i);
        }
        return true;
    }

    /** The loose bits of a Slayer's own element round a held power-up, moving the way that element moves. */
    public static void powerUp(FxTarget out, String element, int tint, double x, double y, double z, double age, boolean low) {
        Feel feel = switch (element) {
            case "fire", "god_fire" -> Feel.FIRE;
            case "lightning", "god_lightning" -> Feel.LIGHTNING;
            case "iron" -> Feel.METAL;
            case "ice" -> Feel.ICE;
            case "poison" -> Feel.POISON;
            case "wind", "god_wind" -> Feel.WIND;
            case "white", "gold", "light" -> Feel.STARS;
            case "dark" -> Feel.DARK;
            default -> null;
        };
        if (feel == null) return;
        ElementFeel.begin();
        for (int i = 0; i < 3; i++) {
            SPOT.origin(x, y + .4 + .6 * i, z).scale(1);
            ElementFeel.spot(SPOT, 0, .75);
        }
        ElementFeel.ambient(out, feel, element.startsWith("god_") ? 0x6A3A8A : feel == Feel.STARS ? 0xFFE08A : tint, age, .85, low);
    }
}
