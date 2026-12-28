package com.arcaneguilds.magic.client;

import com.arcaneguilds.quest.StoryBeast;
import com.arcaneguilds.quest.client.StoryBeastRenderer;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * Titan Magic makes the mage's own body huge: Makarov's arm shoots across a battlefield, sleeve and all. So a Titan's
 * fists and feet are the caster's own arm and leg, in their own skin, blown up. A foe that throws such a spell (the Ape
 * King, a brawler) uses the arm and leg of its own model the same way.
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
        if (!(owner instanceof AbstractClientPlayer mage)) {
            foe(stack, name, owner, light, alpha, age);
            return;
        }
        PlayerSkin skin = mage.getSkin();
        var m = model(skin.model() == PlayerSkin.Model.SLIM);
        boolean foot = name.equals("own_foot");
        stack.pushPose();
        place(stack, name);
        var type = alpha >= .99f ? RenderType.entityCutoutNoCull(skin.texture()) : RenderType.entityTranslucent(skin.texture());
        var out = Minecraft.getInstance().renderBuffers().bufferSource().getBuffer(type);
        int argb = tint(name, alpha);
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

    /** Turns an arm or leg the way this thing is held. An arm hangs down from its shoulder: the hand is at y 10, a leg's foot at y 12. */
    private static void place(PoseStack stack, String name) {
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
    }

    // ------------------------------------------------------------------ a foe's own limbs

    /** Whether this caster has the limb a spell makes huge: every player, and every foe whose model has one. */
    static boolean has(Entity owner, String name) {
        return owner instanceof AbstractClientPlayer || !parts(renderer(owner), name).isEmpty();
    }

    /** What draws a foe, or null when it isn't drawn on a model with limbs. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    private static LivingEntityRenderer<LivingEntity, ?> renderer(Entity owner) {
        if (!(owner instanceof LivingEntity)) return null;
        Object r = Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(owner);
        if (r instanceof StoryBeastRenderer beasts && owner instanceof StoryBeast beast) r = beasts.drawnBy(beast);
        return r instanceof LivingEntityRenderer living ? living : null;
    }

    /** The parts of a foe's model that make up the arm, the leg or, for the big shadows and guards, all of it. */
    private static List<ModelPart> parts(LivingEntityRenderer<LivingEntity, ?> renderer, String name) {
        if (renderer == null) return List.of();
        boolean foot = name.equals("own_foot");
        if (renderer.getModel() instanceof HumanoidModel<?> h) {
            return whole(name) ? List.of(h.head, h.body, h.rightArm, h.leftArm, h.rightLeg, h.leftLeg) : List.of(foot ? h.rightLeg : h.rightArm);
        }
        if (renderer.getModel() instanceof HierarchicalModel<?> h) {
            if (whole(name)) return List.of(h.root());
            for (String part : foot ? new String[] {"leg_r", "right_leg", "hind_r"} : new String[] {"arm_r", "right_arm", "fore_r"}) {
                var found = h.getAnyDescendantWithName(part);
                if (found.isPresent()) return List.of(found.get());
            }
        }
        return List.of();
    }

    /** Draws a foe's limb where a mage's would be: straight, and as long as a mage's arm or leg, whatever its model's size. */
    private static void foe(PoseStack stack, String name, Entity owner, int light, float alpha, double age) {
        var renderer = renderer(owner);
        var parts = parts(renderer, name);
        if (parts.isEmpty()) return;
        // The foe itself is drawn from the same parts, so they go back the way they were.
        var all = parts.stream().flatMap(ModelPart::getAllParts).toList();
        var poses = new ArrayList<PartPose>();
        for (var part : all) {
            poses.add(part.storePose());
            part.resetPose();
        }
        boolean whole = whole(name), foot = name.equals("own_foot");
        if (!whole) parts.get(0).loadPose(PartPose.ZERO);
        var box = new Box();
        for (var part : parts) part.visit(new PoseStack(), box);
        stack.pushPose();
        place(stack, name);
        if (whole) lean(stack, name);
        float top = whole ? -8 : foot ? 0 : name.equals("own_club") || stands(name) ? -2 : 0, length = whole ? 32 : 12;
        float fit = length / 16 / Math.max(.01f, box.max.y - box.min.y);
        stack.translate(0, top / 16, 0);
        stack.scale(fit, fit, fit);
        stack.translate(-(box.min.x + box.max.x) / 2, -box.min.y, -(box.min.z + box.max.z) / 2);
        ResourceLocation skin = renderer.getTextureLocation((LivingEntity) owner);
        var type = alpha >= .99f ? RenderType.entityCutoutNoCull(skin) : RenderType.entityTranslucent(skin);
        var out = Minecraft.getInstance().renderBuffers().bufferSource().getBuffer(type);
        for (var part : parts) part.render(stack, out, light, OverlayTexture.NO_OVERLAY, tint(name, alpha));
        stack.popPose();
        SpiritFx.used(type);
        for (int i = 0; i < all.size(); i++) all.get(i).loadPose(poses.get(i));
    }

    /** How much room the parts take up, in blocks. */
    private static final class Box implements ModelPart.Visitor {
        private final Vector3f min = new Vector3f(Float.MAX_VALUE), max = new Vector3f(-Float.MAX_VALUE);

        @Override
        public void visit(PoseStack.Pose pose, String path, int index, ModelPart.Cube c) {
            for (int i = 0; i < 8; i++) {
                var v = pose.pose().transformPosition(new Vector3f((i & 1) == 0 ? c.minX : c.maxX, (i & 2) == 0 ? c.minY : c.maxY, (i & 4) == 0 ? c.minZ : c.maxZ).div(16));
                min.min(v);
                max.max(v);
            }
        }
    }

    private static int tint(String name, float alpha) {
        return (int) (Math.clamp(alpha, 0, 1) * 255) << 24 | (name.equals("own_shadow") ? 0x14101C : 0xFFFFFF);
    }

    /** Running with a shoulder first. */
    private static void lean(PoseStack stack, String name) {
        if (!name.equals("own_body")) return;
        stack.translate(0, 24 / 16f, 0);
        stack.mulPose(Axis.XP.rotationDegrees(16));
        stack.mulPose(Axis.YP.rotationDegrees(28));
        stack.translate(0, -24 / 16f, 0);
    }

    private static void body(PoseStack stack, PlayerModel<AbstractClientPlayer> m, String name, com.mojang.blaze3d.vertex.VertexConsumer out,
                             int light, int argb, double age) {
        var parts = new ModelPart[] {m.head, m.body, m.rightArm, m.leftArm, m.rightLeg, m.leftLeg};
        var over = new ModelPart[] {m.hat, m.jacket, m.rightSleeve, m.leftSleeve, m.rightPants, m.leftPants};
        for (var part : parts) part.resetPose();
        lean(stack, name);
        if (name.equals("own_body")) {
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
