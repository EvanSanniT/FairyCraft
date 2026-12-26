package com.arcaneguilds.quest.client;

import com.arcaneguilds.quest.SceneProp;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemDisplayContext;

/** A {@link SceneProp}: its item, turning slowly above the ground. */
public class ScenePropRenderer extends EntityRenderer<SceneProp> {
    private final ItemRenderer items;

    public ScenePropRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        items = ctx.getItemRenderer();
    }

    @Override
    public ResourceLocation getTextureLocation(SceneProp prop) {
        return InventoryMenu.BLOCK_ATLAS;
    }

    @Override
    public void render(SceneProp prop, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        var item = prop.item();
        if (!item.isEmpty()) {
            float time = prop.tickCount + partial;
            pose.pushPose();
            pose.translate(0, .45 * prop.size() + Math.sin(time * .08) * .06, 0);
            pose.mulPose(Axis.YP.rotationDegrees(time * 2.2f));
            pose.scale(1.5f * prop.size(), 1.5f * prop.size(), 1.5f * prop.size());
            items.renderStatic(item, ItemDisplayContext.GROUND, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, pose, buffers, prop.level(), prop.getId());
            pose.popPose();
        }
        super.render(prop, yaw, partial, pose, buffers, light);
    }
}
