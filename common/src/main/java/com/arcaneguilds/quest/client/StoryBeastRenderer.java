package com.arcaneguilds.quest.client;

import com.arcaneguilds.quest.StoryBeast;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

/**
 * Low-poly blocky custom models for story beasts, demons, and dragons ({@link StoryBeast}), scaled to tower over the
 * player: {@code snow_vulcan}, {@code white_fur_alpha}, {@code hakobe_ape_king}, {@code lullaby_demon},
 * {@code ice_demon}, {@code giant_temple_rat}, {@code eclipse_dragon}, {@code dorma_anim}.
 */
public class StoryBeastRenderer extends EntityRenderer<StoryBeast> {
    private static final ResourceLocation WHITE = ResourceLocation.fromNamespaceAndPath("minecraft", "textures/misc/white.png");

    public StoryBeastRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        this.shadowRadius = 0.9f;
    }

    @Override
    public ResourceLocation getTextureLocation(StoryBeast entity) {
        return WHITE;
    }

    @Override
    public void render(StoryBeast e, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        String kind = e.look();
        float t = e.tickCount + partialTick;
        float bob = (float) Math.sin(t * 0.1f) * 0.06f;
        float stride = (float) Math.sin(e.walkAnimation.position(partialTick) * 0.6f) * e.walkAnimation.speed(partialTick) * 0.25f;
        VertexConsumer vc = buffers.getBuffer(RenderType.entitySolid(WHITE));

        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(180f - yaw));
        pose.translate(0, bob, 0);

        switch (kind) {
            case "snow_vulcan", "white_fur_alpha", "hakobe_ape_king" -> {
                float s = "hakobe_ape_king".equals(kind) ? 1.55f : "white_fur_alpha".equals(kind) ? 1.25f : 1.0f;
                int[] fur = "hakobe_ape_king".equals(kind) ? new int[]{218, 224, 236}
                        : "white_fur_alpha".equals(kind) ? new int[]{208, 228, 248}
                        : new int[]{226, 236, 244};
                int[] skin = new int[]{118, 126, 146};
                pose.scale(s, s, s);
                // Legs
                box(pose, vc, light, -0.45f, 0, -0.22f + stride, -0.10f, 0.85f, 0.22f + stride, fur);
                box(pose, vc, light, 0.10f, 0, -0.22f - stride, 0.45f, 0.85f, 0.22f - stride, fur);
                // Broad chest
                box(pose, vc, light, -0.62f, 0.80f, -0.40f, 0.62f, 1.90f, 0.40f, fur);
                // Heavy ape arms
                box(pose, vc, light, -0.98f, 0.55f, -0.22f - stride, -0.62f, 1.82f, 0.22f - stride, fur);
                box(pose, vc, light, 0.62f, 0.55f, -0.22f + stride, 0.98f, 1.82f, 0.22f + stride, fur);
                // Head + brow + glowing eyes + horns
                box(pose, vc, light, -0.34f, 1.85f, -0.32f, 0.34f, 2.42f, 0.32f, skin);
                box(pose, vc, light, -0.36f, 2.28f, -0.34f, 0.36f, 2.48f, 0.34f, fur);
                box(pose, vc, 0xF000F0, -0.22f, 2.08f, 0.31f, -0.10f, 2.18f, 0.35f, new int[]{255, 220, 72});
                box(pose, vc, 0xF000F0, 0.10f, 2.08f, 0.31f, 0.22f, 2.18f, 0.35f, new int[]{255, 220, 72});
                if (!"snow_vulcan".equals(kind)) {
                    box(pose, vc, light, -0.42f, 2.40f, -0.06f, -0.26f, 2.86f, 0.08f, new int[]{244, 232, 198});
                    box(pose, vc, light, 0.26f, 2.40f, -0.06f, 0.42f, 2.86f, 0.08f, new int[]{244, 232, 198});
                }
            }
            case "lullaby_demon" -> {
                // Towering ~5.0 block skeletal wood-and-bone cursed demon!
                int[] wood = {68, 52, 46}, bone = {216, 204, 184}, glow = {255, 58, 72};
                box(pose, vc, light, -0.35f, 0, -0.35f, 0.35f, 2.2f, 0.35f, wood); // tall root-pillar torso
                box(pose, vc, light, -0.85f, 2.0f, -0.55f, 0.85f, 3.6f, 0.55f, wood); // broad chest
                for (float ry = 2.2f; ry <= 3.3f; ry += 0.36f) {
                    box(pose, vc, light, -0.92f, ry, -0.60f, 0.92f, ry + 0.14f, 0.60f, bone); // rib bars
                }
                // Huge splayed skeletal arms
                box(pose, vc, light, -1.95f, 1.4f, -0.22f, -0.85f, 3.4f, 0.22f, wood);
                box(pose, vc, light, 0.85f, 1.4f, -0.22f, 1.95f, 3.4f, 0.22f, wood);
                // Flute-skull head + 3 glowing red eyes!
                box(pose, vc, light, -0.52f, 3.6f, -0.52f, 0.52f, 4.75f, 0.52f, bone);
                box(pose, vc, 0xF000F0, -0.32f, 4.15f, 0.50f, -0.14f, 4.35f, 0.56f, glow);
                box(pose, vc, 0xF000F0, 0.14f, 4.15f, 0.50f, 0.32f, 4.35f, 0.56f, glow);
                box(pose, vc, 0xF000F0, -0.10f, 4.44f, 0.50f, 0.10f, 4.62f, 0.56f, glow);
                // Horned crown
                box(pose, vc, light, -0.78f, 4.6f, -0.14f, -0.44f, 5.45f, 0.14f, wood);
                box(pose, vc, light, 0.44f, 4.6f, -0.14f, 0.78f, 5.45f, 0.14f, wood);
            }
            case "ice_demon" -> {
                // Colossal ~4.8 block horned icy-armored demon!
                int[] body = {76, 98, 128}, ice = {138, 212, 252}, eye = {140, 250, 255};
                box(pose, vc, light, -0.68f, 0, -0.42f + stride, -0.16f, 1.4f, 0.42f + stride, body);
                box(pose, vc, light, 0.16f, 0, -0.42f - stride, 0.68f, 1.4f, 0.42f - stride, body);
                box(pose, vc, light, -1.10f, 1.35f, -0.68f, 1.10f, 3.45f, 0.68f, body);
                // Jagged ice shoulder armor & back spines
                box(pose, vc, light, -1.45f, 2.55f, -0.58f, -0.85f, 3.75f, 0.58f, ice);
                box(pose, vc, light, 0.85f, 2.55f, -0.58f, 1.45f, 3.75f, 0.58f, ice);
                box(pose, vc, light, -1.65f, 0.9f, -0.35f, -1.08f, 2.75f, 0.35f, body);
                box(pose, vc, light, 1.08f, 0.9f, -0.35f, 1.65f, 2.75f, 0.35f, body);
                // Head + curved ice horns + glowing cyan eyes
                box(pose, vc, light, -0.48f, 3.40f, -0.46f, 0.48f, 4.35f, 0.46f, body);
                box(pose, vc, light, -0.78f, 4.15f, -0.16f, -0.38f, 5.10f, 0.16f, ice);
                box(pose, vc, light, 0.38f, 4.15f, -0.16f, 0.78f, 5.10f, 0.16f, ice);
                box(pose, vc, 0xF000F0, -0.30f, 3.85f, 0.44f, -0.12f, 4.02f, 0.50f, eye);
                box(pose, vc, 0xF000F0, 0.12f, 3.85f, 0.44f, 0.30f, 4.02f, 0.50f, eye);
            }
            case "giant_temple_rat" -> {
                // Giant flying turquoise rat with oversized ears, bat wings & whip tail!
                int[] fur = {58, 198, 192}, ear = {148, 224, 218}, wing = {44, 108, 118};
                float flap = (float) Math.sin(t * 0.25f) * 20f;
                box(pose, vc, light, -0.68f, 0.75f, -1.10f, 0.68f, 1.85f, 0.90f, fur);
                box(pose, vc, light, -0.52f, 0.95f, 0.85f, 0.52f, 1.78f, 1.65f, fur); // snout head
                box(pose, vc, light, -0.78f, 1.75f, 0.95f, -0.28f, 2.35f, 1.25f, ear); // left ear
                box(pose, vc, light, 0.28f, 1.75f, 0.95f, 0.78f, 2.35f, 1.25f, ear); // right ear
                box(pose, vc, 0xF000F0, -0.34f, 1.38f, 1.62f, -0.18f, 1.52f, 1.69f, new int[]{255, 200, 56});
                box(pose, vc, 0xF000F0, 0.18f, 1.38f, 1.62f, 0.34f, 1.52f, 1.69f, new int[]{255, 200, 56});
                box(pose, vc, light, -0.12f, 1.0f, -2.55f, 0.12f, 1.22f, -1.10f, ear); // whip tail
                for (int s : new int[]{-1, 1}) {
                    pose.pushPose();
                    pose.translate(s * 0.65f, 1.60f, -0.10f);
                    pose.mulPose(Axis.ZP.rotationDegrees(s * flap));
                    box(pose, vc, light, s < 0 ? -1.45f : 0, -0.08f, -0.55f, s < 0 ? 0 : 1.45f, 0.08f, 0.45f, wing);
                    pose.popPose();
                }
            }
            case "eclipse_dragon" -> {
                // Towering ~5.4 block four-legged diamond-scaled dragon!
                int[] pearl = {196, 224, 246}, gem = {112, 184, 248}, eye = {255, 196, 62};
                // 4 sturdy legs
                for (float lx : new float[]{-1.05f, 0.55f}) {
                    for (float lz : new float[]{-1.35f, 0.85f}) {
                        box(pose, vc, light, lx, 0, lz, lx + 0.50f, 1.75f, lz + 0.50f, pearl);
                    }
                }
                // Diamond torso & arched neck
                box(pose, vc, light, -1.15f, 1.65f, -1.65f, 1.15f, 3.15f, 1.55f, pearl);
                box(pose, vc, light, -0.62f, 2.75f, 1.10f, 0.62f, 4.45f, 2.15f, pearl);
                // Head + swept crystal horns + glowing amber eyes
                box(pose, vc, light, -0.68f, 4.15f, 1.75f, 0.68f, 5.10f, 3.15f, gem);
                box(pose, vc, light, -0.88f, 4.95f, 1.10f, -0.52f, 5.65f, 2.10f, gem);
                box(pose, vc, light, 0.52f, 4.95f, 1.10f, 0.88f, 5.65f, 2.10f, gem);
                box(pose, vc, 0xF000F0, -0.52f, 4.55f, 3.12f, -0.26f, 4.76f, 3.20f, eye);
                box(pose, vc, 0xF000F0, 0.26f, 4.55f, 3.12f, 0.52f, 4.76f, 3.20f, eye);
                // Tail & huge crystalline wings
                box(pose, vc, light, -0.42f, 1.85f, -3.55f, 0.42f, 2.55f, -1.60f, gem);
                float flap = (float) Math.sin(t * 0.08f) * 10f;
                for (int s : new int[]{-1, 1}) {
                    pose.pushPose();
                    pose.translate(s * 1.10f, 2.95f, -0.25f);
                    pose.mulPose(Axis.ZP.rotationDegrees(s * (24f + flap)));
                    box(pose, vc, light, s < 0 ? -3.1f : 0, -0.14f, -1.10f, s < 0 ? 0 : 3.1f, 0.14f, 0.85f, gem);
                    pose.popPose();
                }
            }
            default -> {
                // dorma_anim: massive dark-armored mechanical dragon-knight with glowing cyan energy vents!
                int[] plate = {52, 58, 72}, trim = {148, 158, 174}, vent = {72, 232, 255};
                box(pose, vc, light, -0.82f, 0, -0.48f + stride, -0.18f, 1.5f, 0.48f + stride, plate);
                box(pose, vc, light, 0.18f, 0, -0.48f - stride, 0.82f, 1.5f, 0.48f - stride, plate);
                box(pose, vc, light, -1.25f, 1.45f, -0.78f, 1.25f, 3.65f, 0.78f, plate);
                box(pose, vc, 0xF000F0, -0.55f, 2.15f, 0.75f, 0.55f, 2.65f, 0.82f, vent);
                box(pose, vc, light, -1.75f, 2.55f, -0.62f, -1.15f, 3.90f, 0.62f, trim);
                box(pose, vc, light, 1.15f, 2.55f, -0.62f, 1.75f, 3.90f, 0.62f, trim);
                box(pose, vc, light, -0.56f, 3.60f, -0.54f, 0.56f, 4.65f, 0.54f, plate);
                box(pose, vc, 0xF000F0, -0.34f, 4.05f, 0.52f, 0.34f, 4.24f, 0.58f, vent);
                box(pose, vc, light, -0.38f, 1.55f, -2.55f, 0.38f, 2.25f, -0.78f, trim);
            }
        }

        pose.popPose();
        super.render(e, yaw, partialTick, pose, buffers, light);
    }

    private static void box(PoseStack pose, VertexConsumer vc, int light,
                            float x0, float y0, float z0, float x1, float y1, float z1, int[] c) {
        var m = pose.last();
        quad(vc, m, light, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, c[0], c[1], c[2], 0, 0, 1);
        quad(vc, m, light, x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0, sh(c[0], 0.78f), sh(c[1], 0.78f), sh(c[2], 0.78f), 0, 0, -1);
        quad(vc, m, light, x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, sh(c[0], 0.86f), sh(c[1], 0.86f), sh(c[2], 0.86f), -1, 0, 0);
        quad(vc, m, light, x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1, sh(c[0], 0.86f), sh(c[1], 0.86f), sh(c[2], 0.86f), 1, 0, 0);
        quad(vc, m, light, x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0, sh(c[0], 1.08f), sh(c[1], 1.08f), sh(c[2], 1.08f), 0, 1, 0);
        quad(vc, m, light, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1, sh(c[0], 0.65f), sh(c[1], 0.65f), sh(c[2], 0.65f), 0, -1, 0);
    }

    private static int sh(int v, float f) {
        return Math.max(0, Math.min(255, Math.round(v * f)));
    }

    private static void quad(VertexConsumer vc, PoseStack.Pose m, int light,
                             float ax, float ay, float az, float bx, float by, float bz,
                             float cx, float cy, float cz, float dx, float dy, float dz,
                             int r, int g, int b, float nx, float ny, float nz) {
        vc.addVertex(m, ax, ay, az).setColor(r, g, b, 255).setUv(0, 0)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(m, nx, ny, nz);
        vc.addVertex(m, bx, by, bz).setColor(r, g, b, 255).setUv(1, 0)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(m, nx, ny, nz);
        vc.addVertex(m, cx, cy, cz).setColor(r, g, b, 255).setUv(1, 1)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(m, nx, ny, nz);
        vc.addVertex(m, dx, dy, dz).setColor(r, g, b, 255).setUv(0, 1)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(m, nx, ny, nz);
    }
}
