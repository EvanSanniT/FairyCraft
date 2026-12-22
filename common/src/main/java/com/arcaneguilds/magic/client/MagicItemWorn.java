package com.arcaneguilds.magic.client;

import com.arcaneguilds.magic.MagicKits;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import java.util.HashMap;
import java.util.Map;

/** Chunky arsenal accessories, anchored to the same posed bones as wardrobe pieces. */
final class MagicItemWorn {
    private enum Bone { WAIST, BACK, CHEST, WRIST, HEAD, ANKLE, BELT }
    private static final Map<String, MagicItemWorn> CACHE = new HashMap<>();
    private static final ResourceLocation CLOTH = ResourceLocation.withDefaultNamespace("textures/block/white_wool.png");
    private final Bone bone;
    private final ModelPart model;
    private final int color, trim;

    static MagicItemWorn find(String school, String id) {
        if (id.isEmpty()) return null;
        var def = MagicKits.active().schools().get(school);
        var item = def == null ? null : def.arsenalEntry(id);
        if (item == null || !"magic_item".equals(item.kind())) return null;
        return CACHE.computeIfAbsent(id, key -> new MagicItemWorn(key.substring(key.lastIndexOf(':') + 1),
                MagicFx.school(school).primary, item.rarity().color));
    }

    private MagicItemWorn(String id, int tint, int rarity) {
        color = 0xff000000 | tint;
        trim = rarity;
        var base = CubeListBuilder.create();
        var enamel = CubeListBuilder.create();
        var metal = CubeListBuilder.create();
        if (id.matches(".*(headset|glasses).*")) {
            bone = Bone.HEAD;
            base.addBox(-5, -5, -5, 10, 2, 1);
            for (int x : new int[]{-4, 1}) enamel.addBox(x, -5.5f, -5.5f, 3, 3, 1);
            for (int x : new int[]{-5, 4}) metal.addBox(x, -5, -4, 1, 2, 6);
        } else if (id.matches(".*(bracer|vambrace|cuff|bracelet|gauntlet|fists|knuckle|wristband|hand_wrap|_ring$|_rings$|_band$|thread).*")) {
            bone = Bone.WRIST;
            int h = id.matches(".*(fists|gauntlet).*") ? 6 : 3;
            base.addBox(-1.8f, 10-h, -2.8f, 5.6f, h, 5.6f);
            enamel.addBox(-2, 10.4f-h, -3, 6, h-.8f, 6);
            metal.addBox(0, 9-h/2f, -3.6f, 2, 2, 1);
        } else if (id.matches(".*(ankle|sprint_spikes).*")) {
            bone = Bone.ANKLE;
            base.addBox(-3, 8, -3, 6, 3, 6);
            enamel.addBox(-3.2f, 8.5f, -3.2f, 6.4f, 2, 6.4f);
            metal.addBox(-2, 9, -4, 4, 2, 1);
        } else if (id.matches(".*(staff|staves|rod|scythe|wand|maul|mallet|baton|blade|sword|rapier|dagger|archenemy|knife|scabbard).*")) {
            bone = Bone.BACK;
            base.addBox(-.8f, -10, 0, 1.6f, 21, 1.6f);
            metal.addBox(-2.5f, -6, -.4f, 5, 1, 2.4f);
            if (id.matches(".*(blade|sword|rapier|dagger|archenemy|knife|scabbard).*")) {
                enamel.addBox(-1.35f, -5, -.2f, 2.7f, 15, 2);
                metal.addBox(-1, 10, 0, 2, 2, 1.6f);
            } else {
                enamel.addBox(-1.6f, -11, -.8f, 3.2f, 5, 3.2f);
                metal.addBox(-.8f, -12, 0, 1.6f, 1, 1.6f);
                if (id.matches(".*(maul|mallet|scythe).*")) base.addBox(-5, -10, -1, 10, 3, 3.6f);
            }
        } else if (id.matches(".*(vial|flask|lantern|burner|brazier|censer|bowl).*")) {
            bone = Bone.WAIST;
            base.addBox(-1.9f, -1, -1.9f, 3.8f, 4, 3.8f).addBox(-1, -3, -1, 2, 2, 2);
            enamel.addBox(-2, -.5f, -2, 4, 3, 4);
            metal.addBox(-1.4f, -2, -1.4f, 2.8f, 1, 2.8f).addBox(-1.5f, 0, -2.2f, .6f, 1.6f, .5f);
        } else if (id.matches(".*(book|tome|tablet|folio|primer|map|grimoire|chart).*")) {
            bone = Bone.WAIST;
            base.addBox(-2.5f,-3,-1,5,6,2);
            enamel.addBox(-2.5f,-3,-1.5f,5,6,.5f);
            metal.addBox(-2.7f,-3,-1.7f,1,6,2.8f).addBox(0,-1,-2,2,2,.7f);
        } else if (id.matches(".*(belt|sash|buckle).*")) {
            bone = Bone.BELT;
            base.addBox(-4.4f, 9, -2.5f, 8.8f, 2.4f, 5);
            enamel.addBox(-4.6f, 9.5f, -2.7f, 9.2f, 1.4f, 5.4f);
            metal.addBox(-1.6f, 8.7f, -3.3f, 3.2f, 3, 1);
            if (id.contains("sash")) enamel.addBox(2, 11, -2.9f, 1.6f, 5, .8f);
        } else if (id.matches(".*(doll|totem|figur|spool).*")) {
            bone = Bone.WAIST;
            enamel.addBox(-1.4f, -3.6f, -1.4f, 2.8f, 2.8f, 2.8f);
            base.addBox(-1.6f, -.8f, -1.1f, 3.2f, 3, 2.2f);
            metal.addBox(-2.4f, -.5f, -.5f, .8f, 2, 1).addBox(1.6f, -.5f, -.5f, .8f, 2, 1)
                    .addBox(-.4f, -4.4f, -.4f, .8f, .8f, .8f);
        } else if (id.matches(".*(bell|chime).*")) {
            bone = Bone.WAIST;
            base.addBox(-.5f, -3.5f, -.5f, 1, 1, 1);
            metal.addBox(-1.5f, -2.5f, -1.5f, 3, 3, 3).addBox(-2, .5f, -2, 4, 1, 4);
            enamel.addBox(-1.6f, -1.5f, -1.6f, 3.2f, 1, 3.2f).addBox(-.6f, 1.5f, -.6f, 1.2f, 1.4f, 1.2f);
        } else if (id.matches(".*(flute|whistle|quill|stylus|stub|fork|stick|spindle).*")) {
            bone = Bone.WAIST;
            base.addBox(-.7f, -5, -.7f, 1.4f, 9, 1.4f);
            enamel.addBox(-1, -4, -1, 2, 3, 2);
            metal.addBox(-1, 0, -1, 2, 1, 2);
        } else if (id.matches(".*_fan$")) {
            bone = Bone.WAIST;
            base.addBox(-3, -4.4f, -.5f, 6, 1.4f, 1);
            enamel.addBox(-2.6f, -3.8f, -.8f, 5.2f, 2.2f, 1.2f).addBox(-1.5f, -1.6f, -.8f, 3, 1.6f, 1.2f);
            metal.addBox(-.6f, 0, -.8f, 1.2f, 2, 1.2f);
        } else if (id.matches(".*(watch|dial|compass|chronograph|hourglass|orrery|mirror|lens|token|_seal).*")) {
            bone = Bone.CHEST;
            base.addBox(-3, -2, -1, 6, 4, 1.6f).addBox(-2, -3, -1, 4, 6, 1.6f);
            metal.addBox(-2.2f, -2.2f, -1.4f, 4.4f, 4.4f, 1).addBox(-.6f, -4, -.8f, 1.2f, 1, 1);
            enamel.addBox(-1.7f, -1.7f, -1.7f, 3.4f, 3.4f, 1);
        } else if (id.matches(".*(fang|tooth|horn|scale|_tail_|feather).*")) {
            bone = Bone.CHEST;
            base.addBox(-2.5f, -3, -.6f, 5, 1, 1);
            metal.addBox(-1.4f, -2.4f, -1.2f, 2.8f, 1, 1.8f);
            enamel.addBox(-1.2f, -1.4f, -1.3f, 2.4f, 2, 1.7f).addBox(-.8f, .6f, -1.2f, 1.6f, 1.6f, 1.4f)
                    .addBox(-.4f, 2.2f, -1.1f, .8f, 1.2f, 1);
        } else if (id.matches(".*(lacrima|focus|bead|stone|relic).*")) {
            bone = Bone.CHEST;
            base.addBox(-2.5f, -2.5f, -.6f, 5, 5, 1);
            enamel.addBox(-2, -1.5f, -2.4f, 4, 3, 3).addBox(-1.5f, -2, -2.2f, 3, 4, 3);
            metal.addBox(-2.8f, -.6f, -1.7f, 1, 1.2f, 2).addBox(1.8f, -.6f, -1.7f, 1, 1.2f, 2)
                    .addBox(-.6f, -2.9f, -1.7f, 1.2f, 1, 2).addBox(-.6f, 1.9f, -1.7f, 1.2f, 1, 2);
        } else {
            bone = Bone.CHEST;
            base.addBox(-2,-2,-1,4,4,2);
            metal.addBox(-1.5f,-1.5f,-1.4f,3,3,2).addBox(-.5f,-3,-.5f,1,1,1);
            enamel.addBox(-1,-1,-2,2,2,1);
            if (id.matches(".*(chime|bead|doll|ribbon|charm|locket|pendant).*"))
                for (int x : new int[]{-1, 1}) enamel.addBox(x-.5f,2,-.6f,1,2,1.2f);
        }
        var mesh = new MeshDefinition();
        var root = mesh.getRoot();
        root.addOrReplaceChild("ink", base, PartPose.ZERO);
        root.addOrReplaceChild("metal", metal, PartPose.ZERO);
        root.addOrReplaceChild("enamel", enamel, PartPose.ZERO);
        model = LayerDefinition.create(mesh, 64, 64).bakeRoot();
    }

    void draw(PoseStack stack, MultiBufferSource buffers, int light, PlayerModel<AbstractClientPlayer> player) {
        stack.pushPose();
        switch (bone) {
            case HEAD -> player.head.translateAndRotate(stack);
            case ANKLE -> player.leftLeg.translateAndRotate(stack);
            case WRIST -> player.leftArm.translateAndRotate(stack);
            case CHEST, WAIST, BACK, BELT -> {
                player.body.translateAndRotate(stack);
                if (bone == Bone.BACK) {
                    stack.translate(0, .36, .24);
                    stack.mulPose(com.mojang.math.Axis.ZP.rotationDegrees(32));
                } else if (bone == Bone.WAIST) stack.translate(.23, .67, -.29);
                else if (bone == Bone.CHEST) stack.translate(0, .27, -.25);
            }
        }
        var buf = buffers.getBuffer(RenderType.armorCutoutNoCull(CLOTH));
        model.getChild("ink").render(stack, buf, light, OverlayTexture.NO_OVERLAY, 0xff231e32);
        model.getChild("metal").render(stack, buf, light, OverlayTexture.NO_OVERLAY, trim);
        model.getChild("enamel").render(stack, buf, light, OverlayTexture.NO_OVERLAY, color);
        stack.popPose();
    }
}
