package com.arcaneguilds.world.edolas.raid.client;

import com.arcaneguilds.world.edolas.lacrima.EdolasRegistry;
import com.arcaneguilds.world.edolas.raid.DormaAnim;
import com.arcaneguilds.world.edolas.raid.LacrimaNode;
import com.arcaneguilds.world.edolas.raid.RaidRegistry;
import com.arcaneguilds.world.edolas.raid.RaidTurret;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.architectury.registry.client.level.entity.EntityRendererRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.EnergySwirlLayer;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/** E4.2: renderers for the Dorma Anim (with its glow and shield), the turrets and the lacrima nodes. */
public final class RaidRenderers {
    private RaidRenderers() {}

    static ResourceLocation tex(String name) {
        return ResourceLocation.fromNamespaceAndPath("arcaneguilds", "textures/entity/" + name + ".png");
    }

    static final ResourceLocation ATLAS = tex("dorma_anim");
    static final RenderType GLOW = RenderType.eyes(tex("dorma_anim_glow"));
    static final ResourceLocation SHIELD = tex("dorma_anim_shield");
    /** Model units to blocks: the model is drawn this many times its size. */
    static final float SCALE = 3.4F;

    public static void register() {
        EntityRendererRegistry.register(RaidRegistry.DORMA_ANIM, Dorma::new);
        EntityRendererRegistry.register(RaidRegistry.TURRET, Turret::new);
        EntityRendererRegistry.register(RaidRegistry.NODE, Node::new);
    }

    static final class Dorma extends MobRenderer<DormaAnim, DormaAnimModel> {
        Dorma(EntityRendererProvider.Context ctx) {
            super(ctx, new DormaAnimModel(DormaAnimModel.layer().bakeRoot()), 3.2f);
            addLayer(new EyesLayer<>(this) {
                @Override
                public RenderType renderType() {
                    return GLOW;
                }
            });
            addLayer(new Shield(this));
        }

        @Override
        public ResourceLocation getTextureLocation(DormaAnim e) {
            return ATLAS;
        }

        @Override
        protected void scale(DormaAnim e, PoseStack pose, float partial) {
            pose.scale(SCALE, SCALE, SCALE);
        }
    }

    /** The lacrima shield: a swirling lattice just outside the hull while it's up. */
    static final class Shield extends EnergySwirlLayer<DormaAnim, DormaAnimModel> {
        private final DormaAnimModel model = new DormaAnimModel(DormaAnimModel.layer().bakeRoot());

        Shield(RenderLayerParent<DormaAnim, DormaAnimModel> parent) {
            super(parent);
        }

        @Override
        protected float xOffset(float ticks) {
            return ticks * 0.008F;
        }

        @Override
        protected ResourceLocation getTextureLocation() {
            return SHIELD;
        }

        @Override
        protected EntityModel<DormaAnim> model() {
            return model;
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, DormaAnim e, float limbSwing, float limbAmount,
                           float partial, float age, float headYaw, float headPitch) {
            pose.pushPose();
            pose.scale(1.12F, 1.08F, 1.12F);
            pose.translate(0, -0.08F, 0);
            super.render(pose, buffers, light, e, limbSwing, limbAmount, partial, age, headYaw, headPitch);
            pose.popPose();
        }
    }

    static final class Turret extends EntityRenderer<RaidTurret> {
        private final RaidTurretModel model = new RaidTurretModel(RaidTurretModel.layer().bakeRoot());

        Turret(EntityRendererProvider.Context ctx) {
            super(ctx);
            shadowRadius = 0.8F;
        }

        @Override
        public void render(RaidTurret e, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
            pose.pushPose();
            pose.scale(-1, -1, 1);
            pose.translate(0, -1.501F, 0);
            model.root().getChild("head").yRot = Mth.DEG_TO_RAD * (180 + Mth.rotLerp(partial, e.yRotO, e.getYRot()));
            model.setupAnim(e, 0, 0, e.tickCount + partial, 0, 0);
            model.renderToBuffer(pose, buffers.getBuffer(model.renderType(ATLAS)), light, OverlayTexture.NO_OVERLAY);
            model.renderToBuffer(pose, buffers.getBuffer(GLOW), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
            pose.popPose();
            super.render(e, yaw, partial, pose, buffers, light);
        }

        @Override
        public ResourceLocation getTextureLocation(RaidTurret e) {
            return ATLAS;
        }
    }

    /** A floating lacrima crystal: the shard item drawn large, turning and full-bright. */
    static final class Node extends EntityRenderer<LacrimaNode> {
        private final ItemStack look = new ItemStack(EdolasRegistry.LACRIMA_SHARD.get());

        Node(EntityRendererProvider.Context ctx) {
            super(ctx);
            shadowRadius = 0;
        }

        @Override
        public void render(LacrimaNode e, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
            float t = e.tickCount + partial;
            pose.pushPose();
            pose.translate(0, 0.6 + Mth.sin(t * 0.08F) * 0.15, 0);
            pose.mulPose(Axis.YP.rotationDegrees(t * 3));
            pose.scale(2.2F, 2.2F, 2.2F);
            Minecraft.getInstance().getItemRenderer().renderStatic(look, ItemDisplayContext.GROUND, LightTexture.FULL_BRIGHT,
                    OverlayTexture.NO_OVERLAY, pose, buffers, e.level(), e.getId());
            pose.popPose();
            super.render(e, yaw, partial, pose, buffers, light);
        }

        @Override
        public ResourceLocation getTextureLocation(LacrimaNode e) {
            return ATLAS;
        }
    }

}
