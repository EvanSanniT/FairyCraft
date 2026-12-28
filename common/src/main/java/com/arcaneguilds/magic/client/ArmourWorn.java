package com.arcaneguilds.magic.client;

import com.arcaneguilds.magic.gear.FairyArmourItem;
import com.arcaneguilds.magic.kit.ArmourCatalog.Slot;
import com.mojang.blaze3d.vertex.PoseStack;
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
import net.minecraft.world.item.ItemStack;

import java.util.HashMap;
import java.util.Map;

/**
 * FairyCraft armour on the body (Evan, Dec 20: "sorta 3D, not thin like vanilla"). Each set has a family shape
 * (plate, robe, coat, leather) built from raised cubes (crests, pauldrons, breastplates, collars, cuffs, tails) and
 * its own texture painted by tools/art/armour/make_set_armour.py. Drawn for a player's cosmetic column, or for their
 * FairyCraft armour when they chose to show it (the server sends whichever applies as the player's look).
 */
public final class ArmourWorn {
    private ArmourWorn() {}

    private static final Map<String, Integer> INDEX = new HashMap<>();
    private static final ModelPart[][] MODELS = new ModelPart[ArmourModels.FAMILIES.length][4];
    private static final ResourceLocation[] TEXTURES = new ResourceLocation[ArmourModels.SETS.length];

    static {
        for (int i = 0; i < ArmourModels.SETS.length; i++) {
            INDEX.put(ArmourModels.SETS[i], i);
            String slug = ArmourModels.SETS[i].substring(ArmourModels.SETS[i].indexOf(':') + 1);
            TEXTURES[i] = ResourceLocation.fromNamespaceAndPath("arcaneguilds", "textures/entity/armour/" + slug + ".png");
        }
    }

    /** The item model predicate: (index + 1) / 64 for a known set, 0 otherwise. */
    public static float predicate(ItemStack stack) {
        Integer i = INDEX.get(FairyArmourItem.setOf(stack));
        return i == null ? 0 : (i + 1) / 64f;
    }

    private static ModelPart model(int family, int slot) {
        if (MODELS[family][slot] != null) return MODELS[family][slot];
        var mesh = new MeshDefinition();
        var root = mesh.getRoot();
        var head = CubeListBuilder.create();
        var body = CubeListBuilder.create();
        var rightArm = CubeListBuilder.create();
        var leftArm = CubeListBuilder.create();
        var rightLeg = CubeListBuilder.create();
        var leftLeg = CubeListBuilder.create();
        for (int[] c : ArmourModels.CUBES[family]) {
            if (c[1] != slot) continue;
            var grow = new CubeDeformation(c[10] / 100f);
            switch (c[0]) {
                case 0 -> head.texOffs(c[8], c[9]).addBox(c[2], c[3], c[4], c[5], c[6], c[7], grow);
                case 1 -> body.texOffs(c[8], c[9]).addBox(c[2], c[3], c[4], c[5], c[6], c[7], grow);
                case 2 -> {
                    rightArm.texOffs(c[8], c[9]).addBox(c[2], c[3], c[4], c[5], c[6], c[7], grow);
                    leftArm.texOffs(c[8], c[9]).mirror().addBox(-(c[2] + c[5]), c[3], c[4], c[5], c[6], c[7], grow)
                            .mirror(false);
                }
                default -> {
                    rightLeg.texOffs(c[8], c[9]).addBox(c[2], c[3], c[4], c[5], c[6], c[7], grow);
                    leftLeg.texOffs(c[8], c[9]).mirror().addBox(-(c[2] + c[5]), c[3], c[4], c[5], c[6], c[7], grow)
                            .mirror(false);
                }
            }
        }
        root.addOrReplaceChild("head", head, PartPose.ZERO);
        root.addOrReplaceChild("body", body, PartPose.ZERO);
        root.addOrReplaceChild("right_arm", rightArm, PartPose.ZERO);
        root.addOrReplaceChild("left_arm", leftArm, PartPose.ZERO);
        root.addOrReplaceChild("right_leg", rightLeg, PartPose.ZERO);
        root.addOrReplaceChild("left_leg", leftLeg, PartPose.ZERO);
        return MODELS[family][slot] = LayerDefinition.create(mesh, 128, 128).bakeRoot();
    }

    /** Draws the player's FairyCraft looks on the posed player model. */
    static void render(PoseStack stack, MultiBufferSource buffers, int light, AbstractClientPlayer player,
                       PlayerModel<AbstractClientPlayer> parent) {
        for (Slot slot : Slot.values()) {
            Integer set = INDEX.get(FairyArmourItem.setOf(GearLook.look(player.getId(), slot)));
            if (set == null) continue;
            var root = model(ArmourModels.FAMILY_OF[set], slot.ordinal());
            root.getChild("head").copyFrom(parent.head);
            root.getChild("body").copyFrom(parent.body);
            root.getChild("right_arm").copyFrom(parent.rightArm);
            root.getChild("left_arm").copyFrom(parent.leftArm);
            root.getChild("right_leg").copyFrom(parent.rightLeg);
            root.getChild("left_leg").copyFrom(parent.leftLeg);
            var buffer = buffers.getBuffer(RenderType.armorCutoutNoCull(TEXTURES[set]));
            root.render(stack, buffer, light, OverlayTexture.NO_OVERLAY);
            ArmourTrim.render(stack, buffers, GearLook.look(player.getId(), slot), slot, parent);
        }
    }
}
