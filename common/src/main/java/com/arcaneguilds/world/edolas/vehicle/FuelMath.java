package com.arcaneguilds.world.edolas.vehicle;

/** E2.4: the vehicle fuel rules, kept free of game classes so they can be unit-tested. One fuel takes
 * a Spark engine 100 blocks, and a Lacrima Shard gives {@link #SHARD_FUEL} of it. */
public final class FuelMath {
    private FuelMath() {}

    /** Fuel in one Lacrima Shard. */
    public static final int SHARD_FUEL = 3;
    /** The gauge warns below this share of a full tank. */
    public static final double LOW = 0.1;
    /** Overclocked engines (illegal) run 25% faster on the same fuel. The cost is Wanted, from E3. */
    public static final double OVERCLOCK = 1.25;
    /** Reverse is slow. */
    public static final double REVERSE = 0.35;
    /** A single tick's movement above this is a teleport, not driving, and burns nothing. */
    public static final double MAX_TICK_DISTANCE = 16;

    public static double topSpeed(EngineTier tier, boolean overclocked) {
        return tier.topSpeed * (overclocked ? OVERCLOCK : 1);
    }

    /** Fuel burned to travel {@code distance} blocks. */
    public static double cost(EngineTier tier, double distance) {
        return distance > 0 ? distance * tier.fuelPer100 / 100 : 0;
    }

    /** Fuel burned for one tick's movement; a jump beyond {@link #MAX_TICK_DISTANCE} is a teleport and free. */
    public static double tickCost(EngineTier tier, double distance) {
        return distance > MAX_TICK_DISTANCE ? 0 : cost(tier, distance);
    }

    /** Driver progression increases speed up to 145% and improves Mana per block. */
    public static float manaStrength(int level, int prestige) {
        return Math.clamp((level - 1 + 100f * prestige) / 599f, 0, 1);
    }

    public static float manaCost(EngineTier tier, double distance, float strength, boolean boost) {
        if (!(distance > 0 && distance <= MAX_TICK_DISTANCE)) return 0;
        return (float) (distance * (0.55 + tier.level * 0.18) * (1 - strength * 0.25) * (boost ? 1.6 : 1));
    }

    /** Fuel left after burning; never below zero. */
    public static double burn(double fuel, double cost) {
        return Math.max(0, fuel - Math.max(0, cost));
    }

    /** Shards a refuel takes from {@code available}: enough to fill the tank, rounding the last one up. */
    public static int shardsToFill(double fuel, int capacity, int available) {
        double space = capacity - fuel;
        if (space <= 1e-9 || available <= 0) return 0;
        return (int) Math.min(available, Math.ceil(space / SHARD_FUEL - 1e-9));
    }

    /** Blocks the fuel left will last, to the nearest hundred below. */
    public static int blocksLeft(EngineTier tier, double fuel) {
        return (int) (fuel / tier.fuelPer100 + 1e-9) * 100;
    }

    /** Blocks one full tank lasts. */
    public static double range(EngineTier tier, int capacity) {
        return capacity * 100 / tier.fuelPer100;
    }
}
