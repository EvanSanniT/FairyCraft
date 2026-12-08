package com.arcaneguilds.magic.kit;

import java.util.List;

/**
 * One move, as loaded from {@code data/<ns>/magic/moves/<name>.json}. Plain data: no game classes,
 * so the kit rule can be unit tested without Minecraft.
 *
 * @param requiresItems Holder moves: any one of these item ids enables the move (empty for others)
 * @param form          Transformation moves: the form the move enters or needs (null for others)
 * @param fx            Optional visual tint specification (rgb primary, outer ring rgb, or rainbow)
 */
public record MoveDef(
        String id,
        String school,
        int slot,
        MoveRole role,
        MoveShape shape,
        boolean charge,
        int windupTicks,
        int cost,
        int cooldownTicks,
        double damage,
        double range,
        double radius,
        int maxTargets,
        List<String> requiresItems,
        String form,
        String title,
        Fx fx) {

    /** Optional per-move FX tints parsed from {@code "fx": { "tint": ..., "ring_tint": ... }}. */
    public record Fx(Integer tint, Integer ringTint, boolean rainbow) {
        public static final Fx NONE = new Fx(null, null, false);

        public boolean hasTint() {
            return rainbow || tint != null;
        }

        /** Resolved 24-bit RGB tint for {@code tick}, cycling smoothly when {@link #rainbow} is set. */
        public int resolvedTint(long tick, int fallback) {
            if (rainbow) return rainbowRgb(tick);
            return tint != null ? tint : fallback;
        }

        public int resolvedRingTint(int fallback) {
            return ringTint != null ? ringTint : fallback;
        }

        public static int rainbowRgb(long tick) {
            float hue = ((tick * 12L) % 360L) / 360f;
            float h = hue * 6f;
            int sector = (int) Math.floor(h) % 6;
            float f = h - (int) Math.floor(h);
            int p = 64, q = Math.round(255 * (1f - 0.75f * f)), t = Math.round(255 * (1f - 0.75f * (1f - f)));
            int r, g, b;
            switch (sector) {
                case 0 -> { r = 255; g = t; b = p; }
                case 1 -> { r = q; g = 255; b = p; }
                case 2 -> { r = p; g = 255; b = t; }
                case 3 -> { r = p; g = q; b = 255; }
                case 4 -> { r = t; g = p; b = 255; }
                default -> { r = 255; g = p; b = q; }
            }
            return (r << 16) | (g << 8) | b;
        }
    }

    public MoveDef(
            String id,
            String school,
            int slot,
            MoveRole role,
            MoveShape shape,
            boolean charge,
            int windupTicks,
            int cost,
            int cooldownTicks,
            double damage,
            double range,
            double radius,
            int maxTargets,
            List<String> requiresItems,
            String form,
            String title) {
        this(id, school, slot, role, shape, charge, windupTicks, cost, cooldownTicks, damage, range, radius,
                maxTargets, requiresItems, form, title, Fx.NONE);
    }

    public MoveDef {
        requiresItems = requiresItems == null ? List.of() : List.copyOf(requiresItems);
        fx = fx == null ? Fx.NONE : fx;
    }

    public boolean needsItem() {
        return !requiresItems.isEmpty();
    }
}
