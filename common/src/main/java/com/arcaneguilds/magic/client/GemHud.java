package com.arcaneguilds.magic.client;

import com.arcaneguilds.core.ArcaneGuilds;
import net.minecraft.Util;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

import java.util.Locale;

/** The gem balance on screen: a brass plaque with a cut gem in it, on top of the side box, for whoever ever had gems. */
public final class GemHud {
    private GemHud() {}

    private static final ResourceLocation GEM = ArcaneGuilds.id("textures/gui/gem_large.png");
    private static final int INK = 0xff16121f, BRASS = 0xffe0ac46, BRASS_LIGHT = 0xffffe39a, BRASS_DARK = 0xff8a5a24;
    private static final int H = 17, GAIN = 2500, COUNT = 700;
    /** The balance shown last, what it was before that, and when it changed. */
    private static long last = Long.MIN_VALUE, before;
    private static long changed = -100_000;

    static void draw(GuiGraphics g, Font f, int x, int bottom) {
        if (!ClientPayloads.state.contains("gems")) {
            last = Long.MIN_VALUE;
            return;
        }
        long gems = ClientPayloads.state.getLong("gems"), now = Util.getMillis();
        if (last == Long.MIN_VALUE) last = before = gems;
        if (gems != last) {
            before = last;
            last = gems;
            changed = now;
        }
        int y = bottom - H;
        if (y < 3) return;
        long age = now - changed;
        double done = LedgerEffects.low() ? 1 : Math.clamp(age / (double) COUNT, 0, 1);
        String text = number(before + Math.round((gems - before) * (1 - (1 - done) * (1 - done))));
        int w = Math.max(f.width(text), f.width(number(gems))) + 34;
        plaque(g, x, y, w, H);
        gem(g, x + 2, y - 3, 21);
        g.drawString(f, text, x + 26, y + 5, gems < 0 ? 0xffff8f86 : 0xfffff0c2, true);
        if (age < GAIN && gems != before) {
            String by = (gems > before ? "+" : "") + number(gems - before);
            int up = LedgerEffects.low() ? 0 : (int) (age * 5 / GAIN), alpha = (int) Math.clamp((GAIN - age) / 2, 16, 255);
            g.drawString(f, by, x + w + 5, y + 5 - up, alpha << 24 | (gems > before ? 0x9dffb0 : 0xffb09a), true);
        }
    }

    public static String number(long n) {
        return String.format(Locale.ROOT, "%,d", n);
    }

    /** Night blue in a brass frame with a stud in each corner. */
    public static void plaque(GuiGraphics g, int x, int y, int w, int h) {
        g.fill(x + 1, y, x + w - 1, y + h, INK);
        g.fill(x, y + 1, x + w, y + h - 1, INK);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, BRASS);
        g.fill(x + 1, y + 1, x + w - 1, y + 2, BRASS_LIGHT);
        g.fill(x + 1, y + h - 2, x + w - 1, y + h - 1, BRASS_DARK);
        g.fill(x + 2, y + 2, x + w - 2, y + h - 2, INK);
        g.fillGradient(x + 3, y + 3, x + w - 3, y + h - 3, 0xff2f6d94, 0xff1a2f58);
        g.fill(x + 3, y + 3, x + w - 3, y + 4, 0x50bff0ff);
        studs(g, x, y, w, h);
    }

    static void studs(GuiGraphics g, int x, int y, int w, int h) {
        for (int i = 0; i < 4; i++) {
            int sx = (i & 1) == 0 ? x + 1 : x + w - 4, sy = (i & 2) == 0 ? y + 1 : y + h - 4;
            g.fill(sx, sy, sx + 3, sy + 3, BRASS_DARK);
            g.fill(sx, sy, sx + 2, sy + 2, BRASS_LIGHT);
        }
    }

    /** The cut gem, with a glint that crosses it every few seconds. */
    public static void gem(GuiGraphics g, int x, int y, int size) {
        g.blit(GEM, x, y, size, size, 0, 0, 48, 48, 48, 48);
        long t = Util.getMillis() % 3600;
        if (LedgerEffects.low() || t > 420) return;
        int cx = x + size / 4 + (int) (t * size / 2 / 420), cy = y + size / 4, r = t > 120 && t < 300 ? 3 : 1;
        g.fill(cx - r, cy, cx + r + 1, cy + 1, 0xffffffff);
        g.fill(cx, cy - r, cx + 1, cy + r + 1, 0xffffffff);
    }

    /** Finer trim for the parchment side box: light along the top, shade below, brass corners. Same size, same contents. */
    static void trim(GuiGraphics g, int x, int y, int w, int h) {
        g.fillGradient(x + 3, y + 1, x + w - 1, y + 14, 0x48fff3cf, 0x18a8743a);
        g.fillGradient(x + 3, y + h - 12, x + w - 1, y + h - 1, 0x00a8743a, 0x48a8743a);
        g.fill(x + 3, y + 15, x + w - 1, y + 16, 0x60fff8e0);
        g.fill(x, y, x + w, y + 1, INK);
        g.fill(x, y + h - 1, x + w, y + h, INK);
        g.fill(x, y, x + 1, y + h, INK);
        g.fill(x + w - 1, y, x + w, y + h, INK);
        for (int i = 0; i < 4; i++) {
            boolean left = (i & 1) == 0, top = (i & 2) == 0;
            int cx = left ? x : x + w - 7, cy = top ? y : y + h - 7;
            int ex = left ? x : x + w - 2, ey = top ? y : y + h - 2;
            g.fill(cx, ey, cx + 7, ey + 2, BRASS);
            g.fill(ex, cy, ex + 2, cy + 7, BRASS);
            g.fill(cx, ey, cx + 7, ey + 1, top ? BRASS_LIGHT : BRASS_DARK);
        }
    }
}
