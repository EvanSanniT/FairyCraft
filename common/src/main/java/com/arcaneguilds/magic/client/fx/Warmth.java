package com.arcaneguilds.magic.client.fx;

/**
 * What makes a conjured thing feel like magic and not like a block set down (Evan, Dec 25 2026: "just being the warmth
 * back"): the bold ink line and the soft glow the drawn spells have, loose bits of its element round it (dust, snow,
 * sparks, playing card suits) and a trail behind it when it flies. Render thread only; allocates nothing a frame.
 */
public final class Warmth {
    private Warmth() {}

    private static final FxPose POSE = new FxPose();
    private static final FxMesh BALL = Primitives.sphere(1, 1);
    private static final int MOST = 12;
    private static ElementFeel.Feel feel = ElementFeel.Feel.NONE;
    private static int things;

    /** @param style the stuff the thing is made of ("ice", "stone", ...), or "" to go by the school */
    public static void begin(String school, String style) {
        feel = ElementFeel.of(school, style);
        things = 0;
        ElementFeel.begin();
    }

    /** One conjured thing at a camera-relative point, about {@code reach} blocks from its middle to its edge. Held things ({@code glows} false) stand on their grip. */
    public static void thing(FxTarget out, int tint, double x, double y, double z, double reach, float alpha, boolean glows) {
        if (things++ >= MOST) return;
        // Several spots over a large thing, so the loose bits come off all of it.
        for (int i = 0; i < (reach > 1.2 ? 3 : 1); i++) {
            double a = i * Math.PI * 2 / 3, r = reach > 1.2 ? reach * .5 : 0;
            POSE.origin(x + Math.cos(a) * r, y + (i == 2 ? r * .6 : 0), z + Math.sin(a) * r).aim(0, 0, 1).scale(1);
            ElementFeel.spot(POSE, 0, reach * .8);
        }
        if (!glows || Math.sqrt(x * x + y * y + z * z) < reach + .6) return; // never a wash of light over the mage's own view
        int glow = Materials.lighten(tint, .1f);
        POSE.origin(x, y, z).aim(0, 0, 1).scale(reach * 1.15);
        MeshFx.glow(BALL, POSE, Materials.argb(.06f * alpha, glow), out.glow());
        POSE.scale(reach * .85);
        MeshFx.glow(BALL, POSE, Materials.argb(.09f * alpha, glow), out.glow());
    }

    /** The trail of something flying along a direction. */
    public static void trail(FxTarget out, int tint, double x, double y, double z, double dx, double dy, double dz,
                             double size, double flown, double age, int seed, boolean low) {
        double l = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (l < 1e-6) return;
        int n = low ? 2 : 6;
        for (int i = 1; i <= n; i++) {
            double back = i * size * .42;
            if (back > flown) return;
            double wob = size * .22, px = x - dx / l * back + Math.sin(age * .6 + i * 2 + seed) * wob,
                    py = y - dy / l * back + Math.cos(age * .5 + i * 2 + seed) * wob, pz = z - dz / l * back + Math.cos(age * .7 + i + seed) * wob;
            double s = size * (.75 - .08 * i);
            if (ElementFeel.trails(feel)) ElementFeel.puff(out, feel, tint, px, py, pz, s, age, i + seed);
            else ElementFeel.bit(out, feel, tint, px, py, pz, Math.max(.16, s * .5), age * .15 + i, .9f - .1f * i, i + seed);
        }
    }

    /** Loose bits round everything named with {@link #thing}. {@code fade} runs 1 to 0 at the end. */
    public static void end(FxTarget out, int tint, double age, double fade, boolean low) {
        ElementFeel.ambient(out, feel, tint, age, fade, low);
    }

    public static boolean inked() {
        return MeshFx.outlines;
    }

    /** One corner of an ink shell, for a body drawn from boxes. */
    public static void ink(FxTarget out, float x, float y, float z) {
        out.ink().vertex(x, y, z, Materials.INK, Materials.Tile.WHITE.u(.5f), Materials.Tile.WHITE.v(.5f), MeshFx.FULL_BRIGHT);
    }
}
