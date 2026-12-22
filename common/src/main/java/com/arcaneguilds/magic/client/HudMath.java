package com.arcaneguilds.magic.client;

/**
 * Pure maths for the spell HUD, cooldown text, Mana cost preview, hold/Exceed timers, and
 * non-overlapping placement across GUI scales 2, 3, and 4 at 854 and 1920 widths.
 * Kept free of Minecraft imports so JUnit can verify every bound directly.
 */
public final class HudMath {
    private HudMath() {}

    public static final int SLOT = 22;
    public static final int GAP = 2;
    public static final int HOTBAR_HALF = 91;
    public static final int OFFHAND_LEFT = 120; // cx - 91 - 29 = cx - 120 (vanilla offhand is 22px wide + 7px gap)
    public static final int OFFHAND_RIGHT = 98; // cx - 91 - 7
    public static final int VANILLA_BAR_TOP = 39; // hearts/food end ~39px from bottom (extra rows for armor/absorption)
    public static final int ARMOR_ROW_CLEAR = 52; // leaves room for armor + food/hearts cleanly

    /** How far above the spell bar the dodge icon sits when it can't go beside it: clear of the form frame and its label. */
    public static final int DODGE_LIFT = 56;

    /** Why a spell slot cannot be cast right now. */
    public enum BlockReason {
        NONE,
        COOLDOWN,
        NO_MANA,
        WRONG_FORM,
        NO_ITEM
    }

    /** Cooldown text: whole seconds above 3 s ("4s"), one decimal at or below 3 s ("1.8", "0.4"). */
    public static String formatCooldown(int ticks) {
        if (ticks <= 0) return "";
        if (ticks > 60) {
            int secs = (ticks + 19) / 20;
            return secs + "s";
        }
        int tenths = (ticks + 1) / 2; // round up gently to nearest 0.1 s (2 ticks)
        if (tenths <= 0) tenths = 1;
        if (tenths > 30) return "4s";
        return (tenths / 10) + "." + (tenths % 10);
    }

    /** Remaining timer text for held forms, power-ups, Exceed carry, or pins. */
    public static String formatTimer(int ticksLeft) {
        if (ticksLeft <= 0) return "0s";
        if (ticksLeft > 60) {
            int secs = (ticksLeft + 19) / 20;
            return secs + "s";
        }
        int tenths = Math.max(1, (ticksLeft + 1) / 2);
        if (tenths > 30) return "4s";
        return (tenths / 10) + "." + (tenths % 10) + "s";
    }

    /** True during the last 2 seconds (1..40 ticks) so Hold and Exceed timers flash clearly. */
    public static boolean isTimerFlashing(int ticksLeft) {
        return ticksLeft > 0 && ticksLeft <= 40;
    }

    /** Estimated ticks left from current mana and drain per second. */
    public static int ticksLeftFromDrain(float mana, float drainPerSec) {
        if (drainPerSec <= 0f || mana <= 0f) return 0;
        return (int) Math.ceil(mana / drainPerSec * 20f);
    }

    /** Mana bar cost preview segment (pixel offsets inside a bar of width {@code barWidth}). */
    public record ManaPreview(int fillPx, int costStartPx, int costEndPx, boolean affordable) {}

    public static ManaPreview manaPreview(float mana, float max, int cost, int barWidth) {
        if (barWidth <= 0 || max <= 0f) return new ManaPreview(0, 0, 0, cost <= 0);
        float clampedMana = Math.clamp(mana, 0f, max);
        int fill = Math.round(barWidth * (clampedMana / max));
        if (cost <= 0) return new ManaPreview(fill, fill, fill, true);
        boolean affordable = clampedMana + 1e-4f >= cost;
        int costPx = Math.max(1, Math.round(barWidth * Math.min(1f, cost / max)));
        if (affordable) {
            int start = Math.max(0, fill - costPx);
            return new ManaPreview(fill, start, fill, true);
        }
        // Unaffordable: highlight the shortfall past current mana up to barWidth.
        int end = Math.min(barWidth, Math.max(fill + 1, costPx));
        return new ManaPreview(fill, fill, end, false);
    }

    /** Computed spell-bar anchor and grid. */
    public record BarLayout(int x, int y0, int cols, int rows, int blockW, int blockH, boolean stacked) {}

    /**
     * Places the spell bar right of the hotbar when at least 2 columns fit without touching the screen edge.
     * On narrow screens (e.g. 854x480 at GUI scale 4, where guiWidth = 213), stacks cleanly above the right
     * side of the hotbar/food/armor rows so nothing overlaps vanilla HUD elements or clips off screen.
     */
    public static BarLayout layoutSpellBar(int guiW, int guiH, int n, boolean attackIndicatorHotbar) {
        int slots = Math.max(1, n);
        int cx = guiW / 2;
        int rightStart = cx + HOTBAR_HALF + 8 + (attackIndicatorHotbar ? 22 : 0);
        int availRight = guiW - 2 - rightStart;
        int twoColW = SLOT * 2 + GAP;
        if (availRight >= twoColW || (slots == 1 && availRight >= SLOT)) {
            int cols = columns(slots, rightStart, guiW);
            int rows = (slots + cols - 1) / cols;
            int blockW = SLOT * cols + GAP * (cols - 1);
            int blockH = SLOT * rows + (rows - 1) * (GAP + 3);
            int y0 = guiH - SLOT - 1 - (rows - 1) * (SLOT + GAP + 3);
            return new BarLayout(rightStart, y0, cols, rows, blockW, blockH, false);
        }
        // Narrow screen (scale 4 at 854x480): single horizontal row above the vanilla armor/food/hearts.
        int maxCols = Math.max(1, (guiW - 8 + GAP) / (SLOT + GAP));
        int cols = Math.min(slots, maxCols);
        int rows = (slots + cols - 1) / cols;
        int blockW = SLOT * cols + GAP * (cols - 1);
        int blockH = SLOT * rows + (rows - 1) * (GAP + 3);
        int x = Math.max(4, guiW - blockW - 4);
        int bottomY = guiH - ARMOR_ROW_CLEAR;
        int y0 = Math.max(4, bottomY - SLOT - (rows - 1) * (SLOT + GAP + 3));
        return new BarLayout(x, y0, cols, rows, blockW, blockH, true);
    }

    /** Matches {@link SpellHud#columns(int, int, int)}. */
    public static int columns(int n, int x, int guiWidth) {
        int fit = Math.max(1, (guiWidth - 2 - x + GAP) / (SLOT + GAP));
        return Math.max(1, Math.min(n, fit >= n ? n : Math.max(2, Math.min(fit, (n + 1) / 2))));
    }

    /** Position of a dodge icon (18x18) that never clips past the screen edge or overlaps the spell bar. */
    public static int[] dodgePos(BarLayout bar, int guiW, int guiH) {
        int size = 18;
        int right = bar.x() + bar.blockW();
        if (!bar.stacked() && right + 2 + size <= guiW - 1) {
            // A 4 px gap, or 2 px where the screen is just too narrow for it (1280 wide at GUI scale 3).
            return new int[]{Math.min(right + 4, guiW - 1 - size), bar.y0() + SLOT - size};
        }
        // Place neatly to the left of the stacked spell bar (or right edge above it if too tight).
        int lx = bar.x() - size - 4;
        if (bar.stacked() && lx >= 2) {
            return new int[]{lx, bar.y0() + SLOT - size};
        }
        return new int[]{Math.max(2, bar.x() + bar.blockW() - size), Math.max(2, bar.y0() - DODGE_LIFT)};
    }

    /** Position of left-side SlayerHud badges (Full box and Power Ring) clearing the vanilla offhand slot. */
    public record LeftBadgePos(int fullX, int fullY, int ringCx, int ringCy, boolean stacked) {}

    public static LeftBadgePos layoutSlayerLeft(int guiW, int guiH, boolean showFull, boolean showRing, boolean hasOffhand) {
        int cx = guiW / 2;
        int leftAnchor = cx - HOTBAR_HALF - (hasOffhand ? 29 : 8);
        int fullW = 18, ringW = 20;
        int needW = (showFull ? fullW + 4 : 0) + (showRing ? ringW + 4 : 0);
        if (leftAnchor - needW >= 2) {
            int fx = leftAnchor - fullW - 2;
            int fy = guiH - 22;
            int rx = (showFull ? fx - 4 : leftAnchor - 2) - ringW / 2;
            int ry = guiH - 13;
            return new LeftBadgePos(fx, fy, rx, ry, false);
        }
        // Narrow screen (scale 4 at 854x480): sit cleanly above the left side of the hotbar / hearts.
        int baseX = 4;
        int baseY = Math.max(20, guiH - ARMOR_ROW_CLEAR - 20);
        int fx = baseX;
        int rx = showFull ? fx + fullW + 4 + ringW / 2 : baseX + ringW / 2;
        return new LeftBadgePos(fx, baseY, rx, baseY + 9, true);
    }

    /** Caps side panel wrap width on narrow screens so top-right panels never clip off the left edge. */
    public static int rightPanelWrapWidth(int guiW, int preferred) {
        return Math.max(60, Math.min(preferred, guiW - 24));
    }

    /** Formats a keybind hint, returning "" when unbound instead of printing "Not Bound" / "key.keyboard.unknown". */
    public static String optionalKeyLabel(boolean unbound, String translatedKey) {
        if (unbound || translatedKey == null || translatedKey.isBlank()) return "";
        return translatedKey;
    }

    /** Returns {@code BlockReason} for a slot when it isn't ready to cast. */
    public static BlockReason blockReason(int cooldownTicks, float mana, int cost, boolean formOk, boolean itemOk) {
        if (cooldownTicks > 0) return BlockReason.COOLDOWN;
        if (!itemOk) return BlockReason.NO_ITEM;
        if (!formOk) return BlockReason.WRONG_FORM;
        if (mana + 1e-4f < cost) return BlockReason.NO_MANA;
        return BlockReason.NONE;
    }
}
