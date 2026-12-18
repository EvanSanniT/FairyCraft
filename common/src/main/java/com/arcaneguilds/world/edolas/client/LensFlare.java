package com.arcaneguilds.world.edolas.client;

import com.arcaneguilds.core.ArcaneGuilds;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector4f;

/**
 * Edolas lens flare: when the camera looks toward the sun, a line of soft aperture ghosts, a rainbow ring and
 * a wide horizontal streak cross the screen, like a camera lens in an anime film. It fades as the sun leaves
 * the middle of the view, is hidden while terrain (or leaves) block the sun, and warms toward orange at sunset.
 * {@link EdolasSky} records the sun's screen position each frame; this draws it over the world, under the HUD.
 * Client only.
 */
public final class LensFlare {
    public static final ResourceLocation TEXTURE = ArcaneGuilds.id("textures/environment/edolas_sky_flare.png");

    /** Ghosts: place on the line (0 = sun, 1 = screen centre, 2 = mirrored), size (share of screen height), tile, colour, strength. */
    static final float[][] GHOSTS = {
            {.22f, .07f, 0, 0x9FFFE0, .30f},
            {.48f, .03f, 1, 0xC8A0FF, .50f},
            {.70f, .11f, 1, 0x60E0B0, .22f},
            {1.10f, .045f, 0, 0xFFE0A0, .40f},
            {1.32f, .20f, 2, 0xFFFFFF, .30f},
            {1.58f, .035f, 1, 0x80FFD0, .55f},
            {1.90f, .14f, 0, 0x7088FF, .18f}};
    /** Past this distance from the centre (in half screen heights) there is no flare. */
    static final float REACH = 1.7f;
    private static final float TEST_RANGE = 256;

    private static boolean captured;
    private static float sunX, sunY, strength, visible;
    private static int sunColour = 0xFFFFFF;
    private static long last;

    private LensFlare() {}

    /** How strong the flare is with the sun this far from the screen centre (in half screen heights). */
    public static float falloff(float distance) {
        float t = Math.max(0, 1 - distance / REACH);
        return t * t;
    }

    /** Where a ghost sits on the line from the sun through the centre. */
    public static float[] ghostAt(float sunX, float sunY, float centreX, float centreY, float k) {
        return new float[] {sunX + (centreX - sunX) * k, sunY + (centreY - sunY) * k};
    }

    /** Called from {@link EdolasSky#render} each frame with that frame's matrices. */
    static void capture(Matrix4f modelView, Matrix4f projection, float[] sun, float sunUp, int colour) {
        Vector4f v = new Vector4f(sun[0] * 100, sun[1] * 100, sun[2] * 100, 1);
        modelView.transform(v);
        projection.transform(v);
        captured = v.w > 0 && sunUp > 0;
        if (!captured) return;
        sunX = v.x / v.w;
        sunY = v.y / v.w;
        strength = sunUp;
        sunColour = colour;
    }

    /** Hooked to the HUD; drawn first, so the HUD stays on top. */
    public static void draw(GuiGraphics g) {
        var mc = Minecraft.getInstance();
        boolean show = captured && mc.level != null && mc.player != null;
        captured = false;  // the sky must record the sun again next frame
        float target = 0;
        if (show && Math.abs(sunX) < 2.5f && Math.abs(sunY) < 2.5f) {
            var camera = mc.gameRenderer.getMainCamera();
            if (camera.getFluidInCamera() == FogType.NONE) {
                Vec3 from = camera.getPosition();
                float[] s = EdolasSky.sun(mc.level.getTimeOfDay(1F));
                Vec3 to = from.add(s[0] * TEST_RANGE, s[1] * TEST_RANGE, s[2] * TEST_RANGE);
                var hit = mc.level.clip(new ClipContext(from, to, ClipContext.Block.VISUAL, ClipContext.Fluid.ANY, mc.player));
                target = hit.getType() == HitResult.Type.MISS ? 1 : 0;
            }
        }
        long now = System.nanoTime();
        float dt = last == 0 ? 1 : Math.min(1, (now - last) / 1e9f);
        last = now;
        visible += (target - visible) * (1 - (float) Math.exp(-dt * 12));  // quick but not a pop
        if (!show || visible < .01f) return;

        int w = g.guiWidth(), h = g.guiHeight();
        float sx = (sunX + 1) / 2 * w, sy = (1 - sunY) / 2 * h, cx = w / 2f, cy = h / 2f;
        float dist = (float) Math.hypot(sx - cx, sy - cy) / (h / 2f);
        float k = visible * strength * falloff(dist) * (com.arcaneguilds.magic.client.LedgerEffects.low() ? .5f : 1f);
        if (k < .01f) return;

        g.flush();
        RenderSystem.enableBlend();
        RenderSystem.blendFunc(GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ONE);
        RenderSystem.disableDepthTest();
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        Matrix4f m = g.pose().last().pose();

        RenderSystem.setShaderTexture(0, TEXTURE);
        BufferBuilder buf = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        float centred = Math.max(0, 1 - dist / .6f);  // a soft veil when looking straight at the sun
        quad(buf, m, sx, sy, h * .7f, h * .7f, 3, 4, tint(0xFFFFFF, k * .30f * centred));
        quad(buf, m, sx, sy, w * .55f, h * .022f, 3, 4, tint(0xBFFFF0, k * .55f));  // a soft level lens streak
        for (float[] gh : GHOSTS) {
            float[] p = ghostAt(sx, sy, cx, cy, gh[0]);
            float r = gh[1] * h;
            quad(buf, m, p[0], p[1], r, r, (int) gh[2], 4, tint((int) gh[3], k * gh[4] * 1.4f));
        }
        draw(buf);

        RenderSystem.enableDepthTest();
        RenderSystem.defaultBlendFunc();
    }

    /** The ghost colour, warmed by the sun's colour, faded by strength (additive: darker is fainter). */
    private static int tint(int rgb, float strength) {
        int a = (int) (255 * Math.max(0, Math.min(1, strength)));
        int r = (rgb >> 16 & 255) * (sunColour >> 16 & 255) / 255, gr = (rgb >> 8 & 255) * (sunColour >> 8 & 255) / 255,
                b = (rgb & 255) * (sunColour & 255) / 255;
        return EdolasSky.fade(r << 16 | gr << 8 | b, a);
    }

    private static void quad(BufferBuilder buf, Matrix4f m, float x, float y, float hw, float hh, int tile, int tiles, int rgb) {
        int r = rgb >> 16 & 255, gr = rgb >> 8 & 255, b = rgb & 255;
        float u0 = tile / (float) tiles, u1 = (tile + 1) / (float) tiles;
        buf.addVertex(m, x - hw, y + hh, 0).setUv(u0, 1).setColor(r, gr, b, 255);
        buf.addVertex(m, x + hw, y + hh, 0).setUv(u1, 1).setColor(r, gr, b, 255);
        buf.addVertex(m, x + hw, y - hh, 0).setUv(u1, 0).setColor(r, gr, b, 255);
        buf.addVertex(m, x - hw, y - hh, 0).setUv(u0, 0).setColor(r, gr, b, 255);
    }

    private static void draw(BufferBuilder buf) {
        MeshData mesh = buf.build();
        if (mesh != null) BufferUploader.drawWithShader(mesh);
    }
}
