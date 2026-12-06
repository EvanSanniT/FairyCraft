package com.arcaneguilds.fabric;

import com.arcaneguilds.core.ArcaneGuilds;
import com.arcaneguilds.magic.Casting;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.networking.v1.EntityTrackingEvents;
import net.minecraft.server.level.ServerPlayer;

public class FabricFairyCraft implements ModInitializer {
    public void onInitialize() {
        // Register attachment codecs before the first entity is decoded.
        FabricStore.register();
        ArcaneGuilds.init();
        EntityTrackingEvents.START_TRACKING.register(
                (entity, viewer) -> {
                    if (entity instanceof ServerPlayer mage) Casting.track(viewer, mage);
                });
    }
}
