package com.arcaneguilds.magic.client;

import com.arcaneguilds.core.ArcaneGuilds;
import com.arcaneguilds.magic.client.fx.Materials;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/**
 * Round 3 of the power-up looks (Evan picked "Big anime aura + body changes", Dec 13): a tall flame aura that
 * surrounds the mage like the show's, standing behind them and always turned to the camera, so the body is
 * outlined in it and its tongues stream up past the head. Light power-ups glow (drawn additively, with a hotter
 * inner layer); Shadow Drive and God Slayers burn dark, with a coloured rim round the dark flame. It flares
 * bigger and brighter while the power-up erupts. The texture is 8 looping frames (tools/art/fx/make_powerup_skins.py).
 */
final class PowerUpAura {
    private PowerUpAura() {}

    private static final ResourceLocation AURA = ArcaneGuilds.id("textures/entity/powerup/aura.png");
    private static final int FRAMES = 8;
    /** Blocks: the aura's width and height, and how far behind the mage (away from the camera) it stands. */
    private static final double WIDTH = 2.0, HEIGHT = 3.1, BEHIND = .35;

    static void render(PoseStack pose, Vec3 camera, float partial) {
        var mc = Minecraft.getInstance();
        if (mc.level == null) return;
        var buffers = mc.renderBuffers().bufferSource();
        boolean[] drew = {false};
        long now = mc.level.getGameTime();
        LedgerEffects.eachPowerUp((attachment, owner) -> {
            var entity = mc.level.getEntity(owner);
            if (entity == null || entity.isInvisible()) return;
            if (entity == mc.getCameraEntity() && mc.options.getCameraType().isFirstPerson()) return;
            double erupt = now + partial - attachment.eruptAt;
            float time = now + partial;
            int tint = WardrobeClient.auraTint(owner, attachment.move.fx().resolvedTint(now, MagicFx.school(attachment.move).primary));
            // Evan's pick 2 (Dec 13): the flames stream back against the way the mage moves; the aura's top
            // trails behind them (position change: other players' velocity isn't synced to this client).
            double lean = 7;
            leanX = clamp((entity.xo - entity.getX()) * lean);
            leanZ = clamp((entity.zo - entity.getZ()) * lean);
            draw(pose, buffers, attachment.preset, tint, entity.getPosition(partial).subtract(camera), time, erupt);
            drew[0] = true;
        });
        if (drew[0]) buffers.endBatch();
    }

    private static void draw(PoseStack pose, net.minecraft.client.renderer.MultiBufferSource buffers, String preset,
                             int tint, Vec3 at, float time, double erupt) {
        // Ease the eruption flare off over the first second and a half.
        float flare = erupt >= 0 && erupt < 30 ? (float) (1 - erupt / 30.0) : 0;
        float size = 1 + .35f * flare;
        float pulse = (float) (.88 + .12 * Math.sin(time * .19));
        int frame = (int) (time * .45f) % FRAMES;
        int core = Materials.lighten(tint, .6f);
        var glow = buffers.getBuffer(RenderType.eyes(AURA));
        switch (preset) {
            case "arcaneguilds:white_drive" -> {
                quad(pose, glow, false, at, size, frame, 0xFFD86B, pulse * (1 + flare));
                quad(pose, glow, false, at, size * .8f, frame + 3, 0xFFFDF2, pulse * .8f * (1 + flare));
            }
            case "arcaneguilds:shadow_drive" -> {
                quad(pose, glow, false, at, size * 1.06f, frame, Materials.lighten(tint, .1f), pulse * .55f * (1 + flare));
                quad(pose, buffers.getBuffer(RenderType.entityTranslucent(AURA)), true, at, size, frame + 2,
                        Materials.darken(tint, .6f), .85f);
            }
            case "arcaneguilds:god_slayer_state" -> {
                // God Slayers' black flame: a dark aura with the element's colour burning round its edge.
                quad(pose, glow, false, at, size * 1.08f, frame, tint, pulse * .9f * (1 + flare));
                quad(pose, buffers.getBuffer(RenderType.entityTranslucent(AURA)), true, at, size, frame + 4, 0x0C0810,
                        .9f);
            }
            case "arcaneguilds:demonization" -> {
                quad(pose, glow, false, at, size, frame, tint, pulse * (1 + flare));
                quad(pose, glow, false, at, size * .78f, frame + 5, 0xE9FBFF, pulse * .6f * (1 + flare));
            }
            case "arcaneguilds:lightning_flame_mode" -> {
                // Blazing orange-red flame wrapped around crackling golden lightning.
                quad(pose, glow, false, at, size * 1.06f, frame, 0xFF6B1A, pulse * (1 + flare));
                quad(pose, glow, false, at, size * .82f, frame + 3, 0xFFE65C, pulse * .9f * (1 + flare));
                if (flare > 0) quad(pose, glow, false, at, size * .64f, frame + 6, 0xFFFBE0, flare * .8f);
            }
            case "arcaneguilds:iron_shadow_mode" -> {
                // Forged steel-violet iron rim around a dense shadow plume.
                quad(pose, glow, false, at, size * 1.06f, frame, 0x8A96B4, pulse * .7f * (1 + flare));
                quad(pose, buffers.getBuffer(RenderType.entityTranslucent(AURA)), true, at, size * 1.02f, frame + 2,
                        0x110B1A, .88f);
                quad(pose, glow, false, at, size * .86f, frame + 5, 0x7A5EB0, pulse * .45f * (1 + flare));
            }
            case "arcaneguilds:white_shadow_mode" -> {
                // Twin-tone light and void shadow, slightly offset so both read clearly side by side.
                quad(pose, glow, false, at, size * 1.04f, frame, 0xFFF4D0, pulse * .92f * (1 + flare));
                quad(pose, buffers.getBuffer(RenderType.entityTranslucent(AURA)), true, at, size * 1.02f, frame + 4,
                        0x120B1F, .84f);
            }
            case "arcaneguilds:star_dress" -> {
                // Starlight: a soft gold glow with the sign's colour, quiet enough to see the outfit.
                quad(pose, glow, false, at, size * .95f, frame, tint, pulse * .4f * (1 + 2 * flare));
                quad(pose, glow, false, at, size * .7f, frame + 3, 0xFFE9A0, pulse * .3f * (1 + 2 * flare));
            }
            default -> {
                // Dragon Force and the dual modes: the element's colour with a white-hot heart.
                quad(pose, glow, false, at, size, frame, tint, pulse * (1 + flare));
                quad(pose, glow, false, at, size * .78f, frame + 3, core, pulse * .75f * (1 + flare));
            }
        }
    }

    /**
     * One aura sheet: upright, turned round the vertical to face the camera, standing behind the mage. Additive
     * layers fade by colour; blended (dark) ones keep their colour and fade by alpha. Both windings are written, so
     * culling never hides it.
     */
    private static void quad(PoseStack pose, VertexConsumer out, boolean blended, Vec3 at, float size, int frame,
                             int rgb, float strength) {
        double fx = at.x, fz = at.z, len = Math.sqrt(fx * fx + fz * fz);
        if (len < 1e-4) return;
        fx /= len;
        fz /= len;
        double rx = -fz, rz = fx, half = WIDTH * size / 2;
        double cx = at.x + fx * BEHIND, cz = at.z + fz * BEHIND, y0 = at.y - .05 * size, y1 = y0 + HEIGHT * size;
        float v0 = (frame % FRAMES) / (float) FRAMES, v1 = v0 + 1f / FRAMES;
        float k = Math.max(0, Math.min(1, strength));
        int colour = blended ? Math.round(k * 255) << 24 | (rgb & 0xFFFFFF) : 0xFF000000 | scale(rgb, k);
        Matrix4f m = pose.last().pose();
        float ax = (float) (cx - rx * half), az = (float) (cz - rz * half);
        float bx = (float) (cx + rx * half), bz = (float) (cz + rz * half);
        float lo = (float) y0, hi = (float) y1;
        // The top leans back with movement.
        float tx = (float) (leanX * size), tz = (float) (leanZ * size);
        vertex(out, m, ax, lo, az, colour, 0, v1);
        vertex(out, m, bx, lo, bz, colour, 1, v1);
        vertex(out, m, bx + tx, hi, bz + tz, colour, 1, v0);
        vertex(out, m, ax + tx, hi, az + tz, colour, 0, v0);
        vertex(out, m, ax + tx, hi, az + tz, colour, 0, v0);
        vertex(out, m, bx + tx, hi, bz + tz, colour, 1, v0);
        vertex(out, m, bx, lo, bz, colour, 1, v1);
        vertex(out, m, ax, lo, az, colour, 0, v1);
    }

    private static void vertex(VertexConsumer out, Matrix4f m, float x, float y, float z, int colour, float u, float v) {
        out.addVertex(m, x, y, z).setColor(colour).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightTexture.FULL_BRIGHT).setNormal(0, 1, 0);
    }

    private static double leanX, leanZ;

    private static double clamp(double v) {
        return Math.max(-.7, Math.min(.7, v));
    }

    private static int scale(int rgb, float k) {
        int r = (int) (((rgb >> 16) & 255) * k), g = (int) (((rgb >> 8) & 255) * k), b = (int) ((rgb & 255) * k);
        return r << 16 | g << 8 | b;
    }
}
