package com.arcaneguilds.magic.client;

import com.arcaneguilds.core.ArcaneGuilds;
import com.arcaneguilds.magic.cosmetic.Wardrobe;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;

import java.util.HashMap;
import java.util.Map;

/**
 * Step 4.13 (Part 1): Renders a player's equipped Wardrobe cosmetics onto their posed body:
 * original chunky 3D outfits, flowing chunky 3D capes, and Guild Marks in any of the 6 canon spots.
 *
 * <p>Drawn after {@link ArmourWorn} so outfits/capes and guild marks sit cleanly on the character silhouette
 * with ink outlines matching the FairyCraft style guide.
 */
public final class WardrobeWorn {
    private WardrobeWorn() {}

    private static final Map<String, ModelPart> CAPE_MODELS = new HashMap<>();
    private static final Map<String, ModelPart> OUTFIT_MODELS = new HashMap<>();
    private static final Map<String, ResourceLocation> TEX_CACHE = new HashMap<>();

    private static ResourceLocation tex(String path) {
        return TEX_CACHE.computeIfAbsent(path, ArcaneGuilds::id);
    }

    private static ModelPart buildModel(int[][] cubes) {
        var mesh = new MeshDefinition();
        var root = mesh.getRoot();
        var head = CubeListBuilder.create();
        var body = CubeListBuilder.create();
        var rightArm = CubeListBuilder.create();
        var leftArm = CubeListBuilder.create();
        var rightLeg = CubeListBuilder.create();
        var leftLeg = CubeListBuilder.create();

        for (int[] c : cubes) {
            var grow = new CubeDeformation(c[9] / 100f);
            switch (c[0]) {
                case 0 -> head.texOffs(c[7], c[8]).addBox(c[1], c[2], c[3], c[4], c[5], c[6], grow);
                case 1 -> body.texOffs(c[7], c[8]).addBox(c[1], c[2], c[3], c[4], c[5], c[6], grow);
                case 2 -> rightArm.texOffs(c[7], c[8]).addBox(c[1], c[2], c[3], c[4], c[5], c[6], grow);
                case 3 -> leftArm.texOffs(c[7], c[8]).addBox(c[1], c[2], c[3], c[4], c[5], c[6], grow);
                case 4 -> rightLeg.texOffs(c[7], c[8]).addBox(c[1], c[2], c[3], c[4], c[5], c[6], grow);
                default -> leftLeg.texOffs(c[7], c[8]).addBox(c[1], c[2], c[3], c[4], c[5], c[6], grow);
            }
        }

        root.addOrReplaceChild("head", head, PartPose.ZERO);
        root.addOrReplaceChild("body", body, PartPose.ZERO);
        root.addOrReplaceChild("right_arm", rightArm, PartPose.ZERO);
        root.addOrReplaceChild("left_arm", leftArm, PartPose.ZERO);
        root.addOrReplaceChild("right_leg", rightLeg, PartPose.ZERO);
        root.addOrReplaceChild("left_leg", leftLeg, PartPose.ZERO);
        return LayerDefinition.create(mesh, 64, 64).bakeRoot();
    }

    private static void copyPose(ModelPart root, PlayerModel<AbstractClientPlayer> parent) {
        root.getChild("head").copyFrom(parent.head);
        root.getChild("body").copyFrom(parent.body);
        root.getChild("right_arm").copyFrom(parent.rightArm);
        root.getChild("left_arm").copyFrom(parent.leftArm);
        root.getChild("right_leg").copyFrom(parent.rightLeg);
        root.getChild("left_leg").copyFrom(parent.leftLeg);
    }

    static void render(PoseStack stack, MultiBufferSource buffers, int light, AbstractClientPlayer player,
                       PlayerModel<AbstractClientPlayer> parent) {
        Wardrobe.Look look = WardrobeClient.look(player.getId());
        if (look == null) return;
        boolean undressed = ShowPieceFx.undressed(player.getId());

        // 1. Outfit (chunky 3D coat/tunic/vestments)
        if (!undressed && look.outfit() != null && !look.outfit().isBlank()) {
            int[][] cubes = WardrobeModels.OUTFITS.get(look.outfit());
            if (cubes != null) {
                ModelPart root = OUTFIT_MODELS.computeIfAbsent(look.outfit(), k -> buildModel(cubes));
                copyPose(root, parent);
                var buf = buffers.getBuffer(RenderType.armorCutoutNoCull(tex("textures/entity/wardrobe/" + look.outfit() + ".png")));
                root.render(stack, buf, light, OverlayTexture.NO_OVERLAY);
            }
        }

        // 2. Cape (chunky 3D shoulder cloak & tail flaps)
        boolean wearingCape = !undressed && look.cape() != null && !look.cape().isBlank();
        if (wearingCape) {
            int[][] cubes = WardrobeModels.CAPES.get(look.cape());
            if (cubes != null) {
                ModelPart root = CAPE_MODELS.computeIfAbsent(look.cape(), k -> buildModel(cubes));
                copyPose(root, parent);
                // Gentle wind sway around collar when moving
                double speed = Math.hypot(player.getX() - player.xo, player.getZ() - player.zo);
                float sway = (float) Math.min(0.32, speed * 1.45 + 0.04 * Math.sin(player.tickCount * 0.14));
                ModelPart body = root.getChild("body");
                body.xRot += sway * 0.45f;
                var buf = buffers.getBuffer(RenderType.armorCutoutNoCull(tex("textures/entity/wardrobe/" + look.cape() + ".png")));
                root.render(stack, buf, light, OverlayTexture.NO_OVERLAY);
            }
        }

        // Items from the show: their own models, and the accessories
        ShowPieceWorn.render(stack, buffers, light, player, parent, look);

        // 3. Guild Mark (tinted original crest quad on the selected body zone)
        renderMark(stack, buffers, light, parent, look, wearingCape);
    }

    private static void renderMark(PoseStack stack, MultiBufferSource buffers, int light,
                                   PlayerModel<AbstractClientPlayer> parent, Wardrobe.Look look, boolean wearingCape) {
        String spot = look.markSpot();
        if (spot == null || spot.isBlank() || "hidden".equals(spot)) return;
        String motif = look.markMotif() == null || look.markMotif().isBlank() ? "crest_winged" : look.markMotif();
        int colour = Wardrobe.resolveMarkColour(look);
        int r = (colour >> 16) & 0xff;
        int g = (colour >> 8) & 0xff;
        int b = colour & 0xff;

        ResourceLocation crestTex = tex("textures/cosmetic/" + motif + ".png");
        VertexConsumer vc = buffers.getBuffer(RenderType.entityTranslucent(crestTex));

        stack.pushPose();
        switch (spot) {
            case "right_shoulder" -> {
                parent.rightArm.translateAndRotate(stack);
                // Outer shoulder face (-X side of right arm, raised slightly above skin/sleeve)
                float x = -3.45f / 16f;
                quadX(stack, vc, x, -1.6f / 16f, -1.6f / 16f, 3.2f / 16f, 3.2f / 16f, -1f, r, g, b, light);
            }
            case "left_hand" -> {
                parent.leftArm.translateAndRotate(stack);
                // Back/outer wrist-hand on left arm (+X face near fingers)
                float x = 3.45f / 16f;
                quadX(stack, vc, x, 6.2f / 16f, -1.5f / 16f, 3.0f / 16f, 3.0f / 16f, 1f, r, g, b, light);
            }
            case "back" -> {
                parent.body.translateAndRotate(stack);
                float z = (wearingCape ? 4.35f : 2.38f) / 16f;
                quadZ(stack, vc, -2.1f / 16f, 1.3f / 16f, z, 4.2f / 16f, 4.2f / 16f, 1f, r, g, b, light);
            }
            case "chest" -> {
                parent.body.translateAndRotate(stack);
                float z = -2.42f / 16f;
                quadZ(stack, vc, 0.35f / 16f, 1.4f / 16f, z, 3.1f / 16f, 3.1f / 16f, -1f, r, g, b, light);
            }
            case "neck" -> {
                parent.body.translateAndRotate(stack);
                float z = -2.40f / 16f;
                quadZ(stack, vc, -3.2f / 16f, -0.35f / 16f, z, 2.5f / 16f, 2.5f / 16f, -1f, r, g, b, light);
            }
            case "thigh" -> {
                parent.rightLeg.translateAndRotate(stack);
                float x = -2.45f / 16f;
                quadX(stack, vc, x, 1.6f / 16f, -1.6f / 16f, 3.2f / 16f, 3.2f / 16f, -1f, r, g, b, light);
            }
            default -> {}
        }
        stack.popPose();
    }

    private static void quadX(PoseStack stack, VertexConsumer vc, float x, float y, float z,
                              float h, float d, float nx, int r, int g, int b, int light) {
        Matrix4f m = stack.last().pose();
        var n = stack.last();
        if (nx < 0) {
            v(vc, m, n, x, y, z, 0, 0, nx, 0, r, g, b, light);
            v(vc, m, n, x, y, z + d, 1, 0, nx, 0, r, g, b, light);
            v(vc, m, n, x, y + h, z + d, 1, 1, nx, 0, r, g, b, light);
            v(vc, m, n, x, y + h, z, 0, 1, nx, 0, r, g, b, light);
        } else {
            v(vc, m, n, x, y, z + d, 0, 0, nx, 0, r, g, b, light);
            v(vc, m, n, x, y, z, 1, 0, nx, 0, r, g, b, light);
            v(vc, m, n, x, y + h, z, 1, 1, nx, 0, r, g, b, light);
            v(vc, m, n, x, y + h, z + d, 0, 1, nx, 0, r, g, b, light);
        }
    }

    private static void quadZ(PoseStack stack, VertexConsumer vc, float x, float y, float z,
                              float w, float h, float nz, int r, int g, int b, int light) {
        Matrix4f m = stack.last().pose();
        var n = stack.last();
        if (nz > 0) {
            v(vc, m, n, x, y, z, 0, 0, 0, nz, r, g, b, light);
            v(vc, m, n, x + w, y, z, 1, 0, 0, nz, r, g, b, light);
            v(vc, m, n, x + w, y + h, z, 1, 1, 0, nz, r, g, b, light);
            v(vc, m, n, x, y + h, z, 0, 1, 0, nz, r, g, b, light);
        } else {
            v(vc, m, n, x + w, y, z, 0, 0, 0, nz, r, g, b, light);
            v(vc, m, n, x, y, z, 1, 0, 0, nz, r, g, b, light);
            v(vc, m, n, x, y + h, z, 1, 1, 0, nz, r, g, b, light);
            v(vc, m, n, x + w, y + h, z, 0, 1, 0, nz, r, g, b, light);
        }
    }

    private static void v(VertexConsumer vc, Matrix4f m, PoseStack.Pose n, float x, float y, float z,
                          float u, float v, float nx, float nz, int r, int g, int b, int light) {
        vc.addVertex(m, x, y, z)
                .setColor(r, g, b, 240)
                .setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(light)
                .setNormal(n, nx, 0f, nz);
    }
}
