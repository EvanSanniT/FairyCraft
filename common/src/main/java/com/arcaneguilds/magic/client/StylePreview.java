package com.arcaneguilds.magic.client;

import com.arcaneguilds.magic.client.fx.FxParticles.Sprite;
import com.arcaneguilds.magic.client.fx.FxRenderTypes;
import com.arcaneguilds.magic.client.fx.Seals;
import com.arcaneguilds.magic.client.fx.SpellPaint;
import com.arcaneguilds.magic.cosmetic.SpellStyles;
import com.mojang.math.Axis;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;

/** A little show on the My Look page: a circle opens, a spell flies out of it with its trail, and bursts. */
final class StylePreview {
    private StylePreview() {}

    /** One show, in seconds. */
    private static final double LOOP = 3.2, FLY = .7, HIT = 1.6;

    static void draw(GuiGraphics g, int x0, int y0, int x1, int y1, SpellStyles.Picks picks) {
        g.fill(x0, y0, x1, y1, 0xff2e2842);
        g.enableScissor(x0, y0, x1, y1);
        double time = Util.getMillis() / 1000.0, t = time % LOOP;
        var school = MagicFx.school(ClientPayloads.state.getString("school"));
        var style = SpellStyles.get(picks.colour());
        var mc = net.minecraft.client.Minecraft.getInstance();
        float health = mc.player == null ? 1 : mc.player.getHealth() / mc.player.getMaxHealth();
        // colours that react show their other side in every second show
        boolean other = (long) (time / LOOP) % 2 == 1;
        SpellPaint paint = style == null ? new SpellPaint(school.core, school.primary, school.edge)
                : StyleFx.paint(style, other ? .1f : health, other, (long) (time * 20));
        int w = x1 - x0, h = y1 - y0, cx = x0 + w / 2, circleY = y1 - w / 2 - 4, r = w / 2 - 6;

        int row = StyleFx.circle(picks);
        double open = Math.min(1, t / .25), shut = Math.clamp((LOOP - t) / .3, 0, 1), size = r * open * shut;
        if (row < 0) row = MagicFx.sealOf(ClientPayloads.state.getString("school"), school);
        for (int layer = 0; layer < 3; layer++)
            seal(g, cx, circleY, size, row * 3 + layer, layer == 0 ? time * 40 : layer == 1 ? -time * 55 : 0, layer == 2 ? paint.light() : paint.mid());

        int top = y0 + h / 5;
        var trail = SpellStyles.get(picks.trail());
        if (t > FLY && t < HIT + .7) {
            for (int i = 0; i < 12; i++) {
                double born = FLY + (HIT - FLY) * i / 12, age = t - born;
                if (age < 0 || age > .8) continue;
                double by = circleY + (top - circleY) * i / 12, side = Math.sin(i * 2.4) * (3 + age * 12);
                var sprite = trail == null ? school.sprite(i) : StyleFx.sprite(trail.shape());
                int rgb = trail == null || style != null ? i % 3 == 0 ? paint.light() : paint.mid() : trail.mid();
                sprite(g, sprite, i, cx + side, by + (trail == null ? 0 : age * 8), trail == null ? 8 : 11, rgb, (float) Math.min(1, (.8 - age) * 2.5));
            }
            if (t < HIT) {
                double by = circleY + (top - circleY) * (t - FLY) / (HIT - FLY);
                sprite(g, Sprite.EMBER, 0, cx, by, 26, paint.mid(), 1);
                sprite(g, Sprite.EMBER, 0, cx, by, 15, paint.light(), 1);
            }
        }
        if (t > HIT) {
            double age = (t - HIT) / (LOOP - HIT);
            var burst = SpellStyles.get(picks.burst());
            int n = burst == null ? 7 : 16;
            for (int i = 0; i < n; i++) {
                double a = i * 2.39996, far = (burst == null ? 14 : w * .46) * (1 - Math.pow(1 - age, 3)) * (.5 + .5 * ((i * 7) % 10) / 9.0);
                var sprite = burst == null ? school.sprite(i) : StyleFx.sprite(burst.shape());
                int rgb = burst == null || style != null ? i % 3 == 0 ? paint.light() : paint.mid() : StyleFx.party(burst, i);
                sprite(g, sprite, i + (int) (time * 8), cx + Math.cos(a) * far, top + Math.sin(a) * far + age * age * 14, burst == null ? 8 : 12, rgb,
                        (float) Math.min(1, (1 - age) * 2));
            }
        }
        g.disableScissor();
    }

    private static void seal(GuiGraphics g, int x, int y, double r, int tile, double angle, int rgb) {
        if (r < 1) return;
        var pose = g.pose();
        pose.pushPose();
        pose.translate(x, y, 0);
        pose.mulPose(Axis.ZP.rotationDegrees((float) angle));
        pose.scale((float) (r / 64), (float) (r / 64), 1);
        com.mojang.blaze3d.systems.RenderSystem.enableBlend();
        g.setColor((rgb >> 16 & 255) / 255f, (rgb >> 8 & 255) / 255f, (rgb & 255) / 255f, 1);
        g.blit(FxRenderTypes.PLAIN_SEALS, -64, -64, 128, 128, tile % 8 * 128, tile / 8 * 128, 128, 128, 1024, Seals.PLAIN_ROWS * 128);
        g.setColor(1, 1, 1, 1);
        pose.popPose();
    }

    private static void sprite(GuiGraphics g, Sprite sprite, int k, double x, double y, int size, int rgb, float alpha) {
        int tile = sprite.tile(Math.floorMod(k, sprite.frames));
        var pose = g.pose();
        pose.pushPose();
        pose.translate(x - size / 2.0, y - size / 2.0, 0);
        com.mojang.blaze3d.systems.RenderSystem.enableBlend();
        g.setColor((rgb >> 16 & 255) / 255f, (rgb >> 8 & 255) / 255f, (rgb & 255) / 255f, Math.max(0, alpha));
        g.blit(FxRenderTypes.PARTICLES, 0, 0, size, size, tile % Sprite.COLUMNS * 16, tile / Sprite.COLUMNS * 16, 16, 16, Sprite.COLUMNS * 16, Sprite.ROWS * 16);
        g.setColor(1, 1, 1, 1);
        pose.popPose();
    }
}
