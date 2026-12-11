package com.arcaneguilds.world.edolas.client;

import com.arcaneguilds.core.ArcaneGuilds;
import com.arcaneguilds.world.edolas.Edolas;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.math.Axis;
import net.minecraft.client.GraphicsStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;

/**
 * Edolas sky bodies, drawn after the vanilla sky (sun, stars) by a {@code LevelRenderer.renderSky} hook
 * on each loader. One great pale moon, three small coloured moons and a faint ringed planet ride the
 * sky dome with the sun, each on its own tilted arc, so some are up at any time of day.
 * Client only; the server never loads this class.
 */
public final class EdolasSky {
    public static final ResourceLocation TEXTURE = ArcaneGuilds.id("textures/environment/edolas_sky.png");

    /** Order matches the tiles in tools/art/edolas/make_sky.py. */
    public enum Body {
        //            half-size, phase°, tilt°, day alpha, night alpha, planet layer
        GREAT_MOON(34, 210, 8, .80f, 1f, false),
        LAVENDER_MOON(12, 40, 25, .85f, 1f, false),
        AMBER_MOON(9, -45, -20, .85f, 1f, false),
        BLUE_MOON(11, 150, 12, .85f, 1f, false),
        RINGED_PLANET(22, -20, 55, .28f, .40f, true);

        final float size, phase, tilt, dayAlpha, nightAlpha;
        final boolean planet;

        Body(float size, float phase, float tilt, float dayAlpha, float nightAlpha, boolean planet) {
            this.size = size; this.phase = phase; this.tilt = tilt;
            this.dayAlpha = dayAlpha; this.nightAlpha = nightAlpha; this.planet = planet;
        }
    }

    private static final int TILES = Body.values().length;
    private static long frames, nanos;

    private EdolasSky() {}

    /** Reduced motion or Fast graphics drops the planet layer (PLAN.md E1.2). */
    public static boolean planetLayer(boolean reducedMotion, boolean fastGraphics) {
        return !reducedMotion && !fastGraphics;
    }

    /** Height of a body above the horizon, -1..1, at a vanilla time of day (0 = noon). */
    public static float altitude(Body body, float timeOfDay) {
        double a = Math.toRadians(timeOfDay * 360 + body.phase);
        return (float) (Math.cos(a) * Math.cos(Math.toRadians(body.tilt)));
    }

    public static void render(Matrix4f frustum, float partialTick) {
        var mc = Minecraft.getInstance();
        var level = mc.level;
        if (level == null || level.dimension() != Edolas.LEVEL) return;
        float clear = 1 - level.getRainLevel(partialTick);
        if (clear <= 0) return;
        long start = System.nanoTime();
        float timeOfDay = level.getTimeOfDay(partialTick);
        float night = Math.min(1, level.getStarBrightness(partialTick) * 2);
        boolean planets = planetLayer(com.arcaneguilds.magic.client.LedgerEffects.low(),
                mc.options.graphicsMode().get() == GraphicsStatus.FAST);

        PoseStack pose = new PoseStack();
        pose.mulPose(frustum);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.depthMask(false);
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.setShaderTexture(0, TEXTURE);
        RenderSystem.setShaderColor(1, 1, 1, 1);
        BufferBuilder buf = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        for (Body body : Body.values()) {
            if (body.planet && !planets) continue;
            int alpha = (int) (255 * clear * (body.dayAlpha + (body.nightAlpha - body.dayAlpha) * night));
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(-90));
            pose.mulPose(Axis.ZP.rotationDegrees(body.tilt));
            pose.mulPose(Axis.XP.rotationDegrees(timeOfDay * 360 + body.phase));
            Matrix4f m = pose.last().pose();
            float s = body.size, u0 = body.ordinal() / (float) TILES, u1 = (body.ordinal() + 1) / (float) TILES;
            buf.addVertex(m, -s, 100, -s).setUv(u0, 0).setColor(255, 255, 255, alpha);
            buf.addVertex(m, s, 100, -s).setUv(u1, 0).setColor(255, 255, 255, alpha);
            buf.addVertex(m, s, 100, s).setUv(u1, 1).setColor(255, 255, 255, alpha);
            buf.addVertex(m, -s, 100, s).setUv(u0, 1).setColor(255, 255, 255, alpha);
            pose.popPose();
        }
        BufferUploader.drawWithShader(buf.buildOrThrow());
        RenderSystem.depthMask(true);
        RenderSystem.disableBlend();
        RenderSystem.defaultBlendFunc();
        nanos += System.nanoTime() - start;
        frames++;
    }

    /** Average CPU cost of the sky bodies per frame, in milliseconds, since the last reset. */
    public static double averageMillis() {
        return frames == 0 ? 0 : nanos / 1e6 / frames;
    }

    public static long frames() {
        return frames;
    }

    public static void resetCost() {
        frames = 0;
        nanos = 0;
    }
}
