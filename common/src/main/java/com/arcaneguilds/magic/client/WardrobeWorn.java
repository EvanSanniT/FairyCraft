package com.arcaneguilds.magic.client;

import com.arcaneguilds.core.ArcaneGuilds;
import com.arcaneguilds.magic.cosmetic.GuildMark;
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
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.resources.ResourceLocation;

import java.util.HashMap;
import java.util.Map;

/**
 * Step 4.13 (Part 1): Renders a player's equipped Wardrobe cosmetics onto their posed body:
 * original chunky 3D outfits, flowing chunky 3D capes, and guild marks ({@link GuildMark}).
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
        if (!undressed && look.cape() != null && !look.cape().isBlank()) {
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

        // 3. Guild Mark
        renderMark(stack, buffers, light, player.getSkin().model() == PlayerSkin.Model.SLIM, parent, look);
    }

    /**
     * The mark lies right on the skin, under coats and capes. {@code armorCutoutNoCull} pulls it a hair towards the
     * viewer, so it doesn't flicker against the skin from afar.
     */
    private static void renderMark(PoseStack stack, MultiBufferSource buffers, int light, boolean slim,
                                   PlayerModel<AbstractClientPlayer> parent, Wardrobe.Look look) {
        var quad = GuildMark.place(look.markSpot(), slim, look.markSize(), look.markDx(), look.markDy());
        if (quad == null) return;
        int ink = 0xFF000000 | Wardrobe.resolveMarkColour(look);
        VertexConsumer vc = buffers.getBuffer(RenderType.armorCutoutNoCull(GuildMarkArt.texture(look)));
        stack.pushPose();
        (switch (quad.part()) {
            case HEAD -> parent.head;
            case BODY -> parent.body;
            case RIGHT_ARM -> parent.rightArm;
            case LEFT_ARM -> parent.leftArm;
            case RIGHT_LEG -> parent.rightLeg;
            case LEFT_LEG -> parent.leftLeg;
        }).translateAndRotate(stack);
        var pose = stack.last();
        float nx = quad.face() == GuildMark.Face.RIGHT ? -1 : quad.face() == GuildMark.Face.LEFT ? 1 : 0;
        float nz = quad.face() == GuildMark.Face.FRONT ? -1 : quad.face() == GuildMark.Face.BACK ? 1 : 0;
        for (int i = 0; i < 4; i++) {
            float[] c = quad.corner()[i];
            vc.addVertex(pose, c[0] / 16f, c[1] / 16f, c[2] / 16f)
                    .setColor(ink)
                    .setUv(i == 1 || i == 2 ? 1 : 0, i >= 2 ? 1 : 0)
                    .setOverlay(OverlayTexture.NO_OVERLAY)
                    .setLight(light)
                    .setNormal(pose, nx, 0, nz);
        }
        stack.popPose();
    }
}
