package com.arcaneguilds.quest.client;

import com.arcaneguilds.quest.StoryMage;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

/**
 * Renders {@link StoryMage} on the player model with a shaded 64x64 texture ({@code textures/entity/quest/<look>.png})
 * plus an optional chunky 3D extra layer ({@code cape}, {@code hat}, {@code hood}, {@code sword}, {@code staff},
 * {@code hammer}, {@code axe}, {@code wings}, {@code horns}, {@code crown}, {@code halo}, {@code shoulder}).
 */
public class StoryMageRenderer extends HumanoidMobRenderer<StoryMage, PlayerModel<StoryMage>> {
    private static final ResourceLocation WHITE = ResourceLocation.fromNamespaceAndPath("minecraft", "textures/misc/white.png");

    public StoryMageRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new PlayerModel<>(ctx.bakeLayer(ModelLayers.PLAYER), false), 0.5f);
        addLayer(new ExtraLayer(this));
    }

    @Override
    public ResourceLocation getTextureLocation(StoryMage mage) {
        String look = mage.look();
        if (look == null || look.isBlank() || !look.matches("[a-z0-9_]+")) look = "guild_mage";
        return ResourceLocation.fromNamespaceAndPath("arcaneguilds", "textures/entity/quest/" + look + ".png");
    }

    private static final class ExtraLayer extends RenderLayer<StoryMage, PlayerModel<StoryMage>> {
        ExtraLayer(RenderLayerParent<StoryMage, PlayerModel<StoryMage>> parent) {
            super(parent);
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, StoryMage mage,
                           float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks,
                           float netHeadYaw, float headPitch) {
            String extra = mage.extra();
            if (extra == null || extra.isBlank()) return;
            VertexConsumer vc = buffers.getBuffer(RenderType.entitySolid(WHITE));
            for (String raw : extra.split(",")) {
                String part = raw.trim();
                switch (part) {
                    case "cape" -> {
                        pose.pushPose();
                        getParentModel().body.translateAndRotate(pose);
                        pose.translate(0.0f, 0.05f, 0.16f);
                        pose.mulPose(Axis.XP.rotationDegrees(10f + (float) Math.sin(ageInTicks * 0.08f) * 4f));
                        box(pose, vc, light, -0.26f, 0.0f, -0.02f, 0.26f, 0.85f, 0.03f, 52, 26, 62);
                        pose.popPose();
                    }
                    case "hat" -> {
                        pose.pushPose();
                        getParentModel().head.translateAndRotate(pose);
                        box(pose, vc, light, -0.38f, -0.58f, -0.38f, 0.38f, -0.50f, 0.38f, 44, 34, 62);
                        box(pose, vc, light, -0.22f, -0.92f, -0.22f, 0.22f, -0.58f, 0.22f, 58, 42, 82);
                        pose.popPose();
                    }
                    case "hood" -> {
                        pose.pushPose();
                        getParentModel().head.translateAndRotate(pose);
                        // Open at the front, so the face shows.
                        box(pose, vc, light, -0.32f, -0.58f, -0.33f, 0.32f, -0.50f, 0.34f, 48, 43, 62);
                        box(pose, vc, light, -0.32f, -0.50f, 0.26f, 0.32f, 0.04f, 0.34f, 40, 36, 52);
                        box(pose, vc, light, -0.34f, -0.52f, -0.30f, -0.26f, 0.04f, 0.30f, 40, 36, 52);
                        box(pose, vc, light, 0.26f, -0.52f, -0.30f, 0.34f, 0.04f, 0.30f, 40, 36, 52);
                        box(pose, vc, light, -0.12f, -0.52f, 0.34f, 0.12f, -0.22f, 0.48f, 34, 30, 46);
                        pose.popPose();
                    }
                    case "horns" -> {
                        pose.pushPose();
                        getParentModel().head.translateAndRotate(pose);
                        box(pose, vc, light, -0.32f, -0.78f, -0.06f, -0.20f, -0.48f, 0.06f, 224, 214, 190);
                        box(pose, vc, light, 0.20f, -0.78f, -0.06f, 0.32f, -0.48f, 0.06f, 224, 214, 190);
                        pose.popPose();
                    }
                    case "crown" -> {
                        pose.pushPose();
                        getParentModel().head.translateAndRotate(pose);
                        box(pose, vc, light, -0.28f, -0.62f, -0.28f, 0.28f, -0.50f, 0.28f, 238, 196, 62);
                        pose.popPose();
                    }
                    case "halo" -> {
                        pose.pushPose();
                        getParentModel().head.translateAndRotate(pose);
                        box(pose, vc, 0xF000F0, -0.32f, -0.74f, -0.32f, 0.32f, -0.68f, 0.32f, 255, 228, 118);
                        pose.popPose();
                    }
                    case "shoulder" -> {
                        pose.pushPose();
                        getParentModel().body.translateAndRotate(pose);
                        box(pose, vc, light, -0.44f, -0.04f, -0.18f, -0.22f, 0.20f, 0.18f, 178, 184, 196);
                        box(pose, vc, light, 0.22f, -0.04f, -0.18f, 0.44f, 0.20f, 0.18f, 178, 184, 196);
                        pose.popPose();
                    }
                    case "wings" -> {
                        float flap = (float) Math.sin(ageInTicks * 0.12f) * 10f;
                        for (int s : new int[]{-1, 1}) {
                            pose.pushPose();
                            getParentModel().body.translateAndRotate(pose);
                            pose.translate(s * 0.16f, 0.12f, 0.16f);
                            pose.mulPose(Axis.YP.rotationDegrees(s * (26f + flap)));
                            box(pose, vc, light, s < 0 ? -0.72f : 0.0f, -0.24f, -0.02f, s < 0 ? 0.0f : 0.72f, 0.34f, 0.03f, 52, 40, 68);
                            pose.popPose();
                        }
                    }
                    case "sword" -> {
                        pose.pushPose();
                        getParentModel().rightArm.translateAndRotate(pose);
                        pose.translate(-0.06f, 0.56f, -0.20f);
                        pose.mulPose(Axis.XP.rotationDegrees(-65f));
                        box(pose, vc, light, -0.04f, -0.95f, -0.02f, 0.04f, 0.08f, 0.02f, 210, 218, 228);
                        box(pose, vc, light, -0.12f, 0.06f, -0.03f, 0.12f, 0.12f, 0.03f, 212, 170, 56);
                        pose.popPose();
                    }
                    case "staff" -> {
                        pose.pushPose();
                        getParentModel().rightArm.translateAndRotate(pose);
                        pose.translate(-0.06f, 0.55f, -0.16f);
                        pose.mulPose(Axis.XP.rotationDegrees(-55f));
                        box(pose, vc, light, -0.03f, -1.05f, -0.03f, 0.03f, 0.35f, 0.03f, 112, 78, 42);
                        box(pose, vc, 0xF000F0, -0.09f, -1.20f, -0.09f, 0.09f, -1.02f, 0.09f, 112, 220, 255);
                        pose.popPose();
                    }
                    case "hammer" -> {
                        pose.pushPose();
                        getParentModel().rightArm.translateAndRotate(pose);
                        pose.translate(-0.06f, 0.56f, -0.18f);
                        pose.mulPose(Axis.XP.rotationDegrees(-60f));
                        box(pose, vc, light, -0.03f, -0.92f, -0.03f, 0.03f, 0.22f, 0.03f, 92, 64, 38);
                        box(pose, vc, light, -0.18f, -1.04f, -0.14f, 0.18f, -0.78f, 0.14f, 134, 138, 148);
                        pose.popPose();
                    }
                    case "axe" -> {
                        pose.pushPose();
                        getParentModel().rightArm.translateAndRotate(pose);
                        pose.translate(-0.06f, 0.56f, -0.18f);
                        pose.mulPose(Axis.XP.rotationDegrees(-60f));
                        box(pose, vc, light, -0.03f, -0.98f, -0.03f, 0.03f, 0.22f, 0.03f, 92, 64, 38);
                        box(pose, vc, light, -0.22f, -0.96f, -0.03f, 0.04f, -0.64f, 0.03f, 186, 194, 204);
                        pose.popPose();
                    }
                    default -> {}
                }
            }
        }

        private static void box(PoseStack pose, VertexConsumer vc, int light,
                                float x0, float y0, float z0, float x1, float y1, float z1,
                                int r, int g, int b) {
            var m = pose.last();
            quad(vc, m, light, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, r, g, b, 0, 0, 1);
            quad(vc, m, light, x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0, r, g, b, 0, 0, -1);
            quad(vc, m, light, x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, r, g, b, -1, 0, 0);
            quad(vc, m, light, x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1, r, g, b, 1, 0, 0);
            quad(vc, m, light, x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0, r, g, b, 0, 1, 0);
            quad(vc, m, light, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1, r, g, b, 0, -1, 0);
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
}
