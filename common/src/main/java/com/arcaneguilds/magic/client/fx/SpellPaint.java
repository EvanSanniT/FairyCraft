package com.arcaneguilds.magic.client.fx;

/**
 * The colours of a spell style. A spell is drawn in its school's colours; {@link #apply} moves each of them to the same
 * place in this palette: its white core to {@code light}, its full colours to {@code mid} and its shadows to
 * {@code dark}. Ink stays ink, so every shape reads as before.
 */
public record SpellPaint(int light, int mid, int dark) {
    /** Colours below this are ink. */
    private static final int INK = 44;

    public int apply(int argb) {
        int r = argb >> 16 & 255, g = argb >> 8 & 255, b = argb & 255;
        int top = Math.max(r, Math.max(g, b)), low = Math.min(r, Math.min(g, b));
        if (top < INK) return argb;
        float full = Math.min(1, (1 - low / (float) top) * 1.2f), v = top / 255f, dim = Math.min(1, v * 2);
        int rgb = 0;
        for (int shift = 16; shift >= 0; shift -= 8) {
            float l = light >> shift & 255, m = mid >> shift & 255, d = dark >> shift & 255;
            float body = l + (m - l) * full;
            rgb |= Math.clamp(Math.round((d + (body - d) * v) * dim), 0, 255) << shift;
        }
        return argb & 0xFF000000 | rgb;
    }

    /** Between two palettes. */
    public static SpellPaint mix(SpellPaint a, SpellPaint b, double t) {
        return new SpellPaint(mix(a.light, b.light, t), mix(a.mid, b.mid, t), mix(a.dark, b.dark, t));
    }

    static int mix(int a, int b, double t) {
        int out = 0;
        for (int shift = 16; shift >= 0; shift -= 8) {
            int x = a >> shift & 255, y = b >> shift & 255;
            out |= (int) Math.round(x + (y - x) * Math.clamp(t, 0, 1)) << shift;
        }
        return out;
    }
}
