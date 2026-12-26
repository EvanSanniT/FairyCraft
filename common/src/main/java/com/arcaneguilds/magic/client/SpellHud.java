package com.arcaneguilds.magic.client;

import com.arcaneguilds.magic.MagicKits;
import com.arcaneguilds.magic.School;
import com.arcaneguilds.magic.client.fx.FxRenderTypes;
import com.arcaneguilds.magic.client.fx.Materials;
import com.arcaneguilds.magic.client.fx.SchoolFx;
import com.arcaneguilds.magic.kit.MoveDef;
import com.mojang.blaze3d.systems.RenderSystem;

import net.minecraft.client.AttackIndicatorStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/**
 * The spell HUD right of the hotbar (2-4 slots, step 2.6), reading slot MoveDefs from {@link com.arcaneguilds.magic.MagicKits}.
 */
final class SpellHud {
    private SpellHud() {}

    static final int SLOT = 22, GAP = 2, SEAL_TILE = 128, SEAL_SHEET_W = 1024, SEAL_SHEET_H = 2048;
    private static long failUntil, flashUntil;
    /** Step 2.11: the move level (1-5) of the slot being drawn, shown bottom-left from Level 2. */
    private static int slotLevel = 1;

    static void fail() {
        var mc = Minecraft.getInstance();
        if (mc.level != null) failUntil = mc.level.getGameTime() + 10;
    }

    static double sweep(int remaining, int total) {
        if (remaining <= 0 || total <= 0) return 0;
        return Math.min(1, remaining / (double) total);
    }

    static boolean covered(int px, int py, int size, double fraction) {
        if (fraction <= 0) return false;
        if (fraction >= 1) return true;
        double c = size / 2.0, dx = px + .5 - c, dy = py + .5 - c;
        double angle = Math.atan2(dx, -dy);
        if (angle < 0) angle += Math.PI * 2;
        return angle >= (1 - fraction) * Math.PI * 2;
    }

    static void draw(GuiGraphics g, School school, MoveDef[] slots, int[] cooldowns, int[] totals, int[] costs,
                     boolean[] usable, float mana, float max, String[] keys) {
        draw(g, school, slots, cooldowns, totals, costs, usable, mana, max, keys, slots.length);
    }

    /** Columns that fit right of the hotbar; 4 slots wrap to 2x2 on narrow screens (GUI scale 4 at 720p). */
    static int columns(int n, int x, int guiWidth) {
        return HudMath.columns(n, x, guiWidth);
    }

    /**
     * Step 2.6: 2-4 slots. The selected slot sits 3 px higher in a gold frame; slots past {@code unlocked}
     * show a padlock (rank-locked), empty unlocked slots an empty frame.
     */
    static void draw(GuiGraphics g, School school, MoveDef[] slots, int[] cooldowns, int[] totals, int[] costs,
                     boolean[] usable, float mana, float max, String[] keys, int unlocked) {
        draw(g, school, slots, cooldowns, totals, costs, usable, null, mana, max, keys, unlocked);
    }

    static void draw(GuiGraphics g, School school, MoveDef[] slots, int[] cooldowns, int[] totals, int[] costs,
                     boolean[] usable, HudMath.BlockReason[] reasons, float mana, float max, String[] keys, int unlocked) {
        var mc = Minecraft.getInstance();
        if (school == null || mc.level == null) return;
        long now = mc.level.getGameTime();
        int n = Math.min(MAX, slots.length);
        var layout = HudMath.layoutSpellBar(g.guiWidth(), g.guiHeight(), n,
                mc.options.attackIndicator().get() == AttackIndicatorStatus.HOTBAR);
        int x = layout.x(), cols = layout.cols(), rows = layout.rows(), y0 = layout.y0();
        SchoolFx fx = slots[0] != null ? MagicFx.school(slots[0]) : MagicFx.school(school.id);
        for (int i = 0; i < n; i++) {
            if (lastCooldowns[i] > 0 && cooldowns[i] <= 0) flashes[i] = now + 3;
            lastCooldowns[i] = cooldowns[i];
            int sx = x + (i % cols) * (SLOT + GAP);
            int y = y0 + (i / cols) * (SLOT + GAP + 3) - (i == ClientEvents.selected && slots[i] != null ? 3 : 0);
            if (slots[i] == null) {
                if (i < unlocked) empty(g, sx, y);
                else padlock(g, sx, y);
            } else {
                if (i == ClientEvents.selected) {
                    int gold = now < pickedUntil ? 0xFFFFF0B0 : 0xFFE8B84A;
                    g.fill(sx - 2, y - 2, sx + SLOT + 2, y, gold);
                    g.fill(sx - 2, y + SLOT, sx + SLOT + 2, y + SLOT + 2, gold);
                    g.fill(sx - 2, y, sx, y + SLOT, gold);
                    g.fill(sx + SLOT, y, sx + SLOT + 2, y + SLOT, gold);
                }
                flashUntil = flashes[i];
                slotLevel = Math.max(1, ClientPayloads.state.getInt("lvl" + (i + 1)));
                if (levelledUp(i, slots[i].id(), slotLevel)) {
                    levelUntil[i] = now + LEVEL_FLASH_TICKS;
                    levelChime(slotLevel);
                }
                if (benchLevelUp == i) levelUntil[i] = now + LEVEL_FLASH_TICKS / 2;
                HudMath.BlockReason reason = reasons != null && i < reasons.length ? reasons[i]
                        : HudMath.blockReason(cooldowns[i], mana, costs[i], usable[i] || mana + 1e-4f < costs[i], true);
                slot(g, sx, y, slots[i], usable[i] && cooldowns[i] <= 0, cooldowns[i], totals[i], costs[i], fx,
                        keys[i], now, reason);
                flashX[i] = sx;
                flashY[i] = y;
            }
        }
        int blockW = layout.blockW();
        MoveDef dodge = MagicKits.def(ClientPayloads.state.getString("dodge_id"));
        int[] dpos = dodge != null ? HudMath.dodgePos(layout, g.guiWidth(), g.guiHeight()) : null;
        if (dodge != null) {
            long since = Math.max(0, now - ClientPayloads.syncedAt);
            int dcd = (int) Math.max(0, ClientPayloads.state.getInt("dodge_cd") - since);
            int dcdt = ClientPayloads.state.getInt("dodge_cdt");
            int dcost = ClientPayloads.state.getInt("dodge_cost");
            int effCost = dcost > 0 ? dcost : dodge.cost();
            HudMath.BlockReason dReason = HudMath.blockReason(dcd, mana, effCost, true, true);
            dodgeSlot(g, dpos[0], dpos[1], dodge, mana >= effCost && dcd <= 0,
                    dcd, dcdt, dcost, fx, ClientEvents.glyph(ClientEvents.DODGE), dReason);
        }
        int selIdx = Math.clamp(ClientEvents.selected, 0, Math.max(0, n - 1));
        int selectedCost = selIdx < n && slots[selIdx] != null
                ? (costs[selIdx] > 0 ? costs[selIdx] : slots[selIdx].cost()) : 0;
        bar(g, x, y0 - 8, blockW, mana, max, selectedCost, fx, now);
        boolean dodgeBeside = dpos != null && dpos[0] >= x + blockW;
        boolean framed = formFrame(g, x, y0, blockW, rows, mana, now, dodgeBeside ? dpos[0] - 1 : g.guiWidth());
        // Drawn last so the Mana bar and the form frame never cover them. The tag is wider than a slot, so
        // neighbours that level up together sit at two heights.
        int tagY = y0 - (framed ? 33 : 19);
        for (int i = 0; i < n; i++)
            if (slots[i] != null && now < levelUntil[i]) levelFlash(g, flashX[i], flashY[i], tagY - i % 2 * 10, levelUntil[i] - now);
        // Evan (Dec 13): Memory Copy's stored spell, named in its own colour over the bar.
        MoveDef held = mc.player == null ? null : LedgerEffects.memory(mc.player.getId());
        if (held != null) {
            String label = "Memory: " + held.title();
            int tint = 0xFF000000 | MagicFx.tint(held, now);
            int lx = Math.max(2, Math.min(x + blockW - mc.font.width(label), g.guiWidth() - mc.font.width(label) - 2));
            g.drawString(mc.font, label, lx, tagY - 9, tint, true);
        }
        int chainW = dodgeBeside ? blockW + 22 : blockW;
        drawChainHud(g, x, y0, chainW, tagY - (held != null ? 18 : 9), fx, now);
        int selected = ClientEvents.selected;
        if (mc.screen == null && selected >= 0 && selected < n && slots[selected] != null) {
            String tip = ClientPayloads.state.getString("slot_power" + (selected + 1));
            if (!tip.isEmpty()) g.renderTooltip(mc.font, Component.literal(tip), flashX[selected], tagY - 18);
        }
    }

    // ---------------------------------------------------------------- step 2.12: level-up flash

    static final int LEVEL_FLASH_TICKS = 40;
    /** Bench only: the slot that shows the level-up flash mid-way (-1 none). */
    static int benchLevelUp = -1;
    private static final String[] lastIds = new String[SpellHud.MAX];
    private static final int[] lastLevels = new int[SpellHud.MAX];
    private static final long[] levelUntil = new long[SpellHud.MAX];
    private static final int[] flashX = new int[SpellHud.MAX], flashY = new int[SpellHud.MAX];

    /** True when the same move in slot {@code i} now shows a higher level than last frame (not on a swap). */
    static boolean levelledUp(int i, String id, int level) {
        boolean up = id.equals(lastIds[i]) && level > lastLevels[i];
        lastIds[i] = id;
        lastLevels[i] = level;
        return up;
    }

    /**
     * Step 2.12 (Evan's pick 3): a gold ring that pulses around the slot and a "LEVEL UP" tag rising above it
     * for two seconds when the move gains a level.
     */
    private static void levelFlash(GuiGraphics g, int x, int y, int tagY, long left) {
        float t = 1f - left / (float) LEVEL_FLASH_TICKS;
        boolean bright = ((left / 4) & 1) == 0;
        int gold = bright ? 0xFFFFE27A : 0xFFE8A93A;
        int pad = 3 + (int) (2 * Math.sin(t * Math.PI));
        g.fill(x - pad, y - pad, x + SLOT + pad, y - pad + 1, gold);
        g.fill(x - pad, y + SLOT + pad - 1, x + SLOT + pad, y + SLOT + pad, gold);
        g.fill(x - pad, y - pad, x - pad + 1, y + SLOT + pad, gold);
        g.fill(x + SLOT + pad - 1, y - pad, x + SLOT + pad, y + SLOT + pad, gold);
        var font = Minecraft.getInstance().font;
        var pose = g.pose();
        pose.pushPose();
        pose.translate(x + SLOT / 2f, tagY - 6 * t, 0);
        pose.scale(.75f, .75f, 1);
        String tag = "LEVEL UP";
        g.drawString(font, tag, -font.width(tag) / 2, 0, gold, true);
        pose.popPose();
    }

    /**
     * Step 2.13 (Evan's pick 3): a short bright chime on your own screen when a move levels up, rising a little
     * with each level and fuller at Level 5. Vanilla sounds layered, like the other magic sound stacks.
     */
    static void levelChime(int level) {
        var sm = Minecraft.getInstance().getSoundManager();
        float pitch = 1.2f + 0.1f * Math.clamp(level, 2, 5);
        sm.play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(
                net.minecraft.sounds.SoundEvents.AMETHYST_BLOCK_CHIME, pitch, 1.0f));
        sm.play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(
                net.minecraft.sounds.SoundEvents.NOTE_BLOCK_CHIME.value(), pitch, 0.5f));
        if (level >= com.arcaneguilds.magic.progress.Mastery.MAX_LEVEL)
            sm.play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(
                    net.minecraft.sounds.SoundEvents.PLAYER_LEVELUP, 1.4f, 0.4f));
    }

    /** Light enough to read on any background: the tint mixed 40% toward white. */
    static int lighten(int rgb) {
        int r = (rgb >> 16) & 0xFF, gr = (rgb >> 8) & 0xFF, b = rgb & 0xFF;
        r += (255 - r) * 2 / 5;
        gr += (255 - gr) * 2 / 5;
        b += (255 - b) * 2 / 5;
        return 0xFF000000 | r << 16 | gr << 8 | b;
    }

    /** Seconds of the full form left at {@code drainPerSec}; 0 when not draining. */
    static int secondsLeft(float mana, float drainPerSec) {
        return drainPerSec <= 0 ? 0 : (int) Math.ceil(Math.max(0, mana) / drainPerSec);
    }

    /**
     * Step 2.11 (Evan's pick 2): in a full transformation the spell bar gets a border in the form's colour,
     * plus a thin bar and a seconds count for how long the Mana keeps the form up.
     */
    private static boolean formFrame(GuiGraphics g, int x, int y0, int w, int rows, float mana, long now, int maxRight) {
        var st = ClientPayloads.state;
        MoveDef form = MagicKits.def(st.getString("in_form"));
        var power = MagicKits.active().powerUps().get(st.getString("powerup_active"));
        boolean exceedCarrying = st.getBoolean("exceed_carrying");
        float travelDrain = exceedCarrying ? st.getFloat("travel_drain") : 0f;
        float drain = st.getFloat("form_drain") + st.getFloat("powerup_drain") + travelDrain;
        long drained = Math.max(0, st.getLong("powerup_drained") - now);
        if (drain <= 0 && drained == 0) return false;
        int tint = drained > 0 ? 0xffa6a3ad : power != null
                ? lighten(PowerUpVisuals.tint(power, st.getString("school")))
                : form != null ? lighten(form.fx().resolvedTint(now, MagicFx.school(form).primary))
                : exceedCarrying ? 0xFFF4E6A2 : 0xffa6a3ad;
        int top = y0 - 16, bottom = y0 + rows * SLOT + (rows - 1) * (GAP + 3) + 2;
        int l = x - 4, r = Math.min(x + w + 4, maxRight);
        g.fill(l, top, r, top + 1, tint);
        g.fill(l, bottom, r, bottom + 1, tint);
        g.fill(l, top, l + 1, bottom + 1, tint);
        g.fill(r - 1, top, r, bottom + 1, tint);
        int ticksLeft = HudMath.ticksLeftFromDrain(mana, drain);
        int secs = secondsLeft(mana, drain);
        // The bar empties over the first minute shown; flashes clearly during the last 2 seconds (<= 40 ticks).
        float frac = drained > 0 ? Math.clamp(drained / 100f, 0f, 1f) : Math.clamp(ticksLeft / 1200f, 0f, 1f);
        boolean flashing = drained == 0 && HudMath.isTimerFlashing(ticksLeft);
        // A slow red pulse from 10 s left, then the fast flash.
        boolean pulseRed = flashing ? LedgerEffects.low() || (now & 3) < 2
                : drained == 0 && secs <= 10 && !LedgerEffects.low() && (now & 8) == 0;
        if (drained > 0 && !LedgerEffects.low() && (now & 4) != 0) tint = 0xff66636e;
        g.fill(x, y0 - 13, x + w, y0 - 11, 0xC0161220);
        g.fill(x, y0 - 13, x + (int) (w * frac), y0 - 11, pulseRed ? 0xFFE04A4A : tint);
        var f = Minecraft.getInstance().font;
        String timer = HudMath.formatTimer(ticksLeft);
        String label = drained > 0 ? Component.translatable("powerup.arcaneguilds.drained").getString()
                : power != null ? Component.translatable("powerup.arcaneguilds.drain_hud",
                        new java.text.DecimalFormat("0.#").format(drain), secs).getString()
                : exceedCarrying ? (!st.getString("exceed_name").isEmpty() ? st.getString("exceed_name") + " " : "Aera ") + timer
                : timer;
        int lx = Math.max(2, Math.min(r - f.width(label) - 1, g.guiWidth() - f.width(label) - 2));
        g.drawString(f, label, lx, top - 9, pulseRed ? 0xFFFF5A5A : tint, true);
        return true;
    }

    static final int MAX = 4;

    private static void drawChainHud(GuiGraphics g, int x, int y0, int blockW, int labelY, SchoolFx fx, long now) {
        var st = ClientPayloads.state;
        int count = st.getInt("chain_count");
        long until = st.getLong("chain_until");
        long calloutUntil = ClientPayloads.chainCalloutUntil();
        String calloutText = ClientPayloads.chainCalloutText();
        int baseTint = lighten(fx.primary) & 0x00FFFFFF;
        if (now < calloutUntil && !calloutText.isEmpty()) {
            float fade = Math.clamp((calloutUntil - now) / 15f, 0f, 1f);
            int alpha = Math.max(0x20, Math.round(fade * 255)) << 24;
            int col = alpha | baseTint;
            var font = Minecraft.getInstance().font;
            var pose = g.pose();
            pose.pushPose();
            pose.translate(x + blockW, labelY, 0);
            pose.scale(0.85f, 0.85f, 1f);
            g.drawString(font, calloutText, -font.width(calloutText), 0, col, true);
            pose.popPose();
            drawChainCounter(g, x, y0, blockW, "3", col);
            return;
        }
        // Openings: the next attack is stronger, so say by how much while it lasts.
        long openUntil = st.getLong("opening_until");
        if (now < openUntil && st.getInt("opening_bonus") > 0) {
            String text = Component.translatable("hud.arcaneguilds.opening", st.getInt("opening_bonus")).getString();
            var font = Minecraft.getInstance().font;
            int alpha = Math.max(0x20, Math.round(Math.clamp((openUntil - now) / 15f, 0f, 1f) * 255)) << 24;
            g.drawString(font, text, Math.max(2, x + blockW - font.width(text)), labelY, alpha | 0xFFE08A, true);
        }
        if (count <= 0 || count >= 3 || now >= until) return;
        float fade = Math.clamp((until - now) / 20f, 0.15f, 1f);
        int alpha = Math.max(0x24, Math.round(fade * 255)) << 24;
        drawChainCounter(g, x, y0, blockW, Integer.toString(count), alpha | baseTint);
    }

    private static void drawChainCounter(GuiGraphics g, int x, int y0, int blockW, String digit, int color) {
        var font = Minecraft.getInstance().font;
        int bw = 10, bh = 10;
        int bx = Math.min(x + blockW + 4, g.guiWidth() - bw - 2);
        // Against the screen edge the counter would cover the dodge icon, so it goes just above it.
        int by = bx < x + blockW ? y0 - bh : y0 + (SLOT - bh) / 2;
        int aBg = ((color >>> 24) * 192 / 255) << 24;
        g.fill(bx, by, bx + bw, by + bh, aBg | 0x161220);
        g.fill(bx, by, bx + bw, by + 1, color);
        g.fill(bx, by + bh - 1, bx + bw, by + bh, color);
        g.fill(bx, by, bx + 1, by + bh, color);
        g.fill(bx + bw - 1, by, bx + bw, by + bh, color);
        g.drawString(font, digit, bx + (bw - font.width(digit)) / 2 + 1, by + 1, color, false);
    }

    private static void dodgeSlot(GuiGraphics g, int x, int y, MoveDef m, boolean active, int cooldown, int total,
                                  int costValue, SchoolFx fx, String key, HudMath.BlockReason reason) {
        int size = 18;
        if (x < 0 || x + size > g.guiWidth()) return;
        g.fill(x, y, x + size, y + size, 0xC0161220);
        int border = active ? 0xFF000000 | fx.primary : 0xFF3A3346;
        g.fill(x, y, x + size, y + 1, border);
        g.fill(x, y + size - 1, x + size, y + size, border);
        g.fill(x, y, x + 1, y + size, border);
        g.fill(x + size - 1, y, x + size, y + size, border);
        RenderSystem.enableBlend();
        if (!active) RenderSystem.setShaderColor(.55f, .55f, .6f, 1);
        int seal = MagicFx.seal(m) * 3;
        blitSeal(g, seal, x + 2, y + 2, size - 4);
        blitSeal(g, seal + 2, x + 3, y + 3, size - 6);
        RenderSystem.setShaderColor(1, 1, 1, 1);
        RenderSystem.disableBlend();
        double f = sweep(cooldown, total > 0 ? total : m.cooldownTicks());
        if (f > 0) {
            int c = 0xA0000000 | Materials.darken(fx.edge, .45f);
            int inner = size - 2;
            for (int py = 0; py < inner; py++)
                for (int px = 0; px < inner; px++)
                    if (covered(px, py, inner, f)) g.fill(x + 1 + px, y + 1 + py, x + 2 + px, y + 2 + py, c);
        }
        var font = Minecraft.getInstance().font;
        if (cooldown > 0) {
            String cdText = HudMath.formatCooldown(cooldown);
            var pose = g.pose();
            pose.pushPose();
            pose.translate(x + size / 2f, y + size / 2f - 2.5f, 0);
            pose.scale(.7f, .7f, 1);
            g.drawString(font, cdText, -font.width(cdText) / 2, 0, 0xFFFFF4D2, true);
            pose.popPose();
        } else if (reason == HudMath.BlockReason.NO_MANA) {
            drawReasonIcon(g, x + size / 2, y + size / 2, reason);
        }
        var pose = g.pose();
        pose.pushPose();
        pose.translate(x, y, 0);
        pose.scale(.5f, .5f, 1);
        String tag = key.length() > 4 ? key.substring(0, 4) : key;
        g.drawString(font, tag, 3, 3, active ? 0xFFF3E8CC : 0xFF8A8296, true);
        String cost = com.arcaneguilds.magic.Power.shown(costValue > 0 ? costValue : m.cost());
        g.drawString(font, cost, size * 2 - 3 - font.width(cost), size * 2 - 10,
                reason == HudMath.BlockReason.NO_MANA ? 0xFFFF6E6E : 0xFFA6E5EC, true);
        pose.popPose();
    }

    private static void empty(GuiGraphics g, int x, int y) {
        g.fill(x, y, x + SLOT, y + SLOT, 0x60161220);
        int c = 0xFF3A3346;
        g.fill(x, y, x + SLOT, y + 1, c);
        g.fill(x, y + SLOT - 1, x + SLOT, y + SLOT, c);
        g.fill(x, y, x + 1, y + SLOT, c);
        g.fill(x + SLOT - 1, y, x + SLOT, y + SLOT, c);
    }

    private static final long[] flashes = new long[4];
    private static long pickedUntil;

    static void picked() {
        var mc = Minecraft.getInstance();
        if (mc.level != null) pickedUntil = mc.level.getGameTime() + 4;
    }

    private static final int[] lastCooldowns = new int[4];

    private static void slot(GuiGraphics g, int x, int y, MoveDef m, boolean active, int cooldown, int total, int costValue,
                             SchoolFx fx, String key, long now, HudMath.BlockReason reason) {
        g.fill(x, y, x + SLOT, y + SLOT, 0xC0161220);
        int border = active ? 0xFF000000 | fx.primary
                : reason == HudMath.BlockReason.NO_MANA ? 0xFF9E444A : 0xFF3A3346;
        g.fill(x, y, x + SLOT, y + 1, border);
        g.fill(x, y + SLOT - 1, x + SLOT, y + SLOT, border);
        g.fill(x, y, x + 1, y + SLOT, border);
        g.fill(x + SLOT - 1, y, x + SLOT, y + SLOT, border);
        RenderSystem.enableBlend();
        if (!active) RenderSystem.setShaderColor(.55f, .55f, .6f, 1);
        int base = MagicFx.seal(m) * 3, emblem = base + 2;
        blitSeal(g, base, x + 2, y + 2, SLOT - 4);
        blitSeal(g, emblem, x + 4, y + 4, SLOT - 8);
        if (active) {
            RenderSystem.blendFunc(com.mojang.blaze3d.platform.GlStateManager.SourceFactor.SRC_ALPHA,
                    com.mojang.blaze3d.platform.GlStateManager.DestFactor.ONE);
            blitSeal(g, base, x + 2, y + 2, SLOT - 4);
            blitSeal(g, emblem, x + 4, y + 4, SLOT - 8);
            RenderSystem.defaultBlendFunc();
        }
        RenderSystem.setShaderColor(1, 1, 1, 1);
        RenderSystem.disableBlend();
        double f = sweep(cooldown, total > 0 ? total : m.cooldownTicks());
        if (f > 0) {
            int c = 0xA0000000 | Materials.darken(fx.edge, .45f);
            int inner = SLOT - 2;
            for (int py = 0; py < inner; py++)
                for (int px = 0; px < inner; px++)
                    if (covered(px, py, inner, f)) g.fill(x + 1 + px, y + 1 + py, x + 2 + px, y + 2 + py, c);
        }
        if (active && now < flashUntil) g.fill(x + 1, y + 1, x + SLOT - 1, y + SLOT - 1, 0x90FFFFFF);
        var font = Minecraft.getInstance().font;
        if (cooldown > 0) {
            // Centered cooldown text: whole seconds above 3 s ("4s"), one decimal below ("1.8", "0.4").
            String cdText = HudMath.formatCooldown(cooldown);
            var pose = g.pose();
            pose.pushPose();
            pose.translate(x + SLOT / 2f, y + SLOT / 2f - 3f, 0);
            pose.scale(.78f, .78f, 1);
            g.drawString(font, cdText, -font.width(cdText) / 2, 0, 0xFFFFF4D2, true);
            pose.popPose();
        } else if (reason != null && reason != HudMath.BlockReason.NONE) {
            drawReasonIcon(g, x + SLOT / 2, y + SLOT / 2, reason);
        }
        var pose = g.pose();
        pose.pushPose();
        pose.translate(x, y, 0);
        pose.scale(.5f, .5f, 1);
        String cost = com.arcaneguilds.magic.Power.shown(costValue > 0 ? costValue : m.cost());
        int costCol = reason == HudMath.BlockReason.NO_MANA ? 0xFFFF6E6E : 0xFFA6E5EC;
        g.drawString(font, cost, SLOT * 2 - 3 - font.width(cost), SLOT * 2 - 10, costCol, true);
        g.drawString(font, key, 3, 3, active ? 0xFFF3E8CC : 0xFF8A8296, true);
        pose.popPose();
        // Step 2.11: the move's level (Lv 2-5) bottom left, gold at Level 5; nothing at Level 1.
        if (slotLevel > 1) {
            pose.pushPose();
            pose.translate(x, y, 0);
            pose.scale(.5f, .5f, 1);
            String lv = "Lv" + slotLevel;
            boolean max = slotLevel >= com.arcaneguilds.magic.progress.Mastery.MAX_LEVEL;
            g.fill(2, SLOT * 2 - 11, 5 + font.width(lv), SLOT * 2 - 1, 0xC03A2410);
            g.drawString(font, lv, 4, SLOT * 2 - 10, max ? 0xFFFFD24A : 0xFFF3E8CC, true);
            pose.popPose();
        }
    }

    /** Small pixel icon explaining why a non-cooling slot cannot be cast right now. */
    private static void drawReasonIcon(GuiGraphics g, int cx, int cy, HudMath.BlockReason reason) {
        g.fill(cx - 4, cy - 4, cx + 4, cy + 4, 0xB8161220);
        switch (reason) {
            case NO_MANA -> {
                // Hollow cyan/blue Mana drop crossed in red.
                g.fill(cx - 1, cy - 3, cx + 1, cy - 2, 0xFF6AD5F5);
                g.fill(cx - 2, cy - 2, cx + 2, cy + 2, 0xFF42A8E8);
                g.fill(cx - 1, cy + 2, cx + 1, cy + 3, 0xFF42A8E8);
                for (int i = -3; i <= 3; i++) g.fill(cx + i, cy + i, cx + i + 1, cy + i + 1, 0xFFFF5A5A);
            }
            case WRONG_FORM -> {
                // Small amber padlock for a form-locked finisher or active-form conflict.
                g.fill(cx - 2, cy - 1, cx + 2, cy + 3, 0xFFE8B84A);
                g.fill(cx - 1, cy - 3, cx + 1, cy - 1, 0xFFE8B84A);
                g.fill(cx, cy, cx + 1, cy + 2, 0xFF161220);
            }
            case NO_ITEM -> {
                // Small sword/key silhouette showing an item, key or soul must be drawn.
                g.fill(cx - 3, cy + 2, cx - 1, cy + 3, 0xFFC7A87C);
                g.fill(cx - 2, cy + 1, cx, cy + 2, 0xFFC7A87C);
                g.fill(cx - 1, cy - 1, cx + 1, cy + 1, 0xFFD8E4F0);
                g.fill(cx + 1, cy - 3, cx + 3, cy - 1, 0xFFD8E4F0);
            }
            default -> {}
        }
    }

    private static void blitSeal(GuiGraphics g, int layer, int x, int y, int size) {
        int col = layer % 8, row = layer / 8;
        g.blit(FxRenderTypes.SEALS, x, y, size, size, col * SEAL_TILE, row * SEAL_TILE, SEAL_TILE, SEAL_TILE,
                SEAL_SHEET_W, SEAL_SHEET_H);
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

    private static void bar(GuiGraphics g, int x, int y, int w, float mana, float max, int selectedCost, SchoolFx fx, long now) {
        g.fill(x, y, x + w, y + 4, 0xC0161220);
        boolean failing = now < failUntil;
        var preview = HudMath.manaPreview(mana, max, selectedCost, w);
        int fill = preview.fillPx();
        int baseColor = failing && (now & 2) == 0 ? 0xFFE04A4A : 0xFF000000 | fx.primary;
        g.fill(x, y, x + fill, y + 4, baseColor);
        if (selectedCost > 0) {
            if (preview.affordable()) {
                // Lighter section at the right end of filled Mana showing what the selected spell costs.
                g.fill(x + preview.costStartPx(), y, x + preview.costEndPx(), y + 4, lighten(fx.primary));
            } else {
                // Pulsing coral/red band showing the shortfall when you can't afford the selected spell.
                int pulse = (now & 4) == 0 ? 0xD0FF5A5A : 0x80E04040;
                g.fill(x + preview.costStartPx(), y, x + preview.costEndPx(), y + 4, pulse);
            }
        }
        if (fill > 4) {
            int band = (int) ((now * 2) % (w + 12)) - 6;
            int a = Math.max(x, x + band), b = Math.min(x + fill, x + band + 4);
            if (b > a) g.fill(a, y, b, y + 4, 0x45FFFFFF);
        }
    }
}
