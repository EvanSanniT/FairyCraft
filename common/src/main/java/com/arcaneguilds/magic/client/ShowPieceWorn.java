package com.arcaneguilds.magic.client;

import com.arcaneguilds.core.ArcaneGuilds;
import com.arcaneguilds.magic.cosmetic.Wardrobe;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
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
import net.minecraft.util.Mth;

import java.util.HashMap;
import java.util.Map;

/** Draws the show pieces ({@link com.arcaneguilds.magic.cosmetic.ShowPieces}) on the body; {@link ShowPieceFx} does the effects. */
public final class ShowPieceWorn {
    private ShowPieceWorn() {}

    private static final String[] PARTS = {"head", "body", "right_arm", "left_arm", "right_leg", "left_leg"};
    private static final int SWING = 6, BACK = 7;

    private record Model(ModelPart root, ModelPart swing, RenderType type) {}

    private static final Map<String, Model> MODELS = new HashMap<>();

    private static Model model(String id) {
        int[][] cubes = ShowPieceModels.PIECES.get(id);
        if (cubes == null) return null;
        return MODELS.computeIfAbsent(id, key -> {
            var lists = new CubeListBuilder[8];
            for (int i = 0; i < lists.length; i++) lists[i] = CubeListBuilder.create();
            for (int[] c : cubes)
                lists[c[0]].texOffs(c[7], c[8]).addBox(c[1], c[2], c[3], c[4], c[5], c[6], new CubeDeformation(c[9] / 100f));
            var mesh = new MeshDefinition();
            for (int i = 0; i < PARTS.length; i++) {
                var part = mesh.getRoot().addOrReplaceChild(PARTS[i], lists[i], PartPose.ZERO);
                if (i != 1) continue;
                part.addOrReplaceChild("swing", lists[SWING], PartPose.offset(0, 0, 2.7f));
                part.addOrReplaceChild("back", lists[BACK], PartPose.offsetAndRotation(0, 6, 5.2f, 0, 0, .55f));
            }
            var root = LayerDefinition.create(mesh, ShowPieceModels.TEXTURE, ShowPieceModels.TEXTURE).bakeRoot();
            return new Model(root, root.getChild("body").getChild("swing"),
                    RenderType.armorCutoutNoCull(texture(key)));
        });
    }

    private static ResourceLocation texture(String id) {
        return ArcaneGuilds.id("textures/entity/wardrobe/" + id + ".png");
    }

    /** Where each part of a standing body starts, in {@link #PARTS} order. */
    private static final float[][] STAND = {{0, 0, 0}, {0, 0, 0}, {-5, 2, 0}, {5, 2, 0}, {-1.9f, 12, 0}, {1.9f, 12, 0}};

    /** A piece on its own, as big as fits in one block round the origin: for prizes and lists. Drawn y down, like a body. */
    public static void alone(PoseStack stack, MultiBufferSource buffers, int light, String id) {
        Model m = model(id);
        if (m == null) return;
        float[] lo = {99, 99, 99}, hi = {-99, -99, -99};
        for (int[] c : ShowPieceModels.PIECES.get(id)) {
            float[] at = STAND[Math.min(c[0], 6) == 6 || c[0] == BACK ? 1 : c[0]];
            for (int i = 0; i < 3; i++) {
                lo[i] = Math.min(lo[i], at[i] + c[1 + i]);
                hi[i] = Math.max(hi[i], at[i] + c[1 + i] + c[4 + i]);
            }
        }
        for (int i = 0; i < PARTS.length; i++) {
            var part = m.root.getChild(PARTS[i]);
            part.resetPose();
            part.setPos(STAND[i][0], STAND[i][1], STAND[i][2]);
        }
        m.swing.resetPose();
        float size = 16 / Math.max(hi[1] - lo[1], hi[0] - lo[0]);
        stack.pushPose();
        stack.scale(size, size, size);
        stack.translate(-(lo[0] + hi[0]) / 32, -(lo[1] + hi[1]) / 32, -(lo[2] + hi[2]) / 32);
        m.root.render(stack, buffers.getBuffer(m.type), light, OverlayTexture.NO_OVERLAY);
        stack.popPose();
    }

    static void render(PoseStack stack, MultiBufferSource buffers, int light, AbstractClientPlayer player,
                       PlayerModel<AbstractClientPlayer> parent, Wardrobe.Look look) {
        if (!ShowPieceFx.undressed(player.getId())) {
            piece(stack, buffers, light, player, parent, look.outfit());
            piece(stack, buffers, light, player, parent, look.cape());
        }
        piece(stack, buffers, light, player, parent, look.accessory());
    }

    private static void piece(PoseStack stack, MultiBufferSource buffers, int light, AbstractClientPlayer player,
                              PlayerModel<AbstractClientPlayer> parent, String id) {
        if (id == null || id.isEmpty()) return;
        Model m = model(id);
        if (m == null) return;
        ModelPart[] from = {parent.head, parent.body, parent.rightArm, parent.leftArm, parent.rightLeg, parent.leftLeg};
        for (int i = 0; i < PARTS.length; i++) m.root.getChild(PARTS[i]).copyFrom(from[i]);
        swing(m.swing, player);
        m.root.render(stack, buffers.getBuffer(m.type), light, OverlayTexture.NO_OVERLAY);
    }

    /** The cloth trails behind the wearer the way a vanilla cape does, but never cuts through the legs. */
    private static void swing(ModelPart cloth, AbstractClientPlayer p) {
        float partial = Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(true);
        double dx = Mth.lerp(partial, p.xCloakO, p.xCloak) - Mth.lerp(partial, p.xo, p.getX());
        double dy = Mth.lerp(partial, p.yCloakO, p.yCloak) - Mth.lerp(partial, p.yo, p.getY());
        double dz = Mth.lerp(partial, p.zCloakO, p.zCloak) - Mth.lerp(partial, p.zo, p.getZ());
        double yaw = Math.toRadians(Mth.rotLerp(partial, p.yBodyRotO, p.yBodyRot));
        double back = Math.clamp((dx * Math.sin(yaw) - dz * Math.cos(yaw)) * 100, 0, 110);
        double side = Math.clamp((dx * Math.cos(yaw) + dz * Math.sin(yaw)) * 100, -20, 20);
        double lift = Math.clamp(dy * 10, -6, 32), idle = 1.6 * Math.sin((p.tickCount + partial) * .07);
        double angle = 5 + back / 2 + Math.max(0, lift) + idle + (p.isCrouching() ? 12 : 0);
        cloth.xRot = (float) Math.toRadians(Math.min(angle, 95));
        cloth.zRot = (float) Math.toRadians(side / 2);
        cloth.yRot = (float) Math.toRadians(-side / 2);
    }
}
