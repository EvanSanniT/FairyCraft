package com.arcaneguilds.fabric;

import com.arcaneguilds.magic.client.*;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;

public class FabricClient implements ClientModInitializer {
    public void onInitializeClient() {
        ClientEvents.init();
        WorldRenderEvents.AFTER_TRANSLUCENT.register(
                c ->
                        LedgerEffects.world(
                                c.matrixStack(),
                                c.camera().getPosition(),
                                c.tickCounter().getGameTimeDeltaPartialTick(false)));
    }
}
