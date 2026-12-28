package com.arcaneguilds.magic.client;

import com.arcaneguilds.magic.ArmourUpgrades;
import com.arcaneguilds.magic.client.fx.FxParticles;
import com.arcaneguilds.magic.client.fx.FxParticles.Sprite;
import com.arcaneguilds.magic.client.fx.SchoolFx;
import com.arcaneguilds.magic.kit.ArmourCatalog.Slot;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/**
 * How upgraded armour looks stronger: lacrima crystals grow out of a piece at +5, in the colour of its power, and at +10
 * they are longer and the wearer is wrapped in sparks of that colour. It works on top of every set.
 */
final class ArmourTrim {
    private ArmourTrim() {}

    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath("arcaneguilds", "textures/entity/armour/upgrade_crystal.png");
    private static final ModelPart[][] MODELS = new ModelPart[2][4];
    /** The colour of a +5 piece whose power wasn't picked yet. */
    private static final int PLAIN = 0xD8E6F2;
    private static final FxParticles.Style AURA = new FxParticles.Style(SchoolFx.EARTH, .02, .3, 1, -.0015f, .97f, .15f, 18, 34, Sprite.GLINT, 0xFFFFFF);

    static int color(ItemStack piece) {
        var power = ArmourUpgrades.power(piece);
        return power == null ? PLAIN : power.color;
    }

    /** One crystal: a thick foot and a thinner tip, {@code length} long, growing up from (x, y, z) and leaning. */
    private static void crystal(PartDefinition part, String name, float x, float y, float z, float length, float thick, float leanX, float leanZ) {
        part.addOrReplaceChild(name, CubeListBuilder.create()
                .texOffs(0, 0).addBox(-thick / 2, -length * .6f, -thick / 2, thick, length * .6f, thick)
                .texOffs(0, 0).addBox(-thick * .3f, -length, -thick * .3f, thick * .6f, length * .4f, thick * .6f),
                PartPose.offsetAndRotation(x, y, z, leanX, .4f, leanZ));
    }

    /** A cut stone set into the front: a small cube standing on its corner. */
    private static void gem(PartDefinition part, String name, float x, float y, float z, float size) {
        part.addOrReplaceChild(name, CubeListBuilder.create().texOffs(0, 0).addBox(-size / 2, -size / 2, -.8f, size, size, 1.6f),
                PartPose.offsetAndRotation(x, y, z, 0, 0, (float) Math.PI / 4));
    }

    private static ModelPart model(int tier, int slot) {
        if (MODELS[tier][slot] != null) return MODELS[tier][slot];
        var mesh = new MeshDefinition();
        var root = mesh.getRoot();
        float big = tier == 0 ? 1 : 1.55f;
        for (String name : new String[] {"head", "body", "right_arm", "left_arm", "right_leg", "left_leg"})
            root.addOrReplaceChild(name, CubeListBuilder.create(), PartPose.ZERO);
        switch (Slot.values()[slot]) {
            case HEAD -> {
                var head = root.getChild("head");
                for (int side : new int[] {-1, 1}) {
                    crystal(head, "horn" + side, side * 4.9f, -6, -1.5f, 5 * big, 1.6f, -.55f, side * .5f);
                    if (tier > 0) crystal(head, "back" + side, side * 5, -4, 2, 5, 1.4f, -.95f, side * .7f);
                }
                gem(head, "brow", 0, -7.2f, -5.6f, 1.8f * big);
            }
            case CHEST -> {
                for (int side : new int[] {-1, 1}) {
                    var arm = root.getChild(side < 0 ? "right_arm" : "left_arm");
                    crystal(arm, "a", side * 2.4f, -2.8f, -1.2f, 5 * big, 2, -.15f, side * .75f);
                    crystal(arm, "b", side * 1.2f, -3, 1.4f, 3.6f * big, 1.6f, .35f, side * .4f);
                    if (tier > 0) crystal(arm, "c", side * 3.4f, -.4f, .2f, 4.6f, 1.5f, 0, side * 1.25f);
                }
                gem(root.getChild("body"), "heart", 0, 3, -3.7f, 2 * big);
            }
            case LEGS -> {
                for (int side : new int[] {-1, 1}) {
                    var leg = root.getChild(side < 0 ? "right_leg" : "left_leg");
                    crystal(leg, "hip", side * 2.7f, 3, 0, 3.6f * big, 1.6f, 0, side * .55f);
                    if (tier > 0) gem(leg, "knee", side * .2f, 5.4f, -3, 2);
                }
            }
            case FEET -> {
                for (int side : new int[] {-1, 1}) {
                    var leg = root.getChild(side < 0 ? "right_leg" : "left_leg");
                    crystal(leg, "heel", side * 2.8f, 10.4f, 1.4f, 3.2f * big, 1.5f, -.6f, side * .5f);
                    if (tier > 0) crystal(leg, "spur", side * 2.8f, 10.8f, -.8f, 3, 1.2f, -.4f, side * .8f);
                }
            }
        }
        return MODELS[tier][slot] = LayerDefinition.create(mesh, 16, 16).bakeRoot();
    }

    static void render(PoseStack stack, MultiBufferSource buffers, ItemStack piece, Slot slot, PlayerModel<AbstractClientPlayer> parent) {
        int points = ArmourUpgrades.points(ArmourUpgrades.level(piece));
        if (points == 0) return;
        var root = model(points - 1, slot.ordinal());
        root.getChild("head").copyFrom(parent.head);
        root.getChild("body").copyFrom(parent.body);
        root.getChild("right_arm").copyFrom(parent.rightArm);
        root.getChild("left_arm").copyFrom(parent.leftArm);
        root.getChild("right_leg").copyFrom(parent.rightLeg);
        root.getChild("left_leg").copyFrom(parent.leftLeg);
        root.render(stack, buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE)), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY,
                0xFF000000 | color(piece));
    }

    /** Sparks around everybody with +10 pieces: the more pieces, the more there are. */
    static void tick(Minecraft mc, long now) {
        if (mc.level == null || now % 2 != 0) return;
        var eye = mc.gameRenderer.getMainCamera().getPosition();
        for (var p : mc.level.players()) {
            if (p.isInvisible() || p.isSpectator() || !GearLook.requip(p.getId()).isEmpty()) continue;
            if (p == mc.player && mc.options.getCameraType().isFirstPerson()) continue;
            double far = Math.sqrt(p.distanceToSqr(eye));
            if (far > 40) continue;
            var slot = Slot.values()[p.getRandom().nextInt(4)];
            var piece = GearLook.look(p.getId(), slot);
            if (ArmourUpgrades.level(piece) < ArmourUpgrades.MAX) continue;
            double a = p.getRandom().nextDouble() * Math.PI * 2, up = p.getBbHeight() * (3.6 - slot.ordinal()) / 4;
            MagicFx.PARTICLES.burst(AURA, 3, p.getX() + Math.cos(a) * .55, p.getY() + up * p.getRandom().nextDouble(), p.getZ() + Math.sin(a) * .55,
                    0, 1, 0, far, p.getId(), -7, p == mc.player, false, color(piece));
        }
    }
}
