package com.arcaneguilds.world.edolas.vehicle;

import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.block.Blocks;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class StarterBikeTest {
    @BeforeAll
    static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    void detectsRoadBlocksAndLeavesGrassAlone() {
        assertTrue(StarterBike.isRoad(Blocks.DIRT_PATH.defaultBlockState()));
        assertTrue(StarterBike.isRoad(Blocks.STONE_BRICKS.defaultBlockState()));
        assertTrue(StarterBike.isRoad(Blocks.COBBLESTONE.defaultBlockState()));
        assertTrue(StarterBike.isRoad(Blocks.GRAVEL.defaultBlockState()));
        assertFalse(StarterBike.isRoad(Blocks.GRASS_BLOCK.defaultBlockState()));
        assertFalse(StarterBike.isRoad(Blocks.SAND.defaultBlockState()));
    }

    @Test
    void roadBonusAppliesOnlyToBikesAndRespectsCap() {
        assertEquals(0.4 * LacrimaVehicle.ROAD_BONUS, StarterBike.applyRoadBonus(0.4, true, true, 0.9), 1e-6);
        assertEquals(0.4, StarterBike.applyRoadBonus(0.4, true, false, 0.9), 1e-6);
        assertEquals(0.4, StarterBike.applyRoadBonus(0.4, false, true, 0.9), 1e-6);
        assertEquals(0.9, StarterBike.applyRoadBonus(0.8, true, true, 0.9), 1e-6);
        assertEquals(-0.9, StarterBike.applyRoadBonus(-0.8, true, true, 0.9), 1e-6);
    }
}
