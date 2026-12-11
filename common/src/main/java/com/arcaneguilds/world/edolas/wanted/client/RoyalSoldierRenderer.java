package com.arcaneguilds.world.edolas.wanted.client;

import com.arcaneguilds.world.edolas.wanted.RoyalSoldier;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;

/** E3.2: Royal soldiers and Fairy Hunters, drawn on the plain humanoid shape with our own skins (E3.4 brings their own models). */
public class RoyalSoldierRenderer extends HumanoidMobRenderer<RoyalSoldier, HumanoidModel<RoyalSoldier>> {
    private static final ResourceLocation SOLDIER = ResourceLocation.fromNamespaceAndPath("arcaneguilds", "textures/entity/royal_soldier.png");
    private static final ResourceLocation HUNTER = ResourceLocation.fromNamespaceAndPath("arcaneguilds", "textures/entity/fairy_hunter.png");

    public RoyalSoldierRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new HumanoidModel<>(ctx.bakeLayer(ModelLayers.PLAYER)), 0.5f);
    }

    @Override
    public ResourceLocation getTextureLocation(RoyalSoldier soldier) {
        return soldier.rank() == RoyalSoldier.Rank.HUNTER ? HUNTER : SOLDIER;
    }
}
