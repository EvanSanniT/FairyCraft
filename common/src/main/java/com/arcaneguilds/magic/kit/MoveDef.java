package com.arcaneguilds.magic.kit;

import java.util.List;

/**
 * One move, as loaded from {@code data/<ns>/magic/moves/<name>.json}. Plain data: no game classes,
 * so the kit rule can be unit tested without Minecraft.
 *
 * @param requiresItems Holder moves: any one of these item ids enables the move (empty for others)
 * @param form          Transformation moves: the form the move enters or needs (null for others)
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
        String title) {

    public MoveDef {
        requiresItems = requiresItems == null ? List.of() : List.copyOf(requiresItems);
    }

    public boolean needsItem() {
        return !requiresItems.isEmpty();
    }
}
