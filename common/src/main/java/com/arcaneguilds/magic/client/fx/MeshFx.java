package com.arcaneguilds.magic.client.fx;

import com.arcaneguilds.magic.client.fx.Materials.Material;
import com.arcaneguilds.magic.client.fx.Materials.Tile;

/**
 * The core of the look: draws a {@link FxMesh} as a cel-shaded body (one lit and one shade tone per
 * face, from the face normal against a fixed key light), an inverted-hull ink outline (the mesh
 * pushed out along its smooth normals and wound backwards, so back-face culling leaves only a rim)
 * and full-bright glow parts.
 *
 * <p>The emitter writes quads to a {@link Sink}; the game adapter is {@code FxCanvas}, and tests
 * use a small software rasteriser. Render thread only: it reuses scratch buffers.
 */
public final class MeshFx {
    private MeshFx() {}

    /** Receives one vertex in camera-relative world space; four vertices make a quad. */
    public interface Sink {
        void vertex(float x, float y, float z, int argb, float u, float v, int light);
    }

    /** Packed lightmap coordinates for block and sky light 15. */
    public static final int FULL_BRIGHT = 0xF000F0;

    /**
     * World part of the key light for cel tones: high and slightly to one side. Half of the key
     * light also comes from the viewer, so the side of a shape you look at always reads, as in
     * anime cel art, while the top stays brighter than the underside.
     */
    public static final double LX = 0.2, LY = 0.85, LZ = 0.15, VIEW = 0.5;

    /** Faces whose normal · light is above this get the lit tone. */
    public static final double THRESHOLD = 0.05;

    private static double[] world = new double[96];
    private static final double[] tmp = new double[3];
    private static final double[] key = new double[3];

    /** The key light for a shape at {@code p} (camera-relative), normalised into {@code out}. */
    public static void keyLight(FxPose p, double[] out) {
        double d = p.distance();
        double vx = d > 1e-6 ? -p.ox / d : 0, vy = d > 1e-6 ? -p.oy / d : 0, vz = d > 1e-6 ? -p.oz / d : 0;
        double x = LX + vx * VIEW, y = LY + vy * VIEW, z = LZ + vz * VIEW;
        double l = Math.sqrt(x * x + y * y + z * z);
        out[0] = x / l;
        out[1] = y / l;
        out[2] = z / l;
    }

    /** True when a face with world normal n takes the lit tone under key light l (both unit). */
    public static boolean lit(double nx, double ny, double nz, double[] l) {
        return nx * l[0] + ny * l[1] + nz * l[2] > THRESHOLD;
    }

    private static double[] transform(FxMesh m, FxPose p) {
        int n = m.vertexCount();
        if (world.length < n * 3) world = new double[Math.max(n * 3, world.length * 2)];
        for (int v = 0; v < n; v++) {
            p.point(m.pos[v * 3], m.pos[v * 3 + 1], m.pos[v * 3 + 2], tmp);
            world[v * 3] = tmp[0];
            world[v * 3 + 1] = tmp[1];
            world[v * 3 + 2] = tmp[2];
        }
        Swell.solid(world, n, p.ox, p.oy, p.oz);
        return world;
    }

    /** Cel-shaded body in the material's own colours. */
    public static void body(FxMesh m, FxPose p, Material mat, int light, Sink out) {
        body(m, p, mat.tile(), mat.litArgb(), mat.shadeArgb(), light, out);
    }

    /** Cel-shaded body with explicit lit and shade colours (ARGB). */
    public static void body(FxMesh m, FxPose p, Tile tile, int litArgb, int shadeArgb, int light, Sink out) {
        double[] w = transform(m, p);
        boolean flip = p.mirrored();
        keyLight(p, key);
        for (int f = 0; f < m.faces.length; f++) {
            p.normal(m.faceNormal[f * 3], m.faceNormal[f * 3 + 1], m.faceNormal[f * 3 + 2], tmp);
            int color = lit(tmp[0], tmp[1], tmp[2], key) ? litArgb : shadeArgb;
            emitFace(m, f, w, null, 0, flip, color, tile, false, light, out);
        }
    }

    /** Off on Minimal magic effects: an outline costs as much to draw as the shape inside it. */
    static boolean outlines = true;

    /**
     * Ink outline: the shell is pushed out by {@code width} blocks and wound backwards. Draw it
     * after opaque bodies, and after translucent bodies so they hide the shell behind them.
     */
    public static void outline(FxMesh m, FxPose p, float width, int ink, Sink out) {
        if (width <= 0 || !outlines) return;
        double[] w = transform(m, p);
        boolean flip = !p.mirrored();
        for (int f = 0; f < m.faces.length; f++)
            emitFace(m, f, w, p, width, flip, ink, Tile.WHITE, true, FULL_BRIGHT, out);
    }

    /** Full-bright glow part, for additive drawing (no tone, no outline). */
    public static void glow(FxMesh m, FxPose p, int argb, Sink out) {
        argb = Swell.light(argb);
        double[] w = transform(m, p);
        boolean flip = p.mirrored();
        for (int f = 0; f < m.faces.length; f++)
            emitFace(m, f, w, null, 0, flip, argb, Tile.WHITE, true, FULL_BRIGHT, out);
    }

    /**
     * Outline width that stays readable with distance: the close-range width up to 4.5 blocks, then
     * growing with distance so the line keeps roughly the same thickness on screen.
     */
    public static float outlineWidth(float base, FxPose p) {
        return (float) (base * Math.max(1, p.distance() / 4.5));
    }

    private static void emitFace(
            FxMesh m,
            int f,
            double[] w,
            FxPose shell,
            float width,
            boolean reverse,
            int color,
            Tile tile,
            boolean flatUv,
            int light,
            Sink out) {
        int[] face = m.faces[f];
        float[] uv = m.faceUv[f];
        int n = face.length;
        for (int k = 0; k < 4; k++) {
            int i = Math.min(k, n - 1); // a triangle repeats its last corner
            if (reverse) i = n - 1 - i;
            int v = face[i];
            double x = w[v * 3], y = w[v * 3 + 1], z = w[v * 3 + 2];
            if (shell != null) {
                shell.normal(m.smooth[v * 3], m.smooth[v * 3 + 1], m.smooth[v * 3 + 2], tmp);
                double d = width * m.miter[v];
                x += tmp[0] * d;
                y += tmp[1] * d;
                z += tmp[2] * d;
            }
            float u = flatUv ? tile.u(.5f) : tile.u(uv[i * 2]);
            float vv = flatUv ? tile.v(.5f) : tile.v(uv[i * 2 + 1]);
            out.vertex((float) x, (float) y, (float) z, color, u, vv, light);
        }
    }

    /** Faces a part adds to the per-shape budget (body + outline + glow count once each). */
    public static int faces(FxMesh m) {
        return m.faceCount();
    }
}
