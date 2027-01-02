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
        if (com.arcaneguilds.neoforge.film.Film.ON) film();
        com.arcaneguilds.law.client.LawClient.forgetName = net.minecraft.world.entity.player.Player::refreshDisplayName;
    }

    /** Trailer camera; only in film mode ({@code runFilmClient}). */
    private static void film() {
        var bus = net.neoforged.neoforge.common.NeoForge.EVENT_BUS;
        bus.addListener((ClientTickEvent.Pre e) ->
                com.arcaneguilds.neoforge.film.Film.clientTickStart(net.minecraft.client.Minecraft.getInstance()));
        bus.addListener((ClientTickEvent.Post e) -> com.arcaneguilds.neoforge.film.Film.clientTickEnd());
        bus.addListener((ViewportEvent.ComputeFov e) ->
                e.setFOV(com.arcaneguilds.neoforge.film.Film.fov(e.getFOV(), (float) e.getPartialTick())));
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

    /** Bosses with their bar above their head don't have one on the screen as well. */
    @SubscribeEvent
    public static void bossBar(CustomizeGuiOverlayEvent.BossEventProgress e) {
        if (!com.arcaneguilds.magic.client.OverheadBars.take(e.getBossEvent())) return;
        e.setIncrement(0);
        e.setCanceled(true);
    }

    @SubscribeEvent
    public static void bossName(RenderNameTagEvent e) {
        if (com.arcaneguilds.magic.client.OverheadBars.named(e.getEntity()))
            e.setCanRender(net.neoforged.neoforge.common.util.TriState.FALSE);
    }

    @SubscribeEvent
    public static void hideHearts(RenderGuiLayerEvent.Pre e) {
        if (!net.neoforged.neoforge.client.gui.VanillaGuiLayers.PLAYER_HEALTH.equals(e.getName())
                || !ClientEvents.shouldHideVanillaHearts()) return;
        e.setCanceled(true);
        var mc = net.minecraft.client.Minecraft.getInstance();
        if (mc.player == null) return;
        int absorption = net.minecraft.util.Mth.ceil(mc.player.getAbsorptionAmount());
        if (absorption > 0) {
            int rows = net.minecraft.util.Mth.ceil(absorption / 20.0f);
            int rowHeight = Math.max(10 - (rows - 2), 3);
            int x = e.getGuiGraphics().guiWidth() / 2 - 91;
            int y = e.getGuiGraphics().guiHeight() - mc.gui.leftHeight;
            ClientEvents.drawAbsorptionHearts(e.getGuiGraphics(), mc.player, x, y, rowHeight, absorption);
            mc.gui.leftHeight += (rows - 1) * rowHeight + 10;
        }
    }
}
