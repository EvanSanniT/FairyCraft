package com.arcaneguilds.world.edolas.vehicle;

/**
 * E2.4: Lacrima Engine tiers (PLAN.md). Speeds are top speeds in blocks per tick; a horse averages about 0.45.
 * Assembling one at the Refinery takes the tier's blueprint (kept) plus Refined Cores and iron blocks.
 */
public enum EngineTier {
    SPARK(1, "Spark", 1, 0.45, 1, 2),
    FLAME(2, "Flame", 2, 0.675, 2, 4),
    SKY(3, "Sky", 4, 0.70, 4, 6);

    public final int level;
    public final String title;
    /** Lacrima Shards burned per 100 blocks travelled. */
    public final double shardsPer100;
    public final double topSpeed;
    public final int cores, ironBlocks;

    EngineTier(int level, String title, double shardsPer100, double topSpeed, int cores, int ironBlocks) {
        this.level = level;
        this.title = title;
        this.shardsPer100 = shardsPer100;
        this.topSpeed = topSpeed;
        this.cores = cores;
        this.ironBlocks = ironBlocks;
    }

    public String numeral() {
        return switch (level) { case 1 -> "I"; case 2 -> "II"; default -> "III"; };
    }

    public static EngineTier byLevel(int level) {
        for (EngineTier t : values()) if (t.level == level) return t;
        return SPARK;
    }
}
