package com.arcaneguilds.world.edolas.vehicle;

import net.minecraft.world.phys.Vec3;

/**
 * E2.4: the vehicle bodies. Each is its own entity type and frame item; an engine of at least {@link #minTier}
 * makes it go. Seats are (sideways, height, forward) in blocks from the vehicle's centre; the first seat drives.
 */
public enum VehicleFrame {
    CART("lacrima_cart", "Lacrima Cart", Medium.LAND, EngineTier.SPARK, 48, 1.4f, 1.0f, 5f,
            new Vec3(0, 0.75, -0.25)),
    FOUR_WHEEL("magic_four_wheel", "Magic Four-Wheel", Medium.LAND, EngineTier.FLAME, 96, 2.0f, 1.25f, 4f,
            new Vec3(0, 0.75, 0.125), new Vec3(0, 0.75, -0.875)),
    RIVER_SKIFF("river_skiff", "River Skiff", Medium.WATER, EngineTier.FLAME, 72, 1.6f, 0.8f, 3.5f,
            new Vec3(0, 0.4375, 0.0625), new Vec3(0, 0.4375, -0.8125)),
    SKY_SKIFF("sky_skiff", "Sky Skiff", Medium.AIR, EngineTier.SKY, 144, 2.2f, 1.2f, 3f,
            new Vec3(0, 0.5625, 0.0625), new Vec3(0, 0.5625, -0.8125)),
    MAGIC_MOBILE("magic_mobile", "Magic Mobile", Medium.LAND, EngineTier.SPARK, 72, 1.75f, 1.1f, 4f,
            new Vec3(0, 0.75, 0.1), new Vec3(0, 0.75, -0.75)),
    MAGIC_BIKE("magic_bike", "Magic Bike", Medium.LAND, EngineTier.SPARK, 48, 0.85f, 0.95f, 6f,
            new Vec3(0, 0.8, -0.2)),
    RIVER_BOAT("river_boat", "River Boat", Medium.WATER, EngineTier.FLAME, 72, 1.6f, 0.8f, 3.5f,
            new Vec3(0, 0.4375, 0.0625), new Vec3(0, 0.4375, -0.8125)),
    /** E3.5: the Royal transport. Six seats (helm first); seized in the hijack event, never crafted. */
    ROYAL_AIRSHIP("royal_airship", "Royal Transport Airship", Medium.AIR, EngineTier.SKY, 384, 3.5f, 1.6f, 1.6f,
            new Vec3(0, 0.6, 1.6), new Vec3(-0.6, 0.6, 0.31), new Vec3(0.6, 0.6, 0.31),
            new Vec3(-0.6, 0.6, -0.69), new Vec3(0.6, 0.6, -0.69), new Vec3(0, 0.6, -1.4)),
    /** Fiore's own airship, for a whole party of six. */
    PARTY_AIRSHIP("party_airship", "Party Airship", Medium.AIR, EngineTier.SKY, 288, 2.8f, 1.6f, 2f,
            new Vec3(0, 0.6, 1.1), new Vec3(-0.44, 0.65, 0.31), new Vec3(0.44, 0.65, 0.31),
            new Vec3(-0.44, 0.65, -0.72), new Vec3(0.44, 0.65, -0.72), new Vec3(0, 0.65, -1.7)),
    /** Dives where the driver looks; everybody aboard can breathe and see. */
    SUBMARINE("submarine", "Submarine", Medium.DEEP, EngineTier.FLAME, 144, 2.2f, 1.7f, 3f,
            new Vec3(0, 0.7, 0.35), new Vec3(-0.34, 0.7, -0.45), new Vec3(0.34, 0.7, -0.45)),
    /** A sled with wings: slow on grass, very fast on sand, snow and ice, and it sails over drops. */
    DUNE_GLIDER("dune_glider", "Dune Glider", Medium.GLIDE, EngineTier.SPARK, 96, 1.5f, 0.9f, 4.5f,
            new Vec3(0, 0.7, 0.1), new Vec3(0, 0.75, -0.55));

    public enum Medium { LAND, WATER, AIR, DEEP, GLIDE }

    public final String id, title;
    public final Medium medium;
    public final EngineTier minTier;
    /** Tank size in fuel; a Shard gives {@link FuelMath#SHARD_FUEL} of it. */
    public final int tank;
    public final float width, height, turnRate;
    public final Vec3[] seats;

    VehicleFrame(String id, String title, Medium medium, EngineTier minTier, int tank, float width, float height,
                 float turnRate, Vec3... seats) {
        this.id = id;
        this.title = title;
        this.medium = medium;
        this.minTier = minTier;
        this.tank = tank;
        this.width = width;
        this.height = height;
        this.turnRate = turnRate;
        this.seats = seats;
    }

    public boolean engineering() {
        return this == MAGIC_MOBILE || this == MAGIC_BIKE || this == FOUR_WHEEL || this == RIVER_BOAT
                || this == PARTY_AIRSHIP || this == SUBMARINE || this == DUNE_GLIDER;
    }

    public int runningGearCount() {
        return switch (medium) {
            case WATER, GLIDE -> 1;
            case DEEP -> 2;
            case LAND -> this == MAGIC_BIKE ? 2 : 4;
            case AIR -> this == PARTY_AIRSHIP ? 2 : 0;
        };
    }

    public boolean accepts(EngineTier tier) {
        return tier.level >= minTier.level;
    }
}
