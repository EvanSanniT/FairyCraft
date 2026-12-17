package com.arcaneguilds.world.spirit.client;

import com.arcaneguilds.core.ArcaneGuilds;
import com.arcaneguilds.world.spirit.SkyChart;
import com.arcaneguilds.world.spirit.SpiritWorld;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;

import java.util.List;

/**
 * The Celestial Spirit World's sky (docs/spirit-world/PLAN.md, S1.2b). It replaces the vanilla sky there, drawn
 * by a {@code LevelRenderer.renderSky} hook on each loader:
 * <ul>
 *   <li>a deep indigo dome with a violet glow round the horizon;</li>
 *   <li>a painted nebula band (tools/art/spirit/make_sky.py) and a dust of faint stars;</li>
 *   <li>a few thousand twinkling stars, some warm, some blue, some rose;</li>
 *   <li>the twelve Zodiac constellations traced in gold round the sky, their lines breathing slowly;</li>
 *   <li>a pale gold halo high overhead with twelve beads, one per sign;</li>
 *   <li>now and then a falling star.</li>
 * </ul>
 * The whole chart turns once per Spirit Day (20 minutes) about a tilted pole. Client only.
 */
public final class SpiritSky {
    public static final ResourceLocation NEBULA = ArcaneGuilds.id("textures/environment/spirit_sky_nebula.png"),
            STAR = ArcaneGuilds.id("textures/environment/spirit_star.png");
    private static final float R = 100;
    private static final int GOLD = 0xE3B964;
    private static final List<SkyChart.Star> STARS = SkyChart.stars(2600, 0x5EA7L);
    private static final List<SkyChart.Figure> FIGURES = SkyChart.figures();
    /** Each star's four corners (x, y, z per corner), worked out once: the chart turns by matrix, not by vertex. */
    private static final float[] STAR_QUADS = new float[STARS.size() * 12];

    static {
        for (int i = 0; i < STARS.size(); i++) {
            SkyChart.Star st = STARS.get(i);
            float[] d = {st.x(), st.y(), st.z()};
            float[] up0 = Math.abs(st.y()) > .99f ? new float[] {0, 0, 1} : new float[] {0, 1, 0};
            float[] r = norm(cross(d, up0)), u = cross(r, d);
            float sz = st.size() * .55f;
            float[][] k = {{-1, -1}, {1, -1}, {1, 1}, {-1, 1}};
            for (int c = 0; c < 4; c++)
                for (int a = 0; a < 3; a++)
                    STAR_QUADS[i * 12 + c * 3 + a] = d[a] * R + (r[a] * k[c][0] + u[a] * k[c][1]) * sz;
        }
    }
    /** Dome colours by elevation (degrees). */
    private static final float[] DOME_EL = {-90, -12, -2, 4, 12, 28, 55, 90};
    private static final int[] DOME_RGB = {0x020208, 0x0A0820, 0x2C1E5E, 0x3A2878, 0x241C5C, 0x140F3E, 0x0B0928, 0x06051A};
    private static final int SEGMENTS = 36;
    private static long frames, nanos;

    private SpiritSky() {}

    /** True in the Spirit World: the vanilla sky and clouds are not drawn there. */
    public static boolean active() {
        var level = Minecraft.getInstance().level;
        return level != null && level.dimension() == SpiritWorld.LEVEL;
    }

    public static long frames() {
        return frames;
    }

    public static double averageMillis() {
        return frames == 0 ? 0 : nanos / 1e6 / frames;
    }

    public static void resetCost() {
        frames = nanos = 0;
    }

    /** The horizon's colour: distant islands fade into it instead of into black. */
    static final int HORIZON = 0x2C1E5E;

    /**
     * Called by each loader's {@code FogRenderer.setupFog} hook after vanilla: in the Spirit World the terrain fog
     * takes the violet of the horizon (the dimension's fixed midnight would otherwise fog everything to black).
     */
    public static void applyFog(net.minecraft.client.Camera camera, net.minecraft.client.renderer.FogRenderer.FogMode mode) {
        if (!active() || mode != net.minecraft.client.renderer.FogRenderer.FogMode.FOG_TERRAIN) return;
        if (camera.getFluidInCamera() != net.minecraft.world.level.material.FogType.NONE) return;
        if (camera.getEntity() instanceof net.minecraft.world.entity.LivingEntity e
                && (e.hasEffect(net.minecraft.world.effect.MobEffects.BLINDNESS)
                || e.hasEffect(net.minecraft.world.effect.MobEffects.DARKNESS))) return;
        RenderSystem.setShaderFogColor((HORIZON >> 16 & 255) / 255f, (HORIZON >> 8 & 255) / 255f, (HORIZON & 255) / 255f,
                RenderSystem.getShaderFogColor()[3]);
    }

    /** Draws the sky. Returns false (drawing nothing) outside the Spirit World. */
    public static boolean render(Matrix4f frustum, float partialTick) {
        var mc = Minecraft.getInstance();
        var level = mc.level;
        if (level == null || level.dimension() != SpiritWorld.LEVEL) return false;
        long start = System.nanoTime();
        float ticks = level.getGameTime() + partialTick;
        boolean reduced = com.arcaneguilds.magic.client.LedgerEffects.low();

        PoseStack pose = new PoseStack();
        pose.mulPose(frustum);
        RenderSystem.enableBlend();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.setShaderColor(1, 1, 1, 1);

        RenderSystem.defaultBlendFunc();
        drawDome(pose.last().pose());

        pose.pushPose();
        pose.mulPose(Axis.XP.rotationDegrees(SkyChart.POLE_TILT));
        pose.mulPose(Axis.YP.rotationDegrees(-SkyChart.turn(ticks)));
        Matrix4f m = pose.last().pose();
        RenderSystem.blendFunc(GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ONE);
        drawNebula(m);
        drawStars(m, ticks, reduced);
        drawFigures(m, ticks);
        drawHalo(m, ticks);
        pose.popPose();
        if (!reduced) drawFallingStar(pose.last().pose(), ticks);

        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
        nanos += System.nanoTime() - start;
        frames++;
        return true;
    }

    // ---------------------------------------------------------------- helpers

    private static void draw(BufferBuilder buf) {
        MeshData mesh = buf.build();
        if (mesh != null) BufferUploader.drawWithShader(mesh);
    }

    private static BufferBuilder textured(ResourceLocation tex) {
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.setShaderTexture(0, tex);
        return Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
    }

    private static BufferBuilder plain() {
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        return Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
    }

    /** A colour dimmed toward black by k 0..1 (additive layers fade by darkening). */
    static int dim(int rgb, float k) {
        k = Math.max(0, Math.min(1, k));
        return (int) ((rgb >> 16 & 255) * k) << 16 | (int) ((rgb >> 8 & 255) * k) << 8 | (int) ((rgb & 255) * k);
    }

    private static float[] cross(float[] a, float[] b) {
        return new float[] {a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0]};
    }

    private static float[] norm(float[] a) {
        float l = (float) Math.sqrt(a[0] * a[0] + a[1] * a[1] + a[2] * a[2]);
        return new float[] {a[0] / l, a[1] / l, a[2] / l};
    }

    /** A camera-facing square sprite of half-size s at direction d. */
    private static void sprite(BufferBuilder buf, Matrix4f m, float dx, float dy, float dz, float s, int rgb) {
        float[] d = {dx, dy, dz};
        float[] up0 = Math.abs(dy) > .99f ? new float[] {0, 0, 1} : new float[] {0, 1, 0};
        float[] r = norm(cross(d, up0)), u = cross(r, d);
        int cr = rgb >> 16 & 255, cg = rgb >> 8 & 255, cb = rgb & 255;
        float px = dx * R, py = dy * R, pz = dz * R;
        float[][] k = {{-1, -1}, {1, -1}, {1, 1}, {-1, 1}};
        for (float[] c : k)
            buf.addVertex(m, px + (r[0] * c[0] + u[0] * c[1]) * s, py + (r[1] * c[0] + u[1] * c[1]) * s,
                            pz + (r[2] * c[0] + u[2] * c[1]) * s)
                    .setUv(c[0] < 0 ? 0 : 1, c[1] < 0 ? 1 : 0).setColor(cr, cg, cb, 255);
    }

    /** A thin glowing line between two sky directions. */
    private static void line(BufferBuilder buf, Matrix4f m, float[] a, float[] b, float w, int rgb) {
        float[] pa = {a[0] * R, a[1] * R, a[2] * R}, pb = {b[0] * R, b[1] * R, b[2] * R};
        float[] along = {pb[0] - pa[0], pb[1] - pa[1], pb[2] - pa[2]};
        float[] mid = {pa[0] + pb[0], pa[1] + pb[1], pa[2] + pb[2]};
        float[] side = norm(cross(along, mid));
        int cr = rgb >> 16 & 255, cg = rgb >> 8 & 255, cb = rgb & 255;
        buf.addVertex(m, pa[0] - side[0] * w, pa[1] - side[1] * w, pa[2] - side[2] * w).setColor(cr, cg, cb, 255);
        buf.addVertex(m, pa[0] + side[0] * w, pa[1] + side[1] * w, pa[2] + side[2] * w).setColor(cr, cg, cb, 255);
        buf.addVertex(m, pb[0] + side[0] * w, pb[1] + side[1] * w, pb[2] + side[2] * w).setColor(cr, cg, cb, 255);
        buf.addVertex(m, pb[0] - side[0] * w, pb[1] - side[1] * w, pb[2] - side[2] * w).setColor(cr, cg, cb, 255);
    }

    // ---------------------------------------------------------------- layers

    static int domeColour(float elevation) {
        int i = 0;
        while (i < DOME_EL.length - 2 && elevation > DOME_EL[i + 1]) i++;
        float t = Math.max(0, Math.min(1, (elevation - DOME_EL[i]) / (DOME_EL[i + 1] - DOME_EL[i])));
        int a = DOME_RGB[i], b = DOME_RGB[i + 1];
        int r = (int) ((a >> 16 & 255) + ((b >> 16 & 255) - (a >> 16 & 255)) * t);
        int g = (int) ((a >> 8 & 255) + ((b >> 8 & 255) - (a >> 8 & 255)) * t);
        int bl = (int) ((a & 255) + ((b & 255) - (a & 255)) * t);
        return r << 16 | g << 8 | bl;
    }

    private static void drawDome(Matrix4f m) {
        BufferBuilder buf = plain();
        for (int r = 0; r < DOME_EL.length - 1; r++) {
            float e0 = DOME_EL[r], e1 = DOME_EL[r + 1];
            int c0 = domeColour(e0), c1 = domeColour(e1);
            for (int s = 0; s < SEGMENTS; s++) {
                float a0 = 360f * s / SEGMENTS, a1 = 360f * (s + 1) / SEGMENTS;
                vertex(buf, m, SkyChart.dir(a0, e0), c0);
                vertex(buf, m, SkyChart.dir(a1, e0), c0);
                vertex(buf, m, SkyChart.dir(a1, e1), c1);
                vertex(buf, m, SkyChart.dir(a0, e1), c1);
            }
        }
        draw(buf);
    }

    private static void vertex(BufferBuilder buf, Matrix4f m, float[] d, int rgb) {
        buf.addVertex(m, d[0] * R, d[1] * R, d[2] * R).setColor(rgb >> 16 & 255, rgb >> 8 & 255, rgb & 255, 255);
    }

    /** The nebula texture on a sphere: u = azimuth / 360, v = (90 - elevation) / 180 (as in make_sky.py). */
    private static final int NEB_RINGS = 18, NEB_SEGS = 48;
    /** The nebula sphere's corners (x, y, z, u, v), worked out once. */
    private static final float[] NEBULA_QUADS = nebulaQuads();

    private static float[] nebulaQuads() {
        float[] out = new float[NEB_RINGS * NEB_SEGS * 4 * 5];
        int o = 0;
        for (int r = 0; r < NEB_RINGS; r++) {
            float e0 = 90 - 180f * r / NEB_RINGS, e1 = 90 - 180f * (r + 1) / NEB_RINGS;
            for (int s = 0; s < NEB_SEGS; s++) {
                float a0 = 360f * s / NEB_SEGS, a1 = 360f * (s + 1) / NEB_SEGS;
                float[][] corners = {{a0, e0}, {a1, e0}, {a1, e1}, {a0, e1}};
                for (float[] c : corners) {
                    float[] d = SkyChart.dir(c[0], c[1]);
                    out[o++] = d[0] * R;
                    out[o++] = d[1] * R;
                    out[o++] = d[2] * R;
                    out[o++] = c[0] / 360f;
                    out[o++] = (90 - c[1]) / 180f;
                }
            }
        }
        return out;
    }

    /** The nebula texture on a sphere: u = azimuth / 360, v = (90 - elevation) / 180 (as in make_sky.py). */
    private static void drawNebula(Matrix4f m) {
        BufferBuilder buf = textured(NEBULA);
        float[] q = NEBULA_QUADS;
        for (int o = 0; o < q.length; o += 5)
            buf.addVertex(m, q[o], q[o + 1], q[o + 2]).setUv(q[o + 3], q[o + 4]).setColor(255, 255, 255, 255);
        draw(buf);
    }

    private static void drawStars(Matrix4f m, float ticks, boolean reduced) {
        BufferBuilder buf = textured(STAR);
        float[] q = STAR_QUADS;
        for (int i = 0, n = STARS.size(); i < n; i++) {
            SkyChart.Star s = STARS.get(i);
            float k = reduced ? .9f : SkyChart.twinkle(s.phase(), ticks, s.size());
            int c = dim(s.colour(), k * (.45f + .4f * Math.min(1, s.size())));
            int cr = c >> 16 & 255, cg = c >> 8 & 255, cb = c & 255;
            int o = i * 12;
            buf.addVertex(m, q[o], q[o + 1], q[o + 2]).setUv(0, 1).setColor(cr, cg, cb, 255);
            buf.addVertex(m, q[o + 3], q[o + 4], q[o + 5]).setUv(1, 1).setColor(cr, cg, cb, 255);
            buf.addVertex(m, q[o + 6], q[o + 7], q[o + 8]).setUv(1, 0).setColor(cr, cg, cb, 255);
            buf.addVertex(m, q[o + 9], q[o + 10], q[o + 11]).setUv(0, 0).setColor(cr, cg, cb, 255);
        }
        draw(buf);
    }

    private static void drawFigures(Matrix4f m, float ticks) {
        float breathe = .7f + .3f * (float) Math.sin(ticks * .02f);
        BufferBuilder lines = plain();
        for (SkyChart.Figure f : FIGURES)
            for (int[] l : f.lines()) line(lines, m, f.stars()[l[0]], f.stars()[l[1]], .09f, dim(GOLD, .28f * breathe));
        draw(lines);
        BufferBuilder buf = textured(STAR);
        for (int i = 0; i < FIGURES.size(); i++) {
            SkyChart.Figure f = FIGURES.get(i);
            for (int j = 0; j < f.stars().length; j++) {
                float[] d = f.stars()[j];
                float k = SkyChart.twinkle(i * 1.7f + j, ticks, 1);
                sprite(buf, m, d[0], d[1], d[2], 1.35f, dim(0xFFF0CC, k));
                sprite(buf, m, d[0], d[1], d[2], 3.2f, dim(GOLD, .22f * k));
            }
        }
        draw(buf);
    }

    /** A pale gold halo round the pole, with a bead for each sign. */
    private static void drawHalo(Matrix4f m, float ticks) {
        float el = 78, w = .22f;
        BufferBuilder buf = plain();
        int segs = 120;
        for (int s = 0; s < segs; s++) {
            float a0 = 360f * s / segs, a1 = 360f * (s + 1) / segs;
            float glow = .42f + .12f * (float) Math.sin(Math.toRadians(a0 * 3) + ticks * .01f);
            int c = dim(0xFFD98A, glow);
            vertex(buf, m, SkyChart.dir(a0, el - w), c);
            vertex(buf, m, SkyChart.dir(a1, el - w), c);
            vertex(buf, m, SkyChart.dir(a1, el + w), c);
            vertex(buf, m, SkyChart.dir(a0, el + w), c);
        }
        draw(buf);
        BufferBuilder beads = textured(STAR);
        for (int k = 0; k < 12; k++) {
            float[] d = SkyChart.dir(k * 30 + 15, el);
            sprite(beads, m, d[0], d[1], d[2], 1.6f, dim(0xFFE6B0, .7f));
        }
        draw(beads);
    }

    /** One falling star every so often, in a fixed spot for each window of time so it reads as one streak. */
    private static void drawFallingStar(Matrix4f m, float ticks) {
        int window = (int) (ticks / 160);
        float t = (ticks - window * 160) / 30f;          // a streak lasts 30 ticks, then the sky rests
        if (t > 1 || (window * 2654435761L & 3) != 0) return;
        long h = window * 0x9E3779B97F4A7C15L;
        float az = (h >>> 40) % 360, el = 25 + (h >>> 20) % 45;
        float[] a = SkyChart.dir(az, el), b = SkyChart.dir(az + 14, el - 9);
        float[] head = lerp(a, b, t), tail = lerp(a, b, Math.max(0, t - .35f));
        float fade = (float) Math.sin(Math.PI * t);
        BufferBuilder buf = plain();
        line(buf, m, tail, head, .12f, dim(0xFFF4E0, .8f * fade));
        draw(buf);
        BufferBuilder glow = textured(STAR);
        sprite(glow, m, head[0], head[1], head[2], 1.4f, dim(0xFFFFFF, fade));
        draw(glow);
    }

    private static float[] lerp(float[] a, float[] b, float t) {
        return norm(new float[] {a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t, a[2] + (b[2] - a[2]) * t});
    }
}
