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

    private static long readySince = Long.MIN_VALUE;

    /**
     * Evan's pick 4 after step 3.8 (Dec 14): the equipped power-up as a pixel ring left of the hotbar. It drains
     * clockwise through the shared cooldown with the seconds left inside, burns full and pulses in the power-up's
     * colour while it's on, and flashes once when it's ready again. Own screen only.
     */
    static void powerRing(GuiGraphics g, com.arcaneguilds.magic.kit.PowerUpDef power, String school, long readyIn,
                          boolean active, String key) {
        var mc = Minecraft.getInstance();
        if (mc.level == null) return;
        long now = mc.level.getGameTime();
        int tint = PowerUpVisuals.tint(power, school) & 0xFFFFFF;
        boolean full = ClientPayloads.fullUntil > now;
        boolean hasOffhand = mc.player != null && !mc.player.getOffhandItem().isEmpty();
        var pos = HudMath.layoutSlayerLeft(g.guiWidth(), g.guiHeight(), full, true, hasOffhand);
        int size = 20, cx = pos.ringCx(), cy = pos.ringCy();
        double fill = active || readyIn <= 0 ? 1 : 1 - readyIn / (double) com.arcaneguilds.magic.PowerUps.COOLDOWN;
        if (readyIn > 0 || active) readySince = Long.MIN_VALUE;
        else if (readySince == Long.MIN_VALUE) readySince = now;
        float flash = readySince == Long.MIN_VALUE ? 0 : (float) Math.max(0, 1 - (now - readySince) / 16.0);
        float pulse = active ? (float) (.75 + .25 * Math.sin(now * .35)) : 1;
        g.fill(cx - size / 2 + 3, cy - size / 2 + 3, cx + size / 2 - 3, cy + size / 2 - 3, 0xc81a1410);
        int dots = 32;
        for (int i = 0; i < dots; i++) {
            double t = i / (double) dots, ang = -Math.PI / 2 + t * Math.PI * 2;
            int px = cx + (int) Math.round(Math.cos(ang) * (size / 2.0 - 1.5)) - 1;
            int py = cy + (int) Math.round(Math.sin(ang) * (size / 2.0 - 1.5)) - 1;
            boolean lit = t < fill;
            int rgb = !lit ? 0x3a332c : readyIn > 0 && !active ? 0x9a948c : tint;
            if (lit && (flash > 0 || active)) rgb = mix(rgb, 0xFFFFFF, Math.max(flash, active ? 1 - pulse : 0));
            g.fill(px - 1, py - 1, px + 3, py + 3, 0xff1a1410);
            g.fill(px, py, px + 2, py + 2, 0xff000000 | rgb);
        }
        String bare = key.replaceAll("[\\[\\]\\s]", "");
        if (bare.length() > 2) bare = bare.substring(0, 1);
        String label = readyIn > 0 && !active ? String.valueOf((readyIn + 19) / 20) : bare;
        g.drawCenteredString(mc.font, label, cx + 1, cy - 4, readyIn > 0 && !active ? 0xffc8c0b4 : 0xff000000 | tint);
        if (flash > 0) {
            int r = (int) (size / 2 + 4 * (1 - flash));
            int a = (int) (flash * 140) << 24;
            g.fill(cx - r, cy - r, cx + r, cy - r + 1, a | tint);
            g.fill(cx - r, cy + r - 1, cx + r, cy + r, a | tint);
            g.fill(cx - r, cy - r, cx - r + 1, cy + r, a | tint);
            g.fill(cx + r - 1, cy - r, cx + r, cy + r, a | tint);
        }
    }

    private static int mix(int a, int b, float t) {
        int r = (int) (((a >> 16) & 255) * (1 - t) + ((b >> 16) & 255) * t);
        int gr = (int) (((a >> 8) & 255) * (1 - t) + ((b >> 8) & 255) * t);
        int bl = (int) ((a & 255) * (1 - t) + (b & 255) * t);
        return r << 16 | gr << 8 | bl;
    }

    static void draw(GuiGraphics g) {
        var mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return;
        long now = mc.level.getGameTime();
        int cx = g.guiWidth() / 2, bottom = g.guiHeight();
        long left = ClientPayloads.fullUntil - now;
        if (left > 0) {
            int rgb = PlayerMenuScreen.elementColour(ClientPayloads.fullElement);
            boolean hasOffhand = !mc.player.getOffhandItem().isEmpty();
            boolean hasPower = !ClientPayloads.state.getString("powerup_equipped").isEmpty();
            var pos = HudMath.layoutSlayerLeft(g.guiWidth(), bottom, true, hasPower, hasOffhand);
            int x = pos.fullX(), y = pos.fullY();
            boolean flash = HudMath.isTimerFlashing((int) left) && (LedgerEffects.low() || (now & 3) < 2);
            g.fill(x - 1, y - 1, x + 19, y + 19, flash ? 0xFFFF5A5A : 0xff1a1410);
            g.fill(x, y, x + 18, y + 18, 0xff000000 | rgb);
            // Countdown bar under the icon (200 ticks = 10 s), with clear remaining time.
            int w = (int) Math.round(18 * Math.min(1.0, left / 200.0));
            g.fill(x, y + 19, x + w, y + 21, flash ? 0xFFFF5A5A : 0xffffffff);
            g.drawCenteredString(mc.font, Component.translatable("lost.arcaneguilds.full"), x + 9, y - 10,
                    flash ? 0xFFFF5A5A : 0xffffffff);
            String cd = HudMath.formatTimer((int) left);
            g.drawCenteredString(mc.font, cd, x + 9, y + 5, 0xffffffff);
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
