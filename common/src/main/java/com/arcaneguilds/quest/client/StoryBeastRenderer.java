package com.arcaneguilds.quest.client;

import com.arcaneguilds.quest.StoryBeast;
import com.arcaneguilds.world.edolas.raid.client.DormaAnimModel;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

import java.util.HashMap;
import java.util.Map;

/**
 * Draws the story's big beasts ({@link StoryBeast}) on the models in {@link StoryMeshes}, each with eyes that shine in the
 * dark; {@link StoryBeast#look()} picks the model. Their size comes from Minecraft's scale attribute.
 */
public class StoryBeastRenderer extends EntityRenderer<StoryBeast> {
    private final EntityRendererProvider.Context context;
    private final Map<String, Look> looks = new HashMap<>();

    public StoryBeastRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.context = context;
    }

    private Look look(StoryBeast e) {
        return looks.computeIfAbsent(e.look(), look -> new Look(context, look));
    }

    @Override
    public ResourceLocation getTextureLocation(StoryBeast e) {
        return look(e).getTextureLocation(e);
    }

    @Override
    protected float getShadowRadius(StoryBeast e) {
        return e.look().equals("jupiter_core") ? 0 : e.getBbWidth() * .6f;
    }

    @Override
    public void render(StoryBeast e, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        if (e.look().equals("jupiter_core")) return;                       // BossFightFx draws it
        if (e.look().equals("black_dragon") || e.look().equals("eclipse_dragon")) {
            if (!e.isInvisible()) com.arcaneguilds.magic.client.TeacherFx.storyDragon(pose, light, e.look(),
                    e.tickCount + partial, net.minecraft.util.Mth.rotLerp(partial, e.yBodyRotO, e.yBodyRot),
                    e.getBbHeight(), e.isAggressive() || e.swinging);
            super.render(e, yaw, partial, pose, buffers, light);
            return;
        }
        look(e).render(e, yaw, partial, pose, buffers, light);
    }

    private static ModelPart mesh(String look) {
        return (switch (look) {
            case "lullaby_demon" -> StoryMeshes.lullaby();
            case "ice_demon" -> StoryMeshes.ice_demon();
            case "giant_temple_rat" -> StoryMeshes.temple_rat();
            case "eclipse_dragon", "black_dragon" -> StoryMeshes.jade_dragon();
            case "dorma_anim" -> DormaAnimModel.layer();
            default -> StoryMeshes.ape();
        }).bakeRoot();
    }

    private static final class Look extends MobRenderer<StoryBeast, Model> {
        /** The raid's model is drawn small and scaled up; this makes it as tall as the others. */
        private static final float MACHINE = 1.4f;
        private final ResourceLocation skin;
        private final boolean machine;

        Look(EntityRendererProvider.Context context, String look) {
            super(context, new Model(look, mesh(look)), 1);
            machine = look.equals("dorma_anim");
            String path = "textures/entity/" + (machine ? "" : "story/") + look;
            skin = ResourceLocation.fromNamespaceAndPath("arcaneguilds", path + ".png");
            var glow = RenderType.eyes(ResourceLocation.fromNamespaceAndPath("arcaneguilds", path + "_glow.png"));
            addLayer(new EyesLayer<>(this) {
                @Override
                public RenderType renderType() {
                    return glow;
                }
            });
        }

        @Override
        public ResourceLocation getTextureLocation(StoryBeast e) {
            return skin;
        }

        @Override
        protected void scale(StoryBeast e, PoseStack pose, float partial) {
            if (machine) pose.scale(MACHINE, MACHINE, MACHINE);
        }
    }

    /** Moves every look; the parts carry the same names in each mesh, and a part a look doesn't have is skipped. */
    private static final class Model extends HierarchicalModel<StoryBeast> {
        private final String look;
        private final ModelPart root;
        private final Map<String, ModelPart> parts = new HashMap<>();

        Model(String look, ModelPart root) {
            this.look = look;
            this.root = root;
            collect(root);
            for (var name : switch (look) {                                 // HIDDEN in make_story_beasts.py lists the same parts
                case "hakobe_ape_king" -> new String[0];
                case "white_fur_alpha" -> new String[]{"crown", "beard", "spikes"};
                case "snow_vulcan" -> new String[]{"horns", "crown", "beard", "mantle", "spikes"};
                default -> new String[0];
            }) parts.get(name).visible = false;
        }

        private void collect(ModelPart part) {
            for (var name : NAMES)
                if (part.hasChild(name)) {
                    parts.put(name, part.getChild(name));
                    collect(part.getChild(name));
                }
            for (var side : new String[]{"wing_l", "wing_r"})
                if (part.hasChild(side) && part.getChild(side).hasChild("wing2")) parts.put(side + "2", part.getChild(side).getChild("wing2"));
        }

        private static final String[] NAMES = {"body", "neck", "head", "jaw", "arm_l", "arm_r", "leg_l", "leg_r", "fore_l", "fore_r", "hind_l", "hind_r", "wing_l", "wing_r",
                "tail", "tail2", "tail3", "horns", "crown", "beard", "mantle", "spikes"};

        @Override
        public ModelPart root() {
            return root;
        }

        private void turn(String name, float x, float y, float z) {
            var p = parts.get(name);
            if (p == null) return;
            p.xRot += x;
            p.yRot += y;
            p.zRot += z;
        }

        @Override
        public void setupAnim(StoryBeast e, float swing, float amount, float age, float yaw, float pitch) {
            root.getAllParts().forEach(ModelPart::resetPose);
            float step = Math.min(1, amount), hit = Mth.sin(attackTime * Mth.PI), breath = Mth.sin(age * .07f), pace = Mth.cos(swing * .45f) * step;
            boolean dragon = look.equals("eclipse_dragon"), rat = look.equals("giant_temple_rat");
            turn("head", pitch * Mth.DEG_TO_RAD * .7f - hit * .2f, yaw * Mth.DEG_TO_RAD * .7f, 0);
            turn("jaw", breath * .06f + hit * .5f, 0, 0);
            turn("body", breath * .015f + step * .06f, 0, 0);
            turn("leg_l", pace * .8f, 0, 0);
            turn("leg_r", -pace * .8f, 0, 0);
            turn("arm_l", -pace * .7f - .08f - hit * 1.9f + breath * .04f, 0, -.09f - breath * .03f);
            turn("arm_r", pace * .7f - .08f - hit * 1.9f - breath * .04f, 0, .09f + breath * .03f);
            turn("fore_l", pace * .6f - hit * .5f, 0, 0);
            turn("hind_r", pace * .6f, 0, 0);
            turn("fore_r", -pace * .6f, 0, 0);
            turn("hind_l", -pace * .6f, 0, 0);
            if (rat) {                                                      // hangs in the air under its whirling tail
                turn("tail", .55f, 0, 0);
                turn("tail2", Mth.sin(age * 1.3f) * .9f, Mth.cos(age * 1.3f) * .9f, 0);
                turn("tail3", Mth.sin(age * 1.3f - .6f) * .5f, Mth.cos(age * 1.3f - .6f) * .5f, 0);
                turn("leg_l", .25f + breath * .1f, 0, 0);
                turn("leg_r", .25f - breath * .1f, 0, 0);
                root.y = -5 - Mth.sin(age * .12f) * 2;
            } else {
                root.y = 0;
                turn("tail", 0, Mth.sin(age * .06f) * .2f, 0);
                turn("tail2", 0, Mth.sin(age * .06f - .8f) * .22f, 0);
                turn("tail3", 0, Mth.sin(age * .06f - 1.6f) * .25f, 0);
            }
            if (dragon) {                                                   // half open, and spread wide to strike
                float beat = Mth.sin(age * .09f) * .12f + hit * .6f;
                turn("neck", breath * .04f + hit * .4f, 0, 0);
                turn("wing_l", 0, -.25f, -.5f - beat);
                turn("wing_r", 0, .25f, .5f + beat);
                turn("wing_l2", 0, -.35f, .45f + beat * .6f);
                turn("wing_r2", 0, .35f, -.45f - beat * .6f);
            }
        }
    }
}
