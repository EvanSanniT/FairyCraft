package com.arcaneguilds.world.edolas.vehicle;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** E2.4: fuel use per distance and per tier (PLAN.md). */
class FuelMathTest {
    @Test
    void hundredBlocksCostThePlannedShards() {
        assertEquals(1, FuelMath.cost(EngineTier.SPARK, 100), 1e-9);
        assertEquals(2, FuelMath.cost(EngineTier.FLAME, 100), 1e-9);
        assertEquals(4, FuelMath.cost(EngineTier.SKY, 100), 1e-9);
    }

    @Test
    void costAddsUpTickByTick() {
        double fuel = 8;
        for (int i = 0; i < 1000; i++) fuel = FuelMath.burn(fuel, FuelMath.cost(EngineTier.FLAME, 0.1));
        assertEquals(6, fuel, 1e-9);
    }

    @Test
    void teleportsAndNonsenseBurnNothing() {
        assertEquals(0, FuelMath.tickCost(EngineTier.SKY, FuelMath.MAX_TICK_DISTANCE + 1));
        assertEquals(0.04, FuelMath.tickCost(EngineTier.SKY, 1), 1e-12);
        assertEquals(0, FuelMath.cost(EngineTier.SKY, -3));
        assertEquals(0, FuelMath.cost(EngineTier.SKY, Double.NaN));
    }

    @Test
    void fuelNeverGoesNegative() {
        assertEquals(0, FuelMath.burn(0.01, 5));
        assertEquals(3, FuelMath.burn(3, -1));
    }

    @Test
    void speedsMatchThePlan() {
        assertEquals(1.5, EngineTier.FLAME.topSpeed / EngineTier.SPARK.topSpeed, 1e-9);
        assertEquals(EngineTier.FLAME.topSpeed * 1.25, FuelMath.topSpeed(EngineTier.FLAME, true), 1e-9);
        assertTrue(FuelMath.topSpeed(EngineTier.SKY, false) > FuelMath.topSpeed(EngineTier.FLAME, false));
    }

    @Test
    void refuelFillsWithoutOverbuying() {
        assertEquals(8, FuelMath.shardsToFill(0, 8, 64));
        assertEquals(3, FuelMath.shardsToFill(5, 8, 64));
        assertEquals(3, FuelMath.shardsToFill(5.6, 8, 64), "2.4 Shards of space: the last part-Shard is rounded up");
        assertEquals(1, FuelMath.shardsToFill(0, 8, 1), "limited by what you carry");
        assertEquals(0, FuelMath.shardsToFill(8, 8, 64));
    }

    @Test
    void framesNeedTheirTier() {
        assertTrue(VehicleFrame.CART.accepts(EngineTier.SPARK));
        assertFalse(VehicleFrame.FOUR_WHEEL.accepts(EngineTier.SPARK));
        assertTrue(VehicleFrame.FOUR_WHEEL.accepts(EngineTier.SKY));
        assertFalse(VehicleFrame.SKY_SKIFF.accepts(EngineTier.FLAME));
    }

    @Test
    void rangesPerTank() {
        assertEquals(800, FuelMath.range(EngineTier.SPARK, VehicleFrame.CART.tank), 1e-9);
        assertEquals(600, FuelMath.range(EngineTier.SKY, VehicleFrame.SKY_SKIFF.tank), 1e-9);
    }
    @Test
    void anExperiencedMageGoesFurtherAndBoostUsesExtraMana() {
        float beginner = FuelMath.manaStrength(1, 0);
        float veteran = FuelMath.manaStrength(100, 5);
        assertEquals(0, beginner);
        assertEquals(1, veteran);
        assertTrue(FuelMath.manaCost(EngineTier.SPARK, 10, veteran, false)
                < FuelMath.manaCost(EngineTier.SPARK, 10, beginner, false));
        assertTrue(FuelMath.manaCost(EngineTier.SPARK, 10, veteran, true)
                > FuelMath.manaCost(EngineTier.SPARK, 10, veteran, false));
        assertEquals(0, FuelMath.manaCost(EngineTier.SPARK, FuelMath.MAX_TICK_DISTANCE + 1, veteran, false));
    }

}
