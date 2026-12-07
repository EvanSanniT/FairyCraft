package com.arcaneguilds.magic.client.fx;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

import javax.imageio.ImageIO;

/**
 * A tiny software rasteriser that mimics the four game passes (solid, translucent, ink, glow) with
 * the same culling, depth and blending rules, so tests can check the look without a GPU.
 */
final class SoftRaster implements FxTarget {
    static final int SKY = 0xFF78A7FF;
    static final int BG = 0, BODY = 1, INK = 2;

    final int w, h;
    final int[] rgb;
    final float[] depth;
    final int[] owner;
    final int[] bodyColor;
    final boolean[] glowed;
    private final double fov;
    // Camera basis (camera at the origin, as the game draws camera-relative).
    private final double[] f = new double[3], r = new double[3], u = new double[3];
    private final BufferedImage tex;
    private final Pass solid = new Pass(), translucent = new Pass(), ink = new Pass(), glow = new Pass();
    int light = MeshFx.FULL_BRIGHT;

    SoftRaster(int w, int h, double fovDegrees, double lookX, double lookY, double lookZ) {
        this.w = w;
        this.h = h;
        fov = Math.toRadians(fovDegrees);
        rgb = new int[w * h];
        depth = new float[w * h];
        owner = new int[w * h];
        bodyColor = new int[w * h];
        glowed = new boolean[w * h];
        java.util.Arrays.fill(rgb, SKY);
        java.util.Arrays.fill(depth, Float.MAX_VALUE);
        double l = Math.sqrt(lookX * lookX + lookY * lookY + lookZ * lookZ);
        f[0] = lookX / l;
        f[1] = lookY / l;
        f[2] = lookZ / l;
        // right = forward x up
        r[0] = f[1] * 0 - f[2] * 1;
        r[1] = f[2] * 0 - f[0] * 0;
        r[2] = f[0] * 1 - f[1] * 0;
        double rl = Math.sqrt(r[0] * r[0] + r[1] * r[1] + r[2] * r[2]);
        for (int i = 0; i < 3; i++) r[i] /= rl;
        u[0] = r[1] * f[2] - r[2] * f[1];
        u[1] = r[2] * f[0] - r[0] * f[2];
        u[2] = r[0] * f[1] - r[1] * f[0];
        try (InputStream in = SoftRaster.class.getResourceAsStream("/assets/arcaneguilds/textures/fx/materials.png")) {
            tex = ImageIO.read(in);
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    static final class Pass implements MeshFx.Sink {
        final List<float[]> verts = new ArrayList<>();

        @Override
        public void vertex(float x, float y, float z, int argb, float u, float v, int light) {
            verts.add(new float[] {x, y, z, Float.intBitsToFloat(argb), u, v});
        }
    }

    @Override public MeshFx.Sink solid() { return solid; }
    @Override public MeshFx.Sink translucent() { return translucent; }
    @Override public MeshFx.Sink ink() { return ink; }
    @Override public MeshFx.Sink glow() { return glow; }
    @Override public int light() { return light; }

    /** Draws the queued passes in game order. */
    SoftRaster flush() {
        draw(solid, BODY, Mode.OPAQUE, true);
        draw(translucent, BODY, Mode.BLEND, true);
        draw(ink, INK, Mode.OPAQUE, true);
        draw(glow, -1, Mode.ADD, false);
        return this;
    }

    enum Mode { OPAQUE, BLEND, ADD }

    private void draw(Pass pass, int kind, Mode mode, boolean cull) {
        var v = pass.verts;
        for (int q = 0; q + 3 < v.size(); q += 4) {
            tri(v.get(q), v.get(q + 1), v.get(q + 2), kind, mode, cull);
            tri(v.get(q), v.get(q + 2), v.get(q + 3), kind, mode, cull);
        }
        v.clear();
    }

    // Screen x, y, view depth.
    private double[] project(float[] p) {
        double cx = p[0] * r[0] + p[1] * r[1] + p[2] * r[2];
        double cy = p[0] * u[0] + p[1] * u[1] + p[2] * u[2];
        double cz = p[0] * f[0] + p[1] * f[1] + p[2] * f[2];
        double t = Math.tan(fov / 2);
        double nx = cx / (cz * t * w / h), ny = cy / (cz * t);
        return new double[] {(nx + 1) / 2 * w, (1 - ny) / 2 * h, cz, nx, ny};
    }

    private void tri(float[] a, float[] b, float[] c, int kind, Mode mode, boolean cull) {
        double[] pa = project(a), pb = project(b), pc = project(c);
        if (pa[2] < 0.05 || pb[2] < 0.05 || pc[2] < 0.05) return;
        // Signed area in normalised device coordinates (y up): counter-clockwise is the front.
        double area = (pb[3] - pa[3]) * (pc[4] - pa[4]) - (pc[3] - pa[3]) * (pb[4] - pa[4]);
        if (Math.abs(area) < 1e-12 || (cull && area < 0)) return;
        int minX = (int) Math.max(0, Math.floor(Math.min(pa[0], Math.min(pb[0], pc[0]))));
        int maxX = (int) Math.min(w - 1, Math.ceil(Math.max(pa[0], Math.max(pb[0], pc[0]))));
        int minY = (int) Math.max(0, Math.floor(Math.min(pa[1], Math.min(pb[1], pc[1]))));
        int maxY = (int) Math.min(h - 1, Math.ceil(Math.max(pa[1], Math.max(pb[1], pc[1]))));
        double sArea = (pb[0] - pa[0]) * (pc[1] - pa[1]) - (pc[0] - pa[0]) * (pb[1] - pa[1]);
        int color = Float.floatToRawIntBits(a[3]);
        for (int y = minY; y <= maxY; y++)
            for (int x = minX; x <= maxX; x++) {
                double px = x + .5, py = y + .5;
                double w0 = ((pb[0] - px) * (pc[1] - py) - (pc[0] - px) * (pb[1] - py)) / sArea;
                double w1 = ((pc[0] - px) * (pa[1] - py) - (pa[0] - px) * (pc[1] - py)) / sArea;
                double w2 = 1 - w0 - w1;
                if (w0 < 0 || w1 < 0 || w2 < 0) continue;
                double iz = w0 / pa[2] + w1 / pb[2] + w2 / pc[2];
                float z = (float) (1 / iz);
                int i = y * w + x;
                if (z > depth[i]) continue;
                double tu = (w0 * a[4] / pa[2] + w1 * b[4] / pb[2] + w2 * c[4] / pc[2]) / iz;
                double tv = (w0 * a[5] / pa[2] + w1 * b[5] / pb[2] + w2 * c[5] / pc[2]) / iz;
                int texel = tex.getRGB(
                        Math.clamp((int) (tu * tex.getWidth()), 0, tex.getWidth() - 1),
                        Math.clamp((int) (tv * tex.getHeight()), 0, tex.getHeight() - 1));
                int src = modulate(texel, color);
                int alpha = src >>> 24;
                if (alpha < 26) continue; // the text shader discards alpha below 0.1
                if (mode == Mode.ADD) {
                    rgb[i] = add(rgb[i], src);
                    glowed[i] = true;
                    continue;
                }
                rgb[i] = mode == Mode.BLEND ? blend(rgb[i], src) : (src | 0xFF000000);
                depth[i] = z;
                owner[i] = kind;
                if (kind == BODY) bodyColor[i] = color;
            }
    }

    private static int modulate(int t, int c) {
        int a = ((t >>> 24) * (c >>> 24)) / 255;
        int r = (((t >> 16) & 255) * ((c >> 16) & 255)) / 255;
        int g = (((t >> 8) & 255) * ((c >> 8) & 255)) / 255;
        int b = ((t & 255) * (c & 255)) / 255;
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    private static int blend(int dst, int src) {
        double a = (src >>> 24) / 255.0;
        int r = (int) (((src >> 16) & 255) * a + ((dst >> 16) & 255) * (1 - a));
        int g = (int) (((src >> 8) & 255) * a + ((dst >> 8) & 255) * (1 - a));
        int b = (int) ((src & 255) * a + (dst & 255) * (1 - a));
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }

    private static int add(int dst, int src) {
        double a = (src >>> 24) / 255.0;
        int r = Math.min(255, (int) (((dst >> 16) & 255) + ((src >> 16) & 255) * a));
        int g = Math.min(255, (int) (((dst >> 8) & 255) + ((src >> 8) & 255) * a));
        int b = Math.min(255, (int) ((dst & 255) + (src & 255) * a));
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }

    BufferedImage image() {
        var img = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        img.setRGB(0, 0, w, h, rgb, 0, w);
        return img;
    }

    int count(int kind) {
        int n = 0;
        for (int o : owner) if (o == kind) n++;
        return n;
    }

    /** Body pixels that touch the sky directly, i.e. gaps in the outline. */
    int outlineGaps() {
        int gaps = 0;
        for (int y = 1; y < h - 1; y++)
            for (int x = 1; x < w - 1; x++) {
                int i = y * w + x;
                if (owner[i] != BODY) continue;
                if (owner[i - 1] == BG || owner[i + 1] == BG || owner[i - w] == BG || owner[i + w] == BG) gaps++;
            }
        return gaps;
    }

    java.util.Set<Integer> bodyTones() {
        var set = new java.util.HashSet<Integer>();
        for (int i = 0; i < owner.length; i++) if (owner[i] == BODY) set.add(bodyColor[i]);
        return set;
    }
}
