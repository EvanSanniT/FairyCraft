package com.arcaneguilds.world.tartaros.client;

import com.arcaneguilds.world.tartaros.GateBossRules;
import com.arcaneguilds.world.tartaros.GateDemon;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;

/**
 * Tartaros T1.4, blocky pass: draws each gate demon as its box model ({@link DemonModel}) in its own skin, with a
 * second, full-bright pass for what glows (eyes, embers, ice, lanterns). The fx pass (DemonFx) adds the free
 * glows around it: orbs, rings, hail, smoke and the Curse sigil.
 */
public final class DemonRenderer extends MobRenderer<GateDemon, DemonModel> {
    /** How much bigger than a model unit each keeper stands (the King towers over the rest). */
    private static final float[] SCALE = {1.3f, 1.25f, 1.25f, 1.3f, 1.35f, 1.6f, 1.3f, 1.3f, 1.3f, 1.3f};
    private static final ResourceLocation[] SKIN = new ResourceLocation[GateBossRules.KINDS];
    private static final ResourceLocation[] GLOW = new ResourceLocation[GateBossRules.KINDS];

    static {
        for (int k = 0; k < GateBossRules.KINDS; k++) {
            SKIN[k] = ResourceLocation.fromNamespaceAndPath("arcaneguilds", "textures/entity/demon/" + DemonShapes.NAMES[k] + ".png");
            GLOW[k] = ResourceLocation.fromNamespaceAndPath("arcaneguilds", "textures/entity/demon/" + DemonShapes.NAMES[k] + "_glow.png");
        }
    }

    private final DemonModel[] models = new DemonModel[GateBossRules.KINDS];

    public DemonRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new DemonModel(0), 1.1f);
        for (int k = 0; k < models.length; k++) models[k] = new DemonModel(k);
        addLayer(new Glow(this));
    }

    /** Model units to blocks for this kind (shared with the fx pass so its glows sit on the body). */
    public static double blocksPerUnit(int kind) {
        return SCALE[Math.floorMod(kind, SCALE.length)] / 16.0;
    }

    @Override
    public void render(GateDemon demon, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        int k = demon.kind();
        model = models[k];
        shadowRadius = .85f * SCALE[k];
        super.render(demon, yaw, partial, pose, buffers, light);
    }

    @Override
    protected void scale(GateDemon demon, PoseStack pose, float partial) {
        float s = SCALE[demon.kind()];
        pose.scale(s, s, s);
    }

    @Override
    public ResourceLocation getTextureLocation(GateDemon demon) {
        return SKIN[demon.kind()];
    }

    /** The glowing pixels, full-bright; they pulse once the demon is enraged. */
    private static final class Glow extends RenderLayer<GateDemon, DemonModel> {
        Glow(DemonRenderer parent) {
            super(parent);
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, GateDemon demon, float stride,
                           float speed, float partial, float age, float yaw, float pitch) {
            if (demon.isInvisible()) return;
            int b = demon.enragedPose() ? 200 + (int) (55 * Mth.sin(age * .4f)) : 235;
            getParentModel().renderToBuffer(pose, buffers.getBuffer(RenderType.eyes(GLOW[demon.kind()])),
                    0xF000F0, OverlayTexture.NO_OVERLAY, FastColor.ARGB32.color(255, b, b, b));
        }
    }
}
