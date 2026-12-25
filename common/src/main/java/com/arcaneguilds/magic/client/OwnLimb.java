package com.arcaneguilds.magic.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.world.entity.Entity;

import java.util.UUID;

/**
 * Titan Magic makes the mage's own body huge: Makarov's arm shoots across a battlefield, sleeve and all. So a Titan's
 * fists and feet are the caster's own arm and leg, in their own skin, blown up.
 *
 * <p>Drawn in a voxel model's space, like the things {@link ConjureFx} calls up:
 * <pre>
 * own_arm    a fist pointing forward (-z), the shoulder at the origin
 * own_palm   the same, hand turned flat
 * own_club   the arm pointing up (-y), to be swung from the shoulder
 * own_fist   a fist standing on the ground at y 24, coming from above
 * own_up     a fist bursting up out of the ground
 * own_foot   a foot standing on the ground
 * own_body   the whole mage, running with a shoulder first
 * own_guard  the whole mage, standing with crossed arms
 * own_shadow the whole mage as a black shadow, the way Makarov first shows himself
 * </pre>
 */
final class OwnLimb {
    private OwnLimb() {}

    private static PlayerModel<AbstractClientPlayer> wide, slim;

    static boolean is(String model) { return model.startsWith("own_"); }

    static boolean stands(String model) { return model.equals("own_fist") || model.equals("own_foot") || model.equals("own_up") || whole(model); }

    private static boolean whole(String model) { return model.equals("own_body") || model.equals("own_guard") || model.equals("own_shadow"); }

    static boolean swung(String model) { return model.equals("own_club"); }

    private static PlayerModel<AbstractClientPlayer> model(boolean thin) {
        if (wide == null) {
            wide = new PlayerModel<>(LayerDefinition.create(PlayerModel.createMesh(CubeDeformation.NONE, false), 64, 64).bakeRoot(), false);
            slim = new PlayerModel<>(LayerDefinition.create(PlayerModel.createMesh(CubeDeformation.NONE, true), 64, 64).bakeRoot(), true);
        }
        return thin ? slim : wide;
    }

    static void draw(PoseStack stack, String name, Entity owner, int light, float alpha, double age) {
        PlayerSkin skin = owner instanceof AbstractClientPlayer p ? p.getSkin() : DefaultPlayerSkin.get(owner == null ? new UUID(0, 0) : owner.getUUID());
        var m = model(skin.model() == PlayerSkin.Model.SLIM);
        boolean foot = name.equals("own_foot");
        stack.pushPose();
        // An arm hangs down from its shoulder: the hand is at y 10, a leg's foot at y 12.
        switch (name) {
            case "own_arm" -> stack.mulPose(Axis.XP.rotationDegrees(-90));
            case "own_palm" -> {
                stack.mulPose(Axis.XP.rotationDegrees(-90));
                stack.mulPose(Axis.YP.rotationDegrees(90));
            }
            case "own_club" -> stack.mulPose(Axis.XP.rotationDegrees(180));
            case "own_fist" -> stack.translate(0, 14 / 16f, 0);
            case "own_foot" -> stack.translate(0, 12 / 16f, 0);
            case "own_up" -> {
                stack.translate(0, 22 / 16f, 0);
                stack.mulPose(Axis.XP.rotationDegrees(180));
            }
            default -> { }
        }
        var type = alpha >= .99f ? RenderType.entityCutoutNoCull(skin.texture()) : RenderType.entityTranslucent(skin.texture());
        var out = Minecraft.getInstance().renderBuffers().bufferSource().getBuffer(type);
        int argb = (int) (Math.clamp(alpha, 0, 1) * 255) << 24 | (name.equals("own_shadow") ? 0x14101C : 0xFFFFFF);
        if (whole(name)) {
            body(stack, m, name, out, light, argb, age);
            stack.popPose();
            SpiritFx.used(type);
            return;
        }
        for (ModelPart part : foot ? new ModelPart[] {m.rightLeg, m.rightPants} : new ModelPart[] {m.rightArm, m.rightSleeve}) {
            part.resetPose();
            part.setPos(foot ? 0 : 1, foot || name.equals("own_club") || stands(name) ? 0 : 2, 0);    // a reaching arm starts at its shoulder
            part.setRotation(0, 0, 0);
            part.render(stack, out, light, OverlayTexture.NO_OVERLAY, argb);
        }
        stack.popPose();
        SpiritFx.used(type);
    }

    private static void body(PoseStack stack, PlayerModel<AbstractClientPlayer> m, String name, com.mojang.blaze3d.vertex.VertexConsumer out,
                             int light, int argb, double age) {
        var parts = new ModelPart[] {m.head, m.body, m.rightArm, m.leftArm, m.rightLeg, m.leftLeg};
        var over = new ModelPart[] {m.hat, m.jacket, m.rightSleeve, m.leftSleeve, m.rightPants, m.leftPants};
        for (var part : parts) part.resetPose();
        if (name.equals("own_body")) {
            stack.translate(0, 24 / 16f, 0);
            stack.mulPose(Axis.XP.rotationDegrees(16));
            stack.mulPose(Axis.YP.rotationDegrees(28));
            stack.translate(0, -24 / 16f, 0);
            float step = (float) Math.sin(age * .7);
            m.rightLeg.xRot = step;
            m.leftLeg.xRot = -step;
            m.rightArm.xRot = -.9f;
            m.rightArm.yRot = -.9f;
            m.leftArm.xRot = step * .8f;
        } else if (name.equals("own_guard")) {
            m.rightArm.setRotation(-1.35f, -.75f, 0);
            m.leftArm.setRotation(-1.35f, .75f, 0);
            m.rightLeg.zRot = .12f;
            m.leftLeg.zRot = -.12f;
        } else {
            m.rightArm.setRotation(-2.5f, 0, .4f);
            m.leftArm.setRotation(-2.5f, 0, -.4f);
        }
        for (int i = 0; i < parts.length; i++) {
            over[i].copyFrom(parts[i]);
            parts[i].render(stack, out, light, OverlayTexture.NO_OVERLAY, argb);
            over[i].render(stack, out, light, OverlayTexture.NO_OVERLAY, argb);
        }
    }
}
