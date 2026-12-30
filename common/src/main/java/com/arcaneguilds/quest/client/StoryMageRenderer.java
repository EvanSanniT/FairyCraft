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
    static final ResourceLocation WHITE = ResourceLocation.fromNamespaceAndPath("minecraft", "textures/misc/white.png");
    private final PlayerModel<StoryMage> classicModel;
    private final PlayerModel<StoryMage> slimModel;

    public StoryMageRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new PlayerModel<>(ctx.bakeLayer(ModelLayers.PLAYER), false), 0.5f);
        this.classicModel = this.model;
        this.slimModel = new PlayerModel<>(ctx.bakeLayer(ModelLayers.PLAYER_SLIM), true);
        addLayer(new ExtraLayer<>(this, m -> StorySkinPack.hideFighterExtra(rawName(m), m.look())
                ? "" : StoryOutfits.fighter(m.look(), m.extra())));
    }

    private static String rawName(StoryMage mage) {
        var n = mage.getCustomName();
        return n == null ? "" : n.getString();
    }

    @Override
    public void render(StoryMage mage, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        var pack = StorySkinPack.fighter(rawName(mage), mage.look());
        this.model = (pack != null && pack.slim()) ? slimModel : classicModel;
        model.crouching = mage.isCrouching();                                    // somebody who has given up
        super.render(mage, yaw, partial, pose, buffers, light);
    }

    @Override
    protected void scale(StoryMage mage, PoseStack pose, float partial) {
        var pack = StorySkinPack.fighter(rawName(mage), mage.look());
        if (pack != null && pack.scale() != 1.0f) {
            float s = pack.scale();
            pose.scale(s, s, s);
        }
    }

    @Override
    public ResourceLocation getTextureLocation(StoryMage mage) {
        var pack = StorySkinPack.fighter(rawName(mage), mage.look());
        if (pack != null) return pack.location();
        String look = mage.look();
        if (look == null || look.isBlank() || !look.matches("[a-z0-9_]+")) look = "guild_mage";
        return ResourceLocation.fromNamespaceAndPath("arcaneguilds", "textures/entity/quest/" + look + ".png");
    }

    static final class ExtraLayer<T extends net.minecraft.world.entity.Mob> extends RenderLayer<T, PlayerModel<T>> {
        private final java.util.function.Function<T, String> equipment;

        ExtraLayer(RenderLayerParent<T, PlayerModel<T>> parent, java.util.function.Function<T, String> equipment) {
            super(parent);
            this.equipment = equipment;
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, T mage,
                           float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks,
                           float netHeadYaw, float headPitch) {
            String extra = equipment.apply(mage);
            if (extra == null || extra.isBlank()) return;
            VertexConsumer vc = buffers.getBuffer(RenderType.entitySolid(WHITE));
            // Use the encounter's own colour on the costume, even when name tags are hidden.
            var name = mage.getCustomName();
            var colour = name == null ? null : name.getStyle().getColor();
            int rgb = colour == null ? 0x70DCFF : colour.getValue();
            int red = rgb >> 16 & 255, green = rgb >> 8 & 255, blue = rgb & 255;
            if (mage instanceof StoryMage) {
                pose.pushPose();
                getParentModel().leftArm.translateAndRotate(pose);
                box(pose, vc, light, -.09f, .31f, -.16f, .22f, .49f, .16f, 39, 37, 50);
                box(pose, vc, light, -.10f, .36f, -.17f, .23f, .43f, .17f, red, green, blue);
                pose.popPose();
            }
            for (String raw : extra.split(",")) {
                String part = raw.trim();
                switch (part) {
                    case "pack" -> {
                        pose.pushPose();
                        getParentModel().body.translateAndRotate(pose);
                        box(pose, vc, light, -.24f, .09f, .14f, .24f, .66f, .38f, 99, 54, 36);
                        box(pose, vc, light, -.25f, .08f, .19f, .25f, .29f, .41f, 159, 92, 47);
                        for (float x : new float[]{-.18f,.12f})
                            box(pose, vc, light, x, -.02f, -.17f, x+.06f, .56f, .19f, 77, 42, 32);
                        box(pose, vc, light, -.04f, .24f, .41f, .04f, .33f, .43f, 241, 180, 71);
                        pose.popPose();
                    }
                    case "book" -> {
                        pose.pushPose();
                        getParentModel().leftArm.translateAndRotate(pose);
                        pose.translate(.06f, .58f, -.16f);
                        pose.mulPose(Axis.XP.rotationDegrees(-28));
                        box(pose, vc, light, -.14f, -.19f, -.06f, .14f, .19f, .06f, 32, 67, 84);
                        box(pose, vc, light, -.11f, -.17f, -.04f, .15f, .17f, .04f, 246, 224, 172);
                        box(pose, vc, light, -.05f, -.06f, -.07f, .05f, .06f, -.06f, 226, 171, 69);
                        pose.popPose();
                    }
                    case "sash" -> {
                        pose.pushPose();
                        getParentModel().body.translateAndRotate(pose);
                        box(pose, vc, light, -.28f, .5f, -.16f, .28f, .61f, .16f, 33, 99, 100);
                        box(pose, vc, light, -.25f, .58f, -.18f, -.13f, .94f, -.14f, 51, 137, 132);
                        box(pose, vc, light, -.24f, .51f, -.19f, -.14f, .61f, -.16f, red, green, blue);
                        pose.popPose();
                    }
                    case "cape" -> {
                        pose.pushPose();
                        getParentModel().body.translateAndRotate(pose);
                        pose.translate(0.0f, 0.02f, 0.16f);
                        pose.mulPose(Axis.XP.rotationDegrees(10f + (float) Math.sin(ageInTicks * 0.08f) * 4f));
                        // Shoulder yoke + collar clasp + tapered cloak so the back reads like draped cloth, not a board.
                        box(pose, vc, light, -0.30f, -0.02f, -0.04f, 0.30f, 0.14f, 0.05f, red / 2, green / 2, blue / 2);
                        box(pose, vc, light, -0.24f, 0.12f, -0.01f, 0.24f, 0.48f, 0.03f, red / 3, green / 3, blue / 3);
                        box(pose, vc, light, -0.28f, 0.46f, -0.01f, 0.28f, 0.84f, 0.03f, red / 3, green / 3, blue / 3);
                        box(pose, vc, light, -0.29f, 0.77f, -0.02f, 0.29f, 0.83f, 0.04f, red, green, blue);
                        box(pose, vc, light, -0.05f, -0.01f, -0.055f, 0.05f, 0.08f, -0.02f, 224, 186, 78);
                        pose.popPose();
                    }
                    case "hat" -> {
                        pose.pushPose();
                        getParentModel().head.translateAndRotate(pose);
                        box(pose, vc, light, -0.38f, -0.58f, -0.38f, 0.38f, -0.50f, 0.38f, 44, 34, 62);
                        box(pose, vc, light, -0.22f, -0.92f, -0.22f, 0.22f, -0.58f, 0.22f, 58, 42, 82);
                        box(pose, vc, light, -.23f, -.68f, -.23f, .23f, -.61f, .23f, red, green, blue);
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
                        box(pose, vc, light, -0.40f, -0.02f, -0.15f, -0.23f, 0.16f, 0.15f, 178, 184, 196);
                        box(pose, vc, light, 0.23f, -0.02f, -0.15f, 0.40f, 0.16f, 0.15f, 178, 184, 196);
                        pose.popPose();
                    }
                    case "trial_shoulder" -> {
                        // Asymmetric S-Class Trial official panel on the right shoulder with a sharp collar tab.
                        pose.pushPose();
                        getParentModel().body.translateAndRotate(pose);
                        box(pose, vc, light, -0.43f, -0.05f, -0.17f, -0.22f, 0.18f, 0.17f, 152, 56, 68);
                        box(pose, vc, light, -0.45f, -0.07f, -0.18f, -0.21f, 0.03f, 0.18f, 224, 186, 86);
                        box(pose, vc, light, -0.24f, -0.09f, -0.16f, -0.11f, 0.02f, 0.16f, 38, 48, 82);
                        box(pose, vc, light, 0.11f, -0.09f, -0.16f, 0.24f, 0.02f, 0.16f, 38, 48, 82);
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
                    // The Magic Council's officers: an open steel helm, a tabard with the Council's cross, a white cape and a rune glaive.
                    case "helm", "plumed_helm" -> {
                        pose.pushPose();
                        getParentModel().head.translateAndRotate(pose);
                        box(pose, vc, light, -0.29f, -0.55f, -0.29f, 0.29f, -0.30f, 0.29f, 196, 203, 216);
                        box(pose, vc, light, -0.31f, -0.36f, -0.31f, 0.31f, -0.29f, 0.31f, 46, 76, 146);
                        box(pose, vc, light, -0.29f, -0.30f, -0.12f, -0.25f, 0.0f, 0.29f, 178, 186, 200);
                        box(pose, vc, light, 0.25f, -0.30f, -0.12f, 0.29f, 0.0f, 0.29f, 178, 186, 200);
                        box(pose, vc, light, -0.27f, -0.30f, 0.25f, 0.27f, 0.02f, 0.29f, 178, 186, 200);
                        box(pose, vc, light, -0.035f, -0.36f, -0.33f, 0.035f, -0.16f, -0.28f, 214, 178, 74);
                        box(pose, vc, light, -0.04f, -0.60f, -0.24f, 0.04f, -0.54f, 0.26f, 214, 178, 74);
                        if (part.equals("plumed_helm"))
                            for (int i = 0; i < 6; i++) box(pose, vc, light, -0.05f, -0.80f + i * i * 0.012f, -0.20f + i * 0.09f, 0.05f, -0.58f + i * 0.03f, -0.11f + i * 0.09f,
                                    i % 2 == 0 ? 52 : 74, i % 2 == 0 ? 92 : 120, i % 2 == 0 ? 180 : 206);
                        pose.popPose();
                    }
                    case "tabard" -> {
                        pose.pushPose();
                        getParentModel().body.translateAndRotate(pose);
                        box(pose, vc, light, -0.17f, 0.02f, -0.155f, 0.17f, 0.72f, -0.13f, 238, 240, 246);
                        box(pose, vc, light, -0.17f, 0.72f, -0.165f, 0.17f, 1.12f, -0.14f, 238, 240, 246);
                        box(pose, vc, light, -0.17f, 1.12f, -0.165f, 0.17f, 1.17f, -0.14f, 46, 76, 146);
                        box(pose, vc, light, -0.035f, 0.12f, -0.17f, 0.035f, 0.46f, -0.15f, 46, 76, 146);
                        box(pose, vc, light, -0.14f, 0.255f, -0.17f, 0.14f, 0.325f, -0.15f, 46, 76, 146);
                        box(pose, vc, light, -0.055f, 0.235f, -0.18f, 0.055f, 0.345f, -0.15f, 214, 178, 74);
                        box(pose, vc, light, -0.265f, 0.60f, -0.18f, 0.265f, 0.68f, 0.15f, 122, 82, 40);
                        box(pose, vc, light, -0.05f, 0.59f, -0.20f, 0.05f, 0.69f, -0.17f, 222, 184, 78);
                        pose.popPose();
                    }
                    case "white_cape" -> {
                        pose.pushPose();
                        getParentModel().body.translateAndRotate(pose);
                        pose.translate(0.0f, 0.02f, 0.16f);
                        pose.mulPose(Axis.XP.rotationDegrees(9f + limbSwingAmount * 28f + (float) Math.sin(ageInTicks * 0.08f) * 3f));
                        box(pose, vc, light, -0.30f, 0.0f, -0.01f, 0.30f, 1.12f, 0.02f, 240, 241, 246);
                        box(pose, vc, light, -0.30f, 1.06f, -0.015f, 0.30f, 1.14f, 0.025f, 46, 76, 146);
                        box(pose, vc, light, -0.045f, 0.24f, 0.015f, 0.045f, 0.74f, 0.03f, 46, 76, 146);
                        box(pose, vc, light, -0.21f, 0.445f, 0.015f, 0.21f, 0.535f, 0.03f, 46, 76, 146);
                        box(pose, vc, light, -0.08f, 0.41f, 0.015f, 0.08f, 0.57f, 0.04f, 214, 178, 74);
                        pose.popPose();
                    }
                    case "glaive" -> {
                        pose.pushPose();
                        getParentModel().rightArm.translateAndRotate(pose);
                        pose.translate(-0.06f, 0.56f, -0.10f);
                        pose.mulPose(Axis.XP.rotationDegrees(-72f));
                        box(pose, vc, light, -0.03f, -1.15f, -0.03f, 0.03f, 0.80f, 0.03f, 58, 66, 92);
                        box(pose, vc, light, -0.05f, 0.76f, -0.05f, 0.05f, 0.86f, 0.05f, 214, 178, 74);
                        box(pose, vc, light, -0.15f, -1.20f, -0.04f, 0.15f, -1.13f, 0.04f, 214, 178, 74);
                        box(pose, vc, light, -0.15f, -1.42f, -0.03f, -0.10f, -1.20f, 0.03f, 214, 178, 74);
                        box(pose, vc, light, 0.10f, -1.42f, -0.03f, 0.15f, -1.20f, 0.03f, 214, 178, 74);
                        box(pose, vc, light, -0.055f, -1.70f, -0.02f, 0.055f, -1.18f, 0.02f, 220, 228, 238);
                        box(pose, vc, 0xF000F0, -0.025f, -1.62f, -0.03f, 0.025f, -1.26f, 0.03f, 108, 214, 255);
                        pose.popPose();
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
                        box(pose, vc, 0xF000F0, -0.09f, -1.20f, -0.09f, 0.09f, -1.02f, 0.09f, red, green, blue);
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

        static void box(PoseStack pose, VertexConsumer vc, int light,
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
