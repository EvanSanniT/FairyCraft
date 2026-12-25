package com.arcaneguilds.magic.client;

import com.arcaneguilds.core.ArcaneGuilds;
import com.arcaneguilds.magic.client.fx.FxRenderTypes;
import com.arcaneguilds.magic.cosmetic.GuildMark;
import com.arcaneguilds.magic.cosmetic.Wardrobe;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.TextureUtil;
import com.mojang.logging.LogUtils;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;

/**
 * Turns guild marks into tattoos: one smooth texture for each different mark, let go when it hasn't been seen for long.
 * They are white on clear, so the wearer's ink can tint them, and a little darker along the edge, as ink in skin is.
 */
final class GuildMarkArt {
    private GuildMarkArt() {}

    /** Side of the texture, and how many half-size copies it has for marks seen from afar. */
    static final int SIDE = 128;
    private static final int SMALLER = 4, KEEP = 128;
    private static final float OPAQUE = .94f;
    private static final Map<String, Made> MADE = new LinkedHashMap<>(32, .75f, true);
    private static int made;

    record Made(ResourceLocation texture, RenderType worn) {}

    static Made of(Wardrobe.Look look) {
        if (!look.drawing().isEmpty()) return of(look.drawing());
        String motif = look.markMotif();
        return of(motif == null || !motif.startsWith("crest_") ? "" : "@" + motif.substring(6));
    }

    /** {@code art} as {@link GuildMark} has it; "" is the shield every guild starts with. */
    static Made of(String art) {
        var known = MADE.get(art);
        if (known != null) return known;
        var textures = Minecraft.getInstance().getTextureManager();
        var id = ArcaneGuilds.id("guild_mark/" + made++);
        textures.register(id, new Tattoo(art.isEmpty() || art.startsWith("@") ? emblem(art.isEmpty() ? "guild" : art.substring(1)) : smooth(GuildMark.decode(art), GuildMark.SIZE, SIDE)));
        var mark = new Made(id, FxRenderTypes.tattoo(id));
        MADE.put(art, mark);
        if (MADE.size() > KEEP) {
            var oldest = MADE.entrySet().iterator();
            textures.release(oldest.next().getValue().texture);
            oldest.remove();
        }
        return mark;
    }

    /** How much ink each pixel of an emblem has, 0 to 1. */
    static float[] emblem(String name) {
        var out = new float[SIDE * SIDE];
        var file = ArcaneGuilds.id("textures/cosmetic/crest_" + name + ".png");
        try (var in = Minecraft.getInstance().getResourceManager().open(file); var image = NativeImage.read(in)) {
            for (int i = 0; i < out.length; i++)
                out[i] = (image.getPixelRGBA(i % SIDE * image.getWidth() / SIDE, i / SIDE * image.getHeight() / SIDE) >>> 24) / 255f;
        } catch (IOException e) {
            LogUtils.getLogger().error("The emblem {} can't be read", name, e);
        }
        return out;
    }

    /** An emblem on the drawing grid, to draw on from there. */
    static boolean[] cells(String emblem) {
        var ink = emblem(emblem);
        int n = GuildMark.SIZE, each = SIDE / n;
        var out = new boolean[n * n];
        for (int i = 0; i < out.length; i++) {
            float sum = 0;
            for (int k = 0; k < each * each; k++) sum += ink[(i / n * each + k / each) * SIDE + i % n * each + k % each];
            out[i] = sum > each * each * .45f;
        }
        return out;
    }

    /** The drawing's cells as smooth shapes: stairs become curves, and single lines stay. */
    static float[] smooth(boolean[] cells, int n, int side) {
        double soft = .56;                                  // of a cell
        int reach = 2;
        var out = new float[side * side];
        for (int i = 0; i < out.length; i++) {
            double x = (i % side + .5) * n / side, y = (i / side + .5) * n / side, ink = 0, all = 0;
            for (int cy = (int) y - reach; cy <= (int) y + reach; cy++)
                for (int cx = (int) x - reach; cx <= (int) x + reach; cx++) {
                    double dx = cx + .5 - x, dy = cy + .5 - y, w = Math.exp(-(dx * dx + dy * dy) / (2 * soft * soft));
                    all += w;
                    if (cx >= 0 && cy >= 0 && cx < n && cy < n && cells[cy * n + cx]) ink += w;
                }
            double t = Math.clamp((ink / all - .36) / .1, 0, 1);
            out[i] = (float) (t * t * (3 - 2 * t));
        }
        return out;
    }

    /** How light each pixel is: the edge of a shape is darker than its middle. */
    static float[] shade(float[] ink, int side) {
        int r = Math.max(1, side / 42);
        var across = new float[ink.length];
        var out = new float[ink.length];
        for (int pass = 0; pass < 2; pass++) {
            var from = pass == 0 ? ink : across;
            var to = pass == 0 ? across : out;
            for (int i = 0; i < ink.length; i++) {
                int x = i % side, y = i / side;
                float sum = 0;
                for (int d = -r; d <= r; d++) {
                    int px = pass == 0 ? x + d : x, py = pass == 0 ? y : y + d;
                    if (px >= 0 && py >= 0 && px < side && py < side) sum += from[py * side + px];
                }
                to[i] = sum / (2 * r + 1);
            }
        }
        for (int i = 0; i < out.length; i++) out[i] = .66f + .34f * Math.clamp((out[i] - .55f) / .4f, 0, 1);
        return out;
    }

    private static final class Tattoo extends AbstractTexture {
        Tattoo(float[] ink) {
            var light = shade(ink, SIDE);
            TextureUtil.prepareImage(getId(), SMALLER, SIDE, SIDE);
            for (int level = 0, side = SIDE; level <= SMALLER; level++, side /= 2) {
                try (var image = new NativeImage(side, side, false)) {
                    for (int i = 0; i < ink.length; i++) {
                        int v = Math.round(light[i] * 255), a = Math.round(ink[i] * OPAQUE * 255);
                        image.setPixelRGBA(i % side, i / side, a << 24 | v << 16 | v << 8 | v);
                    }
                    bind();
                    image.upload(level, 0, 0, 0, 0, side, side, true, false);
                }
                ink = half(ink, side);
                light = half(light, side);
            }
            setFilter(true, true);
        }

        private static float[] half(float[] of, int side) {
            int n = side / 2;
            var out = new float[n * n];
            for (int i = 0; i < out.length; i++) {
                int at = i / n * 2 * side + i % n * 2;
                out[i] = (of[at] + of[at + 1] + of[at + side] + of[at + side + 1]) / 4;
            }
            return out;
        }

        @Override
        public void load(ResourceManager manager) {}
    }
}
