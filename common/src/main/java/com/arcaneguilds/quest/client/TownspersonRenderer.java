package com.arcaneguilds.quest.client;

import com.arcaneguilds.quest.Townsperson;
import com.arcaneguilds.quest.Townsperson.Mood;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

import java.util.ArrayList;
import java.util.List;

/** The people of Fiore's towns on the player model: they talk with their hands, dance, and what they say stands over them. */
public class TownspersonRenderer extends HumanoidMobRenderer<Townsperson, PlayerModel<Townsperson>> {
    /** How far their words can be read, and how wide a line of them gets. */
    private static final double HEARD = 14;
    private static final int LINE = 34;

    public TownspersonRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new Model(ctx.bakeLayer(ModelLayers.PLAYER)), .5f);
        addLayer(new StrawHat(this));
    }

    @Override
    public ResourceLocation getTextureLocation(Townsperson who) {
        String look = who.look();
        if (!look.matches("[a-z0-9_]+")) look = "townsfolk";
        return ResourceLocation.fromNamespaceAndPath("arcaneguilds", "textures/entity/quest/" + look + ".png");
    }

    @Override
    protected boolean shouldShowName(Townsperson who) {
        return !who.says().isEmpty() && entityRenderDispatcher.distanceToSqr(who) < HEARD * HEARD && !Minecraft.getInstance().options.hideGui;
    }

    @Override
    protected void renderNameTag(Townsperson who, Component name, PoseStack pose, MultiBufferSource buffers, int light, float partial) {
        var lines = lines(who.says());
        pose.pushPose();
        pose.translate(0, .26 * (lines.size() - 1), 0);
        for (String line : lines) {
            super.renderNameTag(who, Component.literal(line), pose, buffers, light, partial);
            pose.translate(0, -.26, 0);
        }
        pose.popPose();
    }

    private static List<String> lines(String text) {
        var out = new ArrayList<String>();
        var line = new StringBuilder();
        for (String word : text.split(" ")) {
            if (!line.isEmpty() && line.length() + word.length() >= LINE) {
                out.add(line.toString());
                line.setLength(0);
            }
            line.append(line.isEmpty() ? "" : " ").append(word);
        }
        out.add(line.toString());
        return out;
    }

    /** A wide straw hat for those who work in the sun. */
    private static final class StrawHat extends RenderLayer<Townsperson, PlayerModel<Townsperson>> {
        StrawHat(RenderLayerParent<Townsperson, PlayerModel<Townsperson>> parent) {
            super(parent);
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, Townsperson who, float swing, float amount, float partial, float age, float yaw, float pitch) {
            if (!who.look().equals("town_farmer") && !who.look().equals("town_fisher")) return;
            var vc = buffers.getBuffer(RenderType.entitySolid(StoryMageRenderer.WHITE));
            pose.pushPose();
            getParentModel().head.translateAndRotate(pose);
            StoryMageRenderer.ExtraLayer.box(pose, vc, light, -.52f, -.5f, -.52f, .52f, -.44f, .52f, 222, 188, 104);
            StoryMageRenderer.ExtraLayer.box(pose, vc, light, -.3f, -.56f, -.3f, .3f, -.5f, .3f, 168, 60, 48);
            StoryMageRenderer.ExtraLayer.box(pose, vc, light, -.28f, -.72f, -.28f, .28f, -.56f, .28f, 234, 204, 124);
            pose.popPose();
        }
    }

    private static final class Model extends PlayerModel<Townsperson> {
        Model(ModelPart root) {
            super(root, false);
        }

        @Override
        public void setupAnim(Townsperson who, float swing, float amount, float age, float yaw, float pitch) {
            super.setupAnim(who, swing, amount, age, yaw, pitch);
            body.zRot = 0;
            float t = age + who.getId() * 7;
            if (who.mood() == Mood.DANCE) {
                float beat = t * Mth.PI / 10;                                // a step every half second
                rightArm.xRot = -2.5f + Mth.sin(beat) * .5f;
                leftArm.xRot = -2.5f - Mth.sin(beat) * .5f;
                rightArm.zRot = .35f + Mth.cos(beat * .5f) * .25f;
                leftArm.zRot = -.35f + Mth.cos(beat * .5f) * .25f;
                body.zRot = Mth.sin(beat * .5f) * .08f;
                rightLeg.xRot = Math.max(0, Mth.sin(beat)) * -.7f;
                leftLeg.xRot = Math.max(0, -Mth.sin(beat)) * -.7f;
                head.zRot = Mth.sin(beat * .5f) * .15f;
            } else {
                head.zRot = 0;
                if (who.mood() == Mood.FLEE) {
                    rightArm.xRot = -2.7f + Mth.sin(t * .6f) * .3f;
                    leftArm.xRot = -2.7f - Mth.sin(t * .6f) * .3f;
                } else if (!who.says().isEmpty()) {
                    rightArm.xRot = -.75f + Mth.sin(t * .22f) * .3f;
                    rightArm.zRot = .1f + Mth.cos(t * .17f) * .15f;
                }
            }
            hat.copyFrom(head);
            jacket.copyFrom(body);
            rightSleeve.copyFrom(rightArm);
            leftSleeve.copyFrom(leftArm);
            rightPants.copyFrom(rightLeg);
            leftPants.copyFrom(leftLeg);
        }
    }
}
