package com.arcaneguilds.world.spirit.client;

import com.arcaneguilds.magic.client.fx.FxRenderTypes;
import com.arcaneguilds.magic.client.fx.MeshFx;
import com.arcaneguilds.world.spirit.SkyChart;
import com.arcaneguilds.world.spirit.ZodiacRules;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import org.joml.Matrix4f;

import java.util.List;

/**
 * The twelve signs in the Spirit World's sky: each constellation traced in gold, its round seal above it in the sign's
 * own colour, and the gold halo with its twelve beads.
 *
 * <p>They are not part of the sky pass ({@link SpiritSky}). Shader packs throw the game's sky away and draw their own, and
 * the signs went with it. So they are drawn where spells are, after the world, with the same kind of render type, far
 * behind everything that is loaded: islands and builds still stand in front of them, and no pack paints over them.
 * They turn with the same chart. Client only.
 */
public final class SpiritSigns {
    private SpiritSigns() {}

    private static final List<SkyChart.Figure> FIGURES = SkyChart.figures();
    private static final int GOLD = 0xFFD27A, WARM = 0xFFF3D2, STAR = 12, LINE = 13, CELLS = 4;
    /** Sizes in degrees across the sky, halved. */
    private static final float BIG_STAR = 2.1f, THREAD = .62f, HALO = 1.1f;

    private static BufferBuilder buf;
    private static Matrix4f at;
    private static float far;

    /** Draws the signs, when the camera is in the Spirit World. {@code pose} is the one spells are drawn with. */
    public static void render(PoseStack pose, float partial) {
        if (!SpiritSky.active()) return;
        long start = System.nanoTime();
        var mc = Minecraft.getInstance();
        float ticks = mc.level.getGameTime() + partial;
        boolean still = com.arcaneguilds.magic.client.LedgerEffects.low();
        far = Math.max(8, mc.options.getEffectiveRenderDistance()) * 16 * 1.6f;          // past all land, well inside the view's end
        at = new Matrix4f(pose.last().pose()).rotate(Axis.XP.rotationDegrees(SkyChart.POLE_TILT))
                .rotate(Axis.YP.rotationDegrees(-SkyChart.turn(ticks)));
        buf = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR_TEX_LIGHTMAP);
        for (int k = 0; k < FIGURES.size(); k++) figure(k, ticks, still);
        halo(ticks, still);
        var mesh = buf.build();
        buf = null;
        if (mesh != null) {
            float fog = RenderSystem.getShaderFogStart();
            RenderSystem.setShaderFogStart(Float.MAX_VALUE);                              // stars don't fade into the distance
            FxRenderTypes.SKY_SIGNS.draw(mesh);
            RenderSystem.setShaderFogStart(fog);
        }
        SpiritSky.spent(System.nanoTime() - start);
    }

    private static void figure(int k, float ticks, boolean still) {
        SkyChart.Figure f = FIGURES.get(k);
        float breathe = still ? .9f : .8f + .2f * (float) Math.sin(ticks * .02f + k * .9f);
        int tint = mix(ZodiacRules.COLOURS[k], GOLD, .35f);
        for (int[] l : f.lines()) thread(f.stars()[l[0]], f.stars()[l[1]], THREAD, SpiritSky.dim(GOLD, .75f * breathe));
        for (int j = 0; j < f.stars().length; j++) {
            float shine = still ? .95f : SkyChart.twinkle(k * 1.7f + j, ticks, 1);
            sprite(f.stars()[j], BIG_STAR * (j % 3 == 0 ? 1.25f : 1), STAR, SpiritSky.dim(WARM, shine));
            sprite(f.stars()[j], BIG_STAR * 1.7f, STAR, SpiritSky.dim(tint, .45f * shine));
        }
        sprite(SkyChart.dir(SkyChart.azimuth(k), SkyChart.SEAL_ELEVATION), SkyChart.SEAL_SIZE, k, SpiritSky.dim(tint, .95f * breathe));
    }

    /** A gold ring round the pole, with a bead for each sign in its colour. */
    private static void halo(float ticks, boolean still) {
        int segs = 72;
        for (int s = 0; s < segs; s++) {
            float a = 360f * s / segs, glow = still ? .6f : .6f + .15f * (float) Math.sin(Math.toRadians(a * 3) + ticks * .01f);
            thread(SkyChart.dir(a, SkyChart.HALO_ELEVATION), SkyChart.dir(a + 360f / segs, SkyChart.HALO_ELEVATION), HALO, SpiritSky.dim(GOLD, glow));
        }
        for (int k = 0; k < 12; k++)
            sprite(SkyChart.dir(SkyChart.azimuth(k), SkyChart.HALO_ELEVATION), 2.4f, STAR, mix(ZodiacRules.COLOURS[k], WARM, .5f));
    }

    static int mix(int a, int b, float t) {
        return SpiritSky.dim(a, 1 - t) + SpiritSky.dim(b, t);
    }

    // ---- quads ----

    /** A square facing the camera, {@code size} degrees from its middle to its side, showing one cell of the sheet. */
    private static void sprite(float[] d, float size, int cell, int rgb) {
        float[] r = SpiritSky.norm(SpiritSky.cross(d, Math.abs(d[1]) > .99f ? new float[] {0, 0, 1} : new float[] {0, 1, 0})), u = SpiritSky.cross(r, d);
        float s = (float) Math.tan(Math.toRadians(size));
        corner(d, r, u, -s, -s, cell, 0, 1, rgb);
        corner(d, r, u, s, -s, cell, 1, 1, rgb);
        corner(d, r, u, s, s, cell, 1, 0, rgb);
        corner(d, r, u, -s, s, cell, 0, 0, rgb);
    }

    /** A soft thread of light between two points of the sky. */
    private static void thread(float[] a, float[] b, float size, int rgb) {
        float[] along = {b[0] - a[0], b[1] - a[1], b[2] - a[2]}, mid = {a[0] + b[0], a[1] + b[1], a[2] + b[2]};
        float[] side = SpiritSky.norm(SpiritSky.cross(along, mid));
        float s = (float) Math.tan(Math.toRadians(size));
        corner(a, side, side, -s, 0, LINE, 0, 0, rgb);
        corner(a, side, side, s, 0, LINE, 0, 1, rgb);
        corner(b, side, side, s, 0, LINE, 1, 1, rgb);
        corner(b, side, side, -s, 0, LINE, 1, 0, rgb);
    }

    private static void corner(float[] d, float[] r, float[] u, float x, float y, int cell, float cu, float cv, int rgb) {
        float in = .004f;                                                                  // a texel in, so cells don't bleed into each other
        buf.addVertex(at, (d[0] + r[0] * x + u[0] * y) * far, (d[1] + r[1] * x + u[1] * y) * far, (d[2] + r[2] * x + u[2] * y) * far)
                .setColor(rgb >> 16 & 255, rgb >> 8 & 255, rgb & 255, 255)
                .setUv((cell % CELLS + in + cu * (1 - 2 * in)) / CELLS, (cell / CELLS + in + cv * (1 - 2 * in)) / CELLS)
                .setLight(MeshFx.FULL_BRIGHT);
    }
}
