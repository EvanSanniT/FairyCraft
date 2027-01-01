package com.arcaneguilds.fabric;

import com.arcaneguilds.magic.client.*;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;

public class FabricClient implements ClientModInitializer {
    public void onInitializeClient() {
        ClientEvents.init();
        // NeoForge reads this from the block model; Fabric has to be told
        net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap.INSTANCE.putBlock(
                com.arcaneguilds.core.registry.ModRegistry.STAR_VEIL.get(), net.minecraft.client.renderer.RenderType.translucent());
        net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback.EVENT.register(
                (type, renderer, layers, context) -> {
                    if (renderer instanceof net.minecraft.client.renderer.entity.player.PlayerRenderer player)
                        layers.register(new PlayerFormLayer(player));
                });
        WorldRenderEvents.BEFORE_ENTITIES.register(context -> PlayerFormLayer.beginWorld());
        WorldRenderEvents.AFTER_ENTITIES.register(context -> PlayerFormLayer.endWorld());
        WorldRenderEvents.AFTER_TRANSLUCENT.register(
                c ->
                        LedgerEffects.world(
                                c.matrixStack(),
                                c.camera().getPosition(),
                                c.tickCounter().getGameTimeDeltaPartialTick(false)));
    }
}
