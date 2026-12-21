package com.arcaneguilds.magic.client;

import com.arcaneguilds.core.ArcaneGuilds;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

import java.util.HashMap;
import java.util.Map;

/**
 * Step 4.13 (Requip revamp): Renders all 19 original chunky 3D Requip armour models on the player
 * in first person, third person, remote viewers, and the K-menu preview.
 *
 * <p>When a Requip armour is drawn, it replaces FairyCraft armour, vanilla armour, and Wardrobe
 * cosmetics on the body; putting it away immediately restores the previous look.
 */
public final class RequipWorn {
    private RequipWorn() {}

    private static final Map<String, ModelPart> MODELS = new HashMap<>();
    private static final Map<String, ResourceLocation> TEX = new HashMap<>();

    static ModelPart model(String fullId) {
        int[][] cubes = RequipModels.ARMOURS.get(fullId);
        if (cubes == null) return null;
        return MODELS.computeIfAbsent(fullId, id -> buildModel(cubes));
    }

    static ResourceLocation texture(String fullId) {
        return TEX.computeIfAbsent(fullId, id -> {
            String slug = id.contains(":") ? id.substring(id.indexOf(':') + 1) : id;
            return ArcaneGuilds.id("textures/entity/requip/" + slug + ".png");
        });
    }

    static ResourceLocation guiIcon(String fullId) {
        String slug = fullId.contains(":") ? fullId.substring(fullId.indexOf(':') + 1) : fullId;
        return ArcaneGuilds.id("textures/gui/requip/" + slug + ".png");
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
        return LayerDefinition.create(mesh, 128, 128).bakeRoot();
    }

    /** Renders the player's drawn Requip armour. Returns true when a Requip model replaced the body look. */
    static boolean render(PoseStack stack, MultiBufferSource buffers, int light, AbstractClientPlayer player,
                          PlayerModel<AbstractClientPlayer> parent) {
        String id = GearLook.requip(player.getId());
        if (id.isEmpty()) return false;
        ModelPart root = model(id);
        if (root == null) return false;
        root.getChild("head").copyFrom(parent.head);
        root.getChild("body").copyFrom(parent.body);
        root.getChild("right_arm").copyFrom(parent.rightArm);
        root.getChild("left_arm").copyFrom(parent.leftArm);
        root.getChild("right_leg").copyFrom(parent.rightLeg);
        root.getChild("left_leg").copyFrom(parent.leftLeg);
        var buf = buffers.getBuffer(RenderType.armorCutoutNoCull(texture(id)));
        root.render(stack, buf, light, OverlayTexture.NO_OVERLAY);
        return true;
    }

    /** Renders the chunky Requip arm gauntlet over the first-person arm while drawn. */
    static void renderFirstPersonArm(PoseStack stack, MultiBufferSource buffers, int light,
                                     AbstractClientPlayer player, ModelPart drawnArm, boolean left) {
        String id = GearLook.requip(player.getId());
        if (id.isEmpty()) return;
        ModelPart root = model(id);
        if (root == null) return;
        ModelPart part = root.getChild(left ? "left_arm" : "right_arm");
        part.copyFrom(drawnArm);
        var buf = buffers.getBuffer(RenderType.armorCutoutNoCull(texture(id)));
        part.render(stack, buf, light, OverlayTexture.NO_OVERLAY);
    }

    /** Renders a crisp rotating 3D preview of a Requip armour inside the K-menu parchment box. */
    static void renderGuiPreview(GuiGraphics g, int x0, int y0, int x1, int y1, String requipId) {
        ModelPart root = model(requipId);
        if (root == null) return;

        // Neutral standing pose
        for (String name : new String[]{"head", "body", "right_arm", "left_arm", "right_leg", "left_leg"}) {
            ModelPart part = root.getChild(name);
            part.x = 0;
            part.y = switch (name) {
                case "right_arm" -> 2;
                case "left_arm" -> 2;
                case "right_leg" -> 12;
                case "left_leg" -> 12;
                default -> 0;
            };
            part.z = 0;
            part.xRot = part.yRot = part.zRot = 0;
        }
        root.getChild("right_arm").x = -5;
        root.getChild("left_arm").x = 5;
        root.getChild("right_leg").x = -1.9f;
        root.getChild("left_leg").x = 1.9f;

        int cx = (x0 + x1) / 2;
        int cy = (y0 + y1) / 2;
        float scale = Math.max(14f, Math.min(28f, (y1 - y0) * 0.62f));
        float angle = AutoBench.running() ? 205f : (System.currentTimeMillis() % 7200L) * 0.05f;

        g.enableScissor(x0 + 1, y0 + 1, x1 - 1, y1 - 1);
        g.flush();
        Lighting.setupForEntityInInventory();
        var stack = g.pose();
        stack.pushPose();
        stack.translate(cx, cy - scale * 0.55f, 120f);
        stack.scale(scale, scale, -scale);
        stack.mulPose(Axis.XP.rotationDegrees(12f));
        stack.mulPose(Axis.YP.rotationDegrees(angle));

        var mc = Minecraft.getInstance();
        var buffers = mc.renderBuffers().bufferSource();
        var vc = buffers.getBuffer(RenderType.armorCutoutNoCull(texture(requipId)));
        root.render(stack, vc, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        buffers.endBatch();
        stack.popPose();
        Lighting.setupFor3DItems();
        g.disableScissor();
    }
}
