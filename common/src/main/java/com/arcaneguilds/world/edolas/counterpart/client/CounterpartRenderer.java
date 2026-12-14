package com.arcaneguilds.world.edolas.counterpart.client;

import com.arcaneguilds.world.edolas.counterpart.Counterpart;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.resources.ResourceLocation;

/** E3.6: a counterpart on the player model, in its owner's mirrored skin. */
public class CounterpartRenderer extends HumanoidMobRenderer<Counterpart, PlayerModel<Counterpart>> {
    public CounterpartRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new PlayerModel<>(ctx.bakeLayer(ModelLayers.PLAYER), false), 0.5f);
    }

    @Override
    public ResourceLocation getTextureLocation(Counterpart c) {
        var owner = c.owner();
        return owner == null ? DefaultPlayerSkin.getDefaultTexture() : MirrorSkins.texture(owner);
    }
}
