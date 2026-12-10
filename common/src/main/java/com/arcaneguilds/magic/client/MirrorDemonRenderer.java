package com.arcaneguilds.magic.client;

import com.arcaneguilds.magic.LostTeacher;
import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.resources.ResourceLocation;

/**
 * Step 3.2: the Tartaros mirror demon looks like you. It wears the viewer's own skin on the player model, drawn
 * in shadow (low light), and {@code TeacherFx} adds the demon's horns, red eyes and the cold curse marks.
 */
public class MirrorDemonRenderer extends MobRenderer<LostTeacher, PlayerModel<LostTeacher>> {
    public MirrorDemonRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new PlayerModel<>(ctx.bakeLayer(ModelLayers.PLAYER), false), 0.5f);
    }

    @Override
    public ResourceLocation getTextureLocation(LostTeacher demon) {
        var you = Minecraft.getInstance().player;
        return you != null ? you.getSkin().texture() : DefaultPlayerSkin.getDefaultTexture();
    }

    @Override
    public void render(LostTeacher demon, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        // Shadowed: a dim block/sky light keeps the skin readable but dark, like a silhouette of you.
        super.render(demon, yaw, partial, pose, buffers, net.minecraft.client.renderer.LightTexture.pack(2, 3));
    }
}
