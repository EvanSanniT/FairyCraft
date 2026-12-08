package com.arcaneguilds.magic.client;

import com.arcaneguilds.magic.Move;
import com.arcaneguilds.magic.School;
import com.arcaneguilds.magic.client.fx.FxRenderTypes;
import com.arcaneguilds.magic.client.fx.Materials;
import com.arcaneguilds.magic.client.fx.SchoolFx;
import com.mojang.blaze3d.systems.RenderSystem;

import net.minecraft.client.AttackIndicatorStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/**
 * The two-slot spell HUD (style guide section 8), right of the hotbar: each slot shows the move's
 * school seal, a radial cooldown sweep in the school's edge colour, its Ethernano cost and a short
 * flash when it comes off cooldown; the slot your cast key fires is outlined and labelled with the
 * key. A slim Ethernano bar sits above, after a "Mana:" label, school-coloured with a moving shimmer,
 * flashing red when a cast fails for lack of Ethernano. An empty slot shows a dim padlock.
 *
 * <p>The Fiore Combat mod in the same pack draws its "Stam:" row with this exact shape (label at the
 * slot column, bar {@link #LABEL_W} px in) one row higher, so stamina stacks over mana. Keep
 * {@link #BAR_RISE} and {@link #LABEL_W} in step with it if this row moves.
 */
final class SpellHud {
    private SpellHud() {}

    static final int SLOT = 22, GAP = 2, SEAL_TILE = 128, SEAL_SHEET = 1024;
    /**
     * The mana row sits this far above the slots, so its label clears the picked slot's 2 px gold
     * frame: bar top at screen bottom − 31, label 2 px higher.
     */
    static final int BAR_RISE = 8;
    /** Width of the label column; the bar starts after it. */
    static final int LABEL_W = 30;
    private static final Component MANA_LABEL = Component.translatable("hud.arcaneguilds.mana");
    private static long failUntil, flashUntil;

    /** A cast of yours fizzled for lack of Ethernano or cooldown. */
    static void fail() {
        var mc = Minecraft.getInstance();
        if (mc.level != null) failUntil = mc.level.getGameTime() + 10;
    }

    /** Fraction of the cooldown sweep still covering a slot (1 = just cast, 0 = ready). */
    static double sweep(int remaining, int total) {
        if (remaining <= 0 || total <= 0) return 0;
        return Math.min(1, remaining / (double) total);
    }

    /** Is pixel (px, py) of a {@code size} square under a clockwise sweep starting at 12 o'clock? */
    static boolean covered(int px, int py, int size, double fraction) {
        if (fraction <= 0) return false;
        if (fraction >= 1) return true;
        double c = size / 2.0, dx = px + .5 - c, dy = py + .5 - c;
        double angle = Math.atan2(dx, -dy);
        if (angle < 0) angle += Math.PI * 2;
        // The covered part is what has not yet swept clear: the last `fraction` of the turn.
        return angle >= (1 - fraction) * Math.PI * 2;
    }

    /**
     * Both slots with cost and cooldown sweep. The picked slot (Shift + wheel) wears a gold frame
     * and the cast key's glyph; R casts it. A slot is lit while it can be cast; an empty slot shows
     * a dim padlock.
     */
    static void draw(GuiGraphics g, School school, Move[] slots, int[] cooldowns, int[] totals, int[] costs,
                     boolean[] usable, float mana, float max, String[] keys) {
        var mc = Minecraft.getInstance();
        if (school == null || mc.level == null) return;
        long now = mc.level.getGameTime();
        int cx = g.guiWidth() / 2;
        int x = cx + 91 + 8 + (mc.options.attackIndicator().get() == AttackIndicatorStatus.HOTBAR ? 22 : 0);
        int y = g.guiHeight() - SLOT - 1;
        SchoolFx fx = MagicFx.school(school.moves.getFirst());
        for (int i = 0; i < 2; i++) {
            if (lastCooldowns[i] > 0 && cooldowns[i] <= 0) flashes[i] = now + 3;
            lastCooldowns[i] = cooldowns[i];
            int sx = x + i * (SLOT + GAP);
            if (slots[i] == null) padlock(g, sx, y);
            else {
                if (i == ClientEvents.selected) {
                    // The picked move: a gold frame round the slot, brighter just after a pick.
                    int gold = now < pickedUntil ? 0xFFFFF0B0 : 0xFFE8B84A;
                    g.fill(sx - 2, y - 2, sx + SLOT + 2, y, gold);
                    g.fill(sx - 2, y + SLOT, sx + SLOT + 2, y + SLOT + 2, gold);
                    g.fill(sx - 2, y, sx, y + SLOT, gold);
                    g.fill(sx + SLOT, y, sx + SLOT + 2, y + SLOT, gold);
                }
                flashUntil = flashes[i];
                slot(g, sx, y, slots[i], usable[i] && cooldowns[i] <= 0, cooldowns[i], totals[i], costs[i], fx,
                        keys[i], now);
            }
        }
        g.drawString(mc.font, MANA_LABEL, x, y - BAR_RISE - 2, 0xFFA6E5EC, true);
        bar(g, x + LABEL_W, y - BAR_RISE, SLOT * 2 + GAP, mana, max, fx, now);
    }

    private static final long[] flashes = new long[2];
    private static long pickedUntil;

    /** A move was just picked with Shift + wheel: its frame flashes briefly. */
    static void picked() {
        var mc = Minecraft.getInstance();
        if (mc.level != null) pickedUntil = mc.level.getGameTime() + 4;
    }
    private static final int[] lastCooldowns = new int[2];

    private static void slot(GuiGraphics g, int x, int y, Move m, boolean active, int cooldown, int total, int costValue,
                             SchoolFx fx, String key, long now) {
        g.fill(x, y, x + SLOT, y + SLOT, 0xC0161220);
        int border = active ? 0xFF000000 | fx.primary : 0xFF3A3346;
        g.fill(x, y, x + SLOT, y + 1, border);
        g.fill(x, y + SLOT - 1, x + SLOT, y + SLOT, border);
        g.fill(x, y, x + 1, y + SLOT, border);
        g.fill(x + SLOT - 1, y, x + SLOT, y + SLOT, border);
        // Seal signature: the school's outer ring and emblem from the seal sheet.
        RenderSystem.enableBlend();
        if (!active) RenderSystem.setShaderColor(.55f, .55f, .6f, 1);
        int base = fx.sealLayer(0), emblem = fx.sealLayer(2);
        blitSeal(g, base, x + 2, y + 2, SLOT - 4);
        blitSeal(g, emblem, x + 4, y + 4, SLOT - 8);
        if (active) {
            // A second, additive pass lifts dark school colours (Demon, Fire) off the dark slot.
            RenderSystem.blendFunc(com.mojang.blaze3d.platform.GlStateManager.SourceFactor.SRC_ALPHA,
                    com.mojang.blaze3d.platform.GlStateManager.DestFactor.ONE);
            blitSeal(g, base, x + 2, y + 2, SLOT - 4);
            blitSeal(g, emblem, x + 4, y + 4, SLOT - 8);
            RenderSystem.defaultBlendFunc();
        }
        RenderSystem.setShaderColor(1, 1, 1, 1);
        RenderSystem.disableBlend();
        double f = sweep(cooldown, total > 0 ? total : m.cooldown);
        if (f > 0) {
            int c = 0xA0000000 | Materials.darken(fx.edge, .45f);
            int inner = SLOT - 2;
            for (int py = 0; py < inner; py++)
                for (int px = 0; px < inner; px++)
                    if (covered(px, py, inner, f)) g.fill(x + 1 + px, y + 1 + py, x + 2 + px, y + 2 + py, c);
        }
        if (active && now < flashUntil) g.fill(x + 1, y + 1, x + SLOT - 1, y + SLOT - 1, 0x90FFFFFF);
        var font = Minecraft.getInstance().font;
        var pose = g.pose();
        pose.pushPose();
        pose.translate(x, y, 0);
        pose.scale(.5f, .5f, 1);
        String cost = Integer.toString(costValue > 0 ? costValue : m.cost);
        g.drawString(font, cost, SLOT * 2 - 3 - font.width(cost), SLOT * 2 - 10, 0xFFA6E5EC, true);
        g.drawString(font, key, 3, 3, active ? 0xFFF3E8CC : 0xFF8A8296, true);
        pose.popPose();
    }

    private static void blitSeal(GuiGraphics g, int layer, int x, int y, int size) {
        int col = layer % 8, row = layer / 8;
        g.blit(FxRenderTypes.SEALS, x, y, size, size, col * SEAL_TILE, row * SEAL_TILE, SEAL_TILE, SEAL_TILE,
                SEAL_SHEET, SEAL_SHEET);
    }

    private static void padlock(GuiGraphics g, int x, int y) {
        g.fill(x, y, x + SLOT, y + SLOT, 0x80161220);
        int c = 0xFF4A4458;
        g.fill(x + 7, y + 10, x + 15, y + 17, c);
        g.fill(x + 8, y + 6, x + 9, y + 10, c);
        g.fill(x + 13, y + 6, x + 14, y + 10, c);
        g.fill(x + 8, y + 5, x + 14, y + 6, c);
        g.fill(x + 10, y + 12, x + 12, y + 15, 0xFF1C1826);
    }

    private static void bar(GuiGraphics g, int x, int y, int w, float mana, float max, SchoolFx fx, long now) {
        g.fill(x, y, x + w, y + 3, 0xC0161220);
        boolean failing = now < failUntil;
        int fill = max <= 0 ? 0 : (int) (w * Math.clamp(mana / max, 0, 1));
        int color = failing && (now & 2) == 0 ? 0xFFE04A4A : 0xFF000000 | fx.primary;
        g.fill(x, y, x + fill, y + 3, color);
        if (fill > 4) {
            int band = (int) ((now * 2) % (w + 12)) - 6;
            int a = Math.max(x, x + band), b = Math.min(x + fill, x + band + 4);
            if (b > a) g.fill(a, y, b, y + 3, 0x60FFFFFF);
        }
    }
}
