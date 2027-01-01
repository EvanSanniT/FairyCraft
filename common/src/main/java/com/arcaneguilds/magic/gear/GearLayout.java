package com.arcaneguilds.magic.gear;

/** All coordinates are scaled GUI pixels. Leave a two-pixel gutter by the book. */
public final class GearLayout {
    private GearLayout() {}
    public static final int WIDTH = 46;
    private static final int SHIFT = WIDTH + 2;
    public static boolean visible(int width, boolean book, boolean creative) {
        // With the book open vanilla's inventory starts 11 pixels left of centre.
        return !creative && (book ? width >= 2 * (176 - 11 + SHIFT + 2) : width >= 176 + 2 * WIDTH);
    }

    public static int left(int vanilla, int width, boolean book) {
        return book && visible(width, true, false) ? vanilla + SHIFT : vanilla;
    }
}
