package com.arcaneguilds.magic.client;

import com.arcaneguilds.core.ArcaneGuilds;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;

/**
 * Evan (Dec 24): Requip armours that look like the show, each with its own shape, wings and weapon, and the Star Dress
 * outfits, worn over the player's body in first person, third person and the K menu. They are {@link VoxelModel}s that
 * hang on the player's own joints.
 *
 * <p>While one is worn it replaces FairyCraft armour, vanilla armour and Wardrobe looks; putting it away brings the
 * previous look back.
 */
public final class RequipWorn {
    private RequipWorn() {}

    static VoxelModel model(String fullId) {
        if (fullId == null || fullId.isEmpty()) return null;
        String slug = fullId.substring(fullId.indexOf(':') + 1);
        return VoxelModel.get(slug.startsWith("star_dress_") ? "star_dress" : "requip", slug);
    }

    static ResourceLocation guiIcon(String fullId) {
        return ArcaneGuilds.id("textures/gui/requip/" + fullId.substring(fullId.indexOf(':') + 1) + ".png");
    }

    /** What this player wears over their body: a Star Dress first, then the armour of the running spell, then the drawn one. */
    static String worn(int playerId) {
        String dress = StarDressFx.worn(playerId);
        return !dress.isEmpty() ? dress : GearLook.requip(playerId);
    }

    static boolean hasBody(int playerId) {
        return model(worn(playerId)) != null;
    }

    /** Draws the player's armour or Star Dress. Returns true when it replaced the body's usual look. */
    static boolean render(PoseStack stack, MultiBufferSource buffers, int light, AbstractClientPlayer player,
                          PlayerModel<AbstractClientPlayer> parent) {
        var model = model(worn(player.getId()));
        if (model == null) return false;
        model.reset();
        follow(model, "head", parent.head);
        follow(model, "body", parent.body);
        follow(model, "right_arm", parent.rightArm);
        follow(model, "left_arm", parent.leftArm);
        follow(model, "right_leg", parent.rightLeg);
        follow(model, "left_leg", parent.leftLeg);
        double speed = Math.min(1, player.getDeltaMovement().horizontalDistance() * 4);
        sway(model, player.tickCount + Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(false),
                speed, !player.onGround());
        model.draw(stack, buffers.getBuffer(model.type(1)), light, -1, true);
        return true;
    }

    /** Wings open in the air and breathe on the ground; tails and floating sashes drift. */
    private static void sway(VoxelModel m, double age, double speed, boolean air) {
        double beat = air ? .32 * Math.sin(age * .35) - .1 : .05 * Math.sin(age * .07);
        for (String w : new String[] {"wing_", "wing2_"}) {
            m.turn(w + "r", 0, -beat, 0);
            m.turn(w + "l", 0, beat, 0);
        }
        m.turn("tail", .06 * Math.sin(age * .09) + .5 * speed, .1 * Math.sin(age * .07), 0);
        m.turn("tail1", .05 * Math.sin(age * .09 - .6), .1 * Math.sin(age * .07 - .6), 0);
        m.turn("spin_sash", 0, 0, .06 * Math.sin(age * .05));
        for (int i = 0; i < 3; i++) {
            m.turn("crab" + i + "l", 0, .06 * Math.sin(age * .2 + i), .05 * Math.sin(age * .17 + i * 2));
            m.turn("crab" + i + "r", 0, -.06 * Math.sin(age * .2 + i), -.05 * Math.sin(age * .17 + i * 2));
        }
    }

    private static void follow(VoxelModel model, String bone, ModelPart part) {
        var b = model.bones.get(bone);
        if (b == null) return;
        b.part.copyFrom(part);
        b.visible = part.visible;
    }

    /** The armoured sleeve and the armour's own weapon, on the first-person arm. */
    static void renderFirstPersonArm(PoseStack stack, MultiBufferSource buffers, int light,
                                     AbstractClientPlayer player, ModelPart drawnArm, boolean left) {
        var model = model(worn(player.getId()));
        var bone = model == null ? null : model.bones.get(left ? "left_arm" : "right_arm");
        if (bone == null) return;
        model.reset();
        bone.part.copyFrom(drawnArm);
        bone.draw(stack, buffers.getBuffer(model.type(1)), light,
                net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY, -1, true);
    }

    /** A turning picture of an armour or outfit inside a K menu box. */
    static void renderGuiPreview(GuiGraphics g, int x0, int y0, int x1, int y1, String requipId) {
        var model = model(requipId);
        if (model != null) preview(g, x0, y0, x1, y1, model.reset(), 1);
    }

    /** A turning picture of a Celestial spirit inside a K menu box. */
    static void renderSpiritPreview(GuiGraphics g, int x0, int y0, int x1, int y1, String spirit) {
        var model = VoxelModel.get("spirit", spirit);
        if (model == null) return;
        SpiritFx.pose(model, spirit, System.currentTimeMillis() % 3_600_000L / 50.0, 0, 0, 0);
        preview(g, x0, y0, x1, y1, model, switch (spirit) {
            case "ophiuchus", "hydra", "draco", "pegasus", "cygnus", "phoenix" -> .62f;
            case "pisces", "taurus", "grus" -> .75f;
            default -> .92f;
        });
    }

    private static void preview(GuiGraphics g, int x0, int y0, int x1, int y1, VoxelModel model, float size) {
        preview(g, x0, y0, x1, y1, model, size, null);
    }

    /** {@code also} draws something more in the model's own space (a mage's face). */
    static void preview(GuiGraphics g, int x0, int y0, int x1, int y1, VoxelModel model, float size, Runnable also) {
        float scale = Math.max(11f, (y1 - y0) * .42f) * size;
        float angle = AutoBench.running() ? 205f : (System.currentTimeMillis() % 7200L) * .05f;
        g.enableScissor(x0 + 1, y0 + 1, x1 - 1, y1 - 1);
        g.flush();
        Lighting.setupForEntityInInventory();
        var stack = g.pose();
        stack.pushPose();
        stack.translate((x0 + x1) / 2f, (y0 + y1) / 2f - (1.5f - .75f / size) * scale, 120f);
        stack.scale(scale, scale, -scale);
        stack.mulPose(Axis.XP.rotationDegrees(10f));
        stack.mulPose(Axis.YP.rotationDegrees(angle));
        var buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        model.draw(stack, buffers.getBuffer(model.type(1)), LightTexture.FULL_BRIGHT, -1, false);
        if (also != null) also.run();
        buffers.endBatch();
        stack.popPose();
        Lighting.setupFor3DItems();
        g.disableScissor();
    }
}
