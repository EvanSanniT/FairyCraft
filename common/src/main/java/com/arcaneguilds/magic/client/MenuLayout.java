package com.arcaneguilds.magic.client;

import java.util.ArrayList;
import java.util.List;
import java.util.function.ToIntFunction;

/**
 * Plain layout maths for the player menu (step 2.5), kept free of Minecraft classes so JUnit can
 * check that nothing overflows at any GUI scale.
 */
public final class MenuLayout {
    private MenuLayout() {}

    /** The menu frame: as big as the Ledger, never bigger than the screen minus a margin. */
    public record Frame(int x, int y, int w, int h, boolean compact) {}

    public static Frame frame(int screenW, int screenH) {
        int w = Math.max(160, Math.min(screenW - 12, 490));
        int h = Math.max(120, Math.min(screenH - 8, 260));
        return new Frame((screenW - w) / 2, (screenH - h) / 2, w, h, w < 410);
    }

    /** Splits {@code total} pixels into {@code n} tab widths that add up exactly to {@code total}. */
    public static int[] tabWidths(int total, int n) {
        int[] out = new int[Math.max(0, n)];
        if (n <= 0) return out;
        int base = total / n, extra = total - base * n;
        for (int i = 0; i < n; i++) out[i] = base + (i < extra ? 1 : 0);
        return out;
    }

    /**
     * Shortens {@code text} with an ellipsis until {@code width} says it fits in {@code room} pixels.
     * Returns "" when not even the ellipsis fits.
     */
    public static String fit(String text, int room, ToIntFunction<String> width) {
        if (text == null || room <= 0) return "";
        if (width.applyAsInt(text) <= room) return text;
        String dots = "…";
        if (width.applyAsInt(dots) > room) return "";
        int end = text.length();
        while (end > 0 && width.applyAsInt(text.substring(0, end) + dots) > room) end--;
        return text.substring(0, end).stripTrailing() + dots;
    }

    /** Greedy word wrap with a measured width; long single words are cut with {@link #fit}. */
    public static List<String> wrap(String text, int room, ToIntFunction<String> width) {
        var lines = new ArrayList<String>();
        if (text == null || text.isEmpty() || room <= 0) return lines;
        StringBuilder line = new StringBuilder();
        for (String word : text.split(" ")) {
            if (word.isEmpty()) continue;
            String next = line.length() == 0 ? word : line + " " + word;
            if (width.applyAsInt(next) <= room) {
                line.setLength(0);
                line.append(next);
                continue;
            }
            if (line.length() > 0) lines.add(line.toString());
            line.setLength(0);
            line.append(width.applyAsInt(word) <= room ? word : fit(word, room, width));
        }
        if (line.length() > 0) lines.add(line.toString());
        return lines;
    }

    /** Two stat columns that share the space left after a gap; each at least {@code minCol}. */
    public static int statColumn(int room, int gap, int minCol) {
        return Math.max(minCol, (room - gap) / 2);
    }
}
