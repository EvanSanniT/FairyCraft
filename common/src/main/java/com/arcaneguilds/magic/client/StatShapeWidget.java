package com.arcaneguilds.magic.client;

import com.arcaneguilds.magic.client.fx.SchoolFx;
import com.arcaneguilds.magic.progress.Stat;
import com.arcaneguilds.magic.progress.StatWeights;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.network.chat.Component;

import org.joml.Matrix4f;

/**
 * Reusable 7-axis heptagon radar chart showing a school's {@link StatWeights} (used on the Ledger
 * school pane in Step 2.4 and reused in Step 2.5's Character tab).
 */
public final class StatShapeWidget {
    private static final double MAX_SCALE_WEIGHT = 0.40;
    private static final int INK = 0xff2a1d15;
    private static final int GRID_RING = 0x558a6a44;
    private static final int GRID_OUTER = 0xff8a6a44;
    private static final int GRID_BG = 0x38dcbd84;

    private StatShapeWidget() {}

    public static void render(
            GuiGraphics g,
            Font font,
            int cx,
            int cy,
            int radius,
            String schoolId,
            StatWeights weights,
            int mx,
            int my,
            boolean drawTooltip) {
        if (radius < 10) return;
        Stat[] all = Stat.values();
        StatWeights w = weights == null ? StatWeights.BALANCED : weights;
        SchoolFx fx = schoolId == null || schoolId.isEmpty() ? null : MagicFx.school(schoolId);
        int fillRgb = fx != null ? (fx.primary & 0xffffff) : 0xc686ff;
        int edgeRgb = fx != null ? (fx.edge & 0xffffff) : 0x6b3f8f;

        float[] gx = new float[all.length], gy = new float[all.length];
        float[] hx = new float[all.length], hy = new float[all.length];
        float[] px = new float[all.length], py = new float[all.length];
        for (int i = 0; i < all.length; i++) {
            double ang = -Math.PI / 2.0 + i * (2.0 * Math.PI / all.length);
            float cos = (float) Math.cos(ang), sin = (float) Math.sin(ang);
            gx[i] = cx + cos * radius;
            gy[i] = cy + sin * radius;
            hx[i] = cx + cos * (radius * 0.5f);
            hy[i] = cy + sin * (radius * 0.5f);
            double norm = Math.clamp(w.get(all[i]) / MAX_SCALE_WEIGHT, 0.10, 1.0);
            px[i] = cx + cos * (float) (radius * norm);
            py[i] = cy + sin * (float) (radius * norm);
        }

        // Background heptagon fill, inner 50% ring, outer rim, spokes, and school-tinted stat polygon.
        fillFan(g, cx, cy, gx, gy, GRID_BG);
        fillFan(g, cx, cy, px, py, 0x8c000000 | fillRgb);
        g.flush();

        for (int i = 0; i < all.length; i++) {
            int next = (i + 1) % all.length;
            line(g, cx, cy, gx[i], gy[i], 0.75f, GRID_RING);
            line(g, hx[i], hy[i], hx[next], hy[next], 0.75f, GRID_RING);
            line(g, gx[i], gy[i], gx[next], gy[next], 1.0f, GRID_OUTER);
        }
        for (int i = 0; i < all.length; i++) {
            int next = (i + 1) % all.length;
            line(g, px[i], py[i], px[next], py[next], 1.25f, INK);
        }
        for (int i = 0; i < all.length; i++) {
            int vx = Math.round(px[i]), vy = Math.round(py[i]);
            g.fill(vx - 1, vy - 1, vx + 2, vy + 2, 0xff000000 | edgeRgb);
            g.fill(vx, vy, vx + 1, vy + 1, all[i].color);
        }

        Stat hovered = null;
        int labelDist = radius + (radius >= 22 ? 8 : 6);
        for (int i = 0; i < all.length; i++) {
            double ang = -Math.PI / 2.0 + i * (2.0 * Math.PI / all.length);
            String label = all[i].shortName;
            int lw = font.width(label);
            int lx = Math.round(cx + (float) Math.cos(ang) * labelDist - lw * 0.5f);
            int ly = Math.round(cy + (float) Math.sin(ang) * labelDist - 4f);
            boolean overVertex = Math.hypot(mx - gx[i], my - gy[i]) <= 8.0
                    || (mx >= lx - 2 && mx <= lx + lw + 2 && my >= ly - 1 && my <= ly + 9);
            if (overVertex && hovered == null) hovered = all[i];
            g.drawString(font, label, lx, ly, hovered == all[i] ? (0xff000000 | edgeRgb) : INK, false);
        }
        if (drawTooltip && hovered != null) {
            int pct = (int) Math.round(w.get(hovered) * 100.0);
            g.pose().pushPose();
            g.pose().translate(0, 0, 220);
            g.renderTooltip(font, Component.literal(hovered.title + " weight: " + pct + " %"), mx, my);
            g.pose().popPose();
        }
    }

    private static void fillFan(GuiGraphics g, float cx, float cy, float[] xs, float[] ys, int argb) {
        VertexConsumer buf = g.bufferSource().getBuffer(RenderType.gui());
        Matrix4f mat = g.pose().last().pose();
        for (int i = 0; i < xs.length; i++) {
            int next = (i + 1) % xs.length;
            buf.addVertex(mat, cx, cy, 0f).setColor(argb);
            buf.addVertex(mat, xs[next], ys[next], 0f).setColor(argb);
            buf.addVertex(mat, xs[i], ys[i], 0f).setColor(argb);
            buf.addVertex(mat, xs[i], ys[i], 0f).setColor(argb);
        }
    }

    private static void line(GuiGraphics g, float x0, float y0, float x1, float y1, float width, int argb) {
        float dx = x1 - x0, dy = y1 - y0;
        float len = (float) Math.hypot(dx, dy);
        if (len < 1e-3f) return;
        float nx = -dy / len * (width * 0.5f), ny = dx / len * (width * 0.5f);
        VertexConsumer buf = g.bufferSource().getBuffer(RenderType.gui());
        Matrix4f mat = g.pose().last().pose();
        buf.addVertex(mat, x0 - nx, y0 - ny, 0f).setColor(argb);
        buf.addVertex(mat, x0 + nx, y0 + ny, 0f).setColor(argb);
        buf.addVertex(mat, x1 + nx, y1 + ny, 0f).setColor(argb);
        buf.addVertex(mat, x1 - nx, y1 - ny, 0f).setColor(argb);
    }
}
