package com.arcaneguilds.neoforge;

import com.arcaneguilds.core.ArcaneGuilds;
import com.arcaneguilds.magic.client.ClientEvents;
import com.arcaneguilds.magic.client.LedgerEffects;

import com.arcaneguilds.magic.client.PlayerFormLayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.*;
import net.neoforged.neoforge.client.event.*;

@Mod(value = ArcaneGuilds.MODID, dist = Dist.CLIENT)
@EventBusSubscriber(modid = ArcaneGuilds.MODID, value = Dist.CLIENT)
public final class NeoClient {
    public NeoClient(IEventBus modBus) {
        modBus.addListener(NeoClient::layers);
        ClientEvents.init();
    }

    private static void layers(EntityRenderersEvent.AddLayers event) {
        for (var skin : event.getSkins()) {
            if (event.getSkin(skin) instanceof PlayerRenderer renderer) renderer.addLayer(new PlayerFormLayer(renderer));
        }
    }

    @SubscribeEvent
    public static void render(RenderLevelStageEvent e) {
        if (e.getStage() == RenderLevelStageEvent.Stage.AFTER_SKY) PlayerFormLayer.beginWorld();
        if (e.getStage() == RenderLevelStageEvent.Stage.AFTER_ENTITIES) PlayerFormLayer.endWorld();
        if (e.getStage() == RenderLevelStageEvent.Stage.AFTER_PARTICLES)
            LedgerEffects.world(
                    e.getPoseStack(),
                    e.getCamera().getPosition(),
                    e.getPartialTick().getGameTimeDeltaPartialTick(false));
    }

    private static final double[] SHAKE = new double[2];

    /** Light camera shake from heavy magic impacts nearby (off in reduced motion or with /fc shake off). */
    @SubscribeEvent
    public static void shake(ViewportEvent.ComputeCameraAngles e) {
        com.arcaneguilds.magic.client.ImpactFx.cameraShake((float) e.getPartialTick(), SHAKE);
        if (SHAKE[0] == 0 && SHAKE[1] == 0) return;
        e.setYaw(e.getYaw() + (float) SHAKE[0]);
        e.setPitch(e.getPitch() + (float) SHAKE[1]);
    }

    @SubscribeEvent
    public static void hand(RenderHandEvent e) {
        LedgerEffects.hands(e.getHand(), e.getPoseStack(), e.getMultiBufferSource());
    }
}
