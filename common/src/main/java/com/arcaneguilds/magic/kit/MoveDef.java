package com.arcaneguilds.magic.kit;

import java.util.List;

/**
 * One move, as loaded from {@code data/<ns>/magic/moves/<name>.json}. Plain data: no game classes,
 * so the kit rule can be unit tested without Minecraft.
 *
 * @param requiresItems  Holder moves: any one of these item ids enables the move (empty for others)
 * @param inventoryFocus True when the required item works from anywhere in the inventory (keys)
 * @param form           Transformation moves: the form the move enters or needs (null for others)
 * @param behavior       Server behavior descriptor ({@code type} + data-driven parameters)
 * @param fx             Client visual preset, seal override, tints and cast pose override
 * @param element        Element id ({@link Elements}) used for clash matchups
 * @param damageType     Damage classification ({@code magic}, {@code physical}, {@code true})
 * @param signature      True for a magic's rank-B signature move (eligible for rainbow tint)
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
        boolean inventoryFocus,
        String form,
        String title,
        BehaviorDef behavior,
        Fx fx,
        String element,
        String damageType,
        boolean signature) {

    /**
     * Client visual configuration parsed from {@code "fx": { "preset": ..., "seal": ..., "tint": ..., "ring_tint": ..., "pose": ... }}.
     */
    public record Fx(String preset, String seal, Integer tint, Integer ringTint, boolean rainbow, String pose) {
        public static final Fx NONE = new Fx(null, null, null, null, false, null);

        public Fx(Integer tint, Integer ringTint, boolean rainbow) {
            this(null, null, tint, ringTint, rainbow, null);
        }

        public boolean hasPreset() {
            return preset != null && !preset.isBlank();
        }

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
                maxTargets, requiresItems, false, form, title, BehaviorDef.NONE, Fx.NONE, "none", "magic", false);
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
            String title,
            Fx fx) {
        this(id, school, slot, role, shape, charge, windupTicks, cost, cooldownTicks, damage, range, radius,
                maxTargets, requiresItems, false, form, title, BehaviorDef.NONE, fx, "none", "magic", false);
    }

    public MoveDef {
        requiresItems = requiresItems == null ? List.of() : List.copyOf(requiresItems);
        behavior = behavior == null ? BehaviorDef.NONE : behavior;
        fx = fx == null ? Fx.NONE : fx;
        element = Elements.normalize(element);
        damageType = damageType == null || damageType.isBlank() ? "magic" : Elements.normalize(damageType);
    }

    /** The same spell reaching {@code blocks}. */
    public MoveDef withRange(double blocks) {
        return blocks == range ? this : new MoveDef(id, school, slot, role, shape, charge, windupTicks, cost, cooldownTicks,
                damage, blocks, radius, maxTargets, requiresItems, inventoryFocus, form, title, behavior, fx, element,
                damageType, signature);
    }

    public boolean needsItem() {
        return !requiresItems.isEmpty();
    }

    /** Seal key (`ice_make`, etc.): explicit {@code fx.seal} when present, otherwise this move's school id. */
    public String sealKey() {
        if (fx.seal() != null && !fx.seal().isBlank()) return fx.seal();
        return school;
    }

    /** Language key for this move ({@code move.arcaneguilds.<name>}). */
    public String translationKey() {
        return "move." + id.replace(':', '.');
    }

    /** Cooldown in ticks after the server multiplier. */
    public int scaledCooldown() {
        return (int) Math.round(cooldownTicks * com.arcaneguilds.core.config.ServerSettings.cooldownMultiplier());
    }

    /** Base spell damage after the server multiplier. */
    public float scaledDamage() {
        return (float) (damage * com.arcaneguilds.core.config.ServerSettings.damageMultiplier());
    }

    /** Registry path segment of the required focus items (e.g. {@code heavens_wheel_blade}). */
    public List<String> focusPaths() {
        return requiresItems.stream()
                .map(s -> s.contains(":") ? s.substring(s.indexOf(':') + 1) : s)
                .toList();
    }
}
