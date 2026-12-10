package com.arcaneguilds.magic.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.vehicle.AbstractMinecart;
import net.minecraft.world.entity.vehicle.Boat;

/**
 * Step 3.2 (Evan picked 3.1 recs 4 and 5): the "Full" countdown icon beside the spell bar, and the
 * motion-sickness green wobble and subtitle. Own screen only.
 */
final class SlayerHud {
    private SlayerHud() {}

    static void draw(GuiGraphics g) {
        var mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return;
        long now = mc.level.getGameTime();
        int cx = g.guiWidth() / 2, bottom = g.guiHeight();
        long left = ClientPayloads.fullUntil - now;
        if (left > 0) {
            int rgb = PlayerMenuScreen.elementColour(ClientPayloads.fullElement);
            int x = cx - 91 - 30, y = bottom - 22;
            g.fill(x - 1, y - 1, x + 19, y + 19, 0xff1a1410);
            g.fill(x, y, x + 18, y + 18, 0xff000000 | rgb);
            // Countdown ring as a shrinking bar under the icon (200 ticks = 10 s).
            int w = (int) Math.round(18 * Math.min(1.0, left / 200.0));
            g.fill(x, y + 19, x + w, y + 21, 0xffffffff);
            g.drawCenteredString(mc.font, Component.translatable("lost.arcaneguilds.full"), x + 9, y - 10, 0xffffffff);
        }
        var vehicle = mc.player.getVehicle();
        boolean riding = vehicle instanceof Boat || vehicle instanceof AbstractMinecart || vehicle instanceof AbstractHorse;
        var own = ClientPayloads.trackedRank(mc.player.getId());
        if (riding && own != null && own.lost() && mc.player.hasEffect(MobEffects.CONFUSION)) {
            float wobble = LedgerEffects.low() ? 0 : (float) Math.sin(now * 0.2) * 0.5f + 0.5f;
            int alpha = (int) (28 + 22 * wobble);
            g.fill(0, 0, g.guiWidth(), g.guiHeight(), (alpha << 24) | 0x5FAF3A);
            g.drawCenteredString(mc.font, Component.translatable("lost.arcaneguilds.sick"), cx, bottom - 72, 0xffcfe8a0);
        }
    }
}
